package ir.shomalgardha.android.data.repository

import ir.shomalgardha.android.data.api.ShomalgardhaApi
import ir.shomalgardha.android.data.model.Article
import ir.shomalgardha.android.data.model.CityDto
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.data.model.VenueKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Single source of truth. In-memory TTL cache layered over OkHttp's disk cache.
 * Custom endpoints are primary; standard WP endpoints are transparent fallbacks
 * so the app keeps working if a custom route is ever renamed.
 */
class ContentRepository(private val api: ShomalgardhaApi) {

    private val mutex = Mutex()
    private var cafesCache: List<Venue>? = null
    private var placesCache: List<Venue>? = null
    private var citiesCache: List<CityDto>? = null
    private var cafesAt = 0L; private var placesAt = 0L; private var citiesAt = 0L
    private val TTL = 10 * 60 * 1000L

    private fun fresh(at: Long) = System.currentTimeMillis() - at < TTL

    suspend fun cafes(forceRefresh: Boolean = false): List<Venue> = mutex.withLock {
        val hit = cafesCache
        if (!forceRefresh && hit != null && fresh(cafesAt)) return hit
        val loaded = withContext(Dispatchers.IO) { loadCafes() }
        cafesCache = loaded; cafesAt = System.currentTimeMillis(); loaded
    }

    suspend fun places(forceRefresh: Boolean = false): List<Venue> = mutex.withLock {
        val hit = placesCache
        if (!forceRefresh && hit != null && fresh(placesAt)) return hit
        val loaded = withContext(Dispatchers.IO) { loadPlaces() }
        placesCache = loaded; placesAt = System.currentTimeMillis(); loaded
    }

    suspend fun cities(forceRefresh: Boolean = false): List<CityDto> = mutex.withLock {
        val hit = citiesCache
        if (!forceRefresh && hit != null && fresh(citiesAt)) return hit
        val loaded = withContext(Dispatchers.IO) {
            try { api.cities() ?: emptyList() }
            catch (e: Exception) {
                // config also carries the city directory
                try { api.config()?.cities ?: emptyList() } catch (_: Exception) { throw e }
            }
        }
        citiesCache = loaded; citiesAt = System.currentTimeMillis(); loaded
    }

    private suspend fun loadCafes(): List<Venue> = try {
        val resp = api.cafes(perPage = 100, page = 1)
        if ((resp.items ?: emptyList()).isEmpty() && resp.total > 0) throw IllegalStateException("empty page")
        (resp.items ?: emptyList()).map { Venue.from(it, VenueKind.CAFE) }
    } catch (e: Exception) {
        api.wpCafes(perPage = 100).map { it.toVenueDto("cafe") }.map { Venue.from(it, VenueKind.CAFE) }
    }

    private suspend fun loadPlaces(): List<Venue> = try {
        val resp = api.places(perPage = 100, page = 1)
        if ((resp.items ?: emptyList()).isEmpty() && resp.total > 0) throw IllegalStateException("empty page")
        (resp.items ?: emptyList()).map { Venue.from(it, VenueKind.PLACE) }
    } catch (e: Exception) {
        api.wpPlaces(perPage = 100).map { it.toVenueDto("place") }.map { Venue.from(it, VenueKind.PLACE) }
    }

    suspend fun cafeById(id: Int): Venue? = cafes().firstOrNull { it.id == id }
    suspend fun placeById(id: Int): Venue? = places().firstOrNull { it.id == id }

    /** Site display name from /shomalgardha/v1/config (empty on failure). */
    suspend fun siteName(): String = withContext(Dispatchers.IO) {
        runCatching { api.config()?.site?.name?.trim().orEmpty() }.getOrDefault("")
    }

    fun invalidate() { cafesCache = null; placesCache = null; citiesCache = null }
}

/** Articles are paginated server-side (WP `page` param actually works here). */
class PostRepository(private val api: ShomalgardhaApi) {
    private val mutex = Mutex()
    private var cache: List<Article> = emptyList()
    private var loadedPages = 0
    private var endReached = false

    val hasMore: Boolean get() = !endReached

    suspend fun articles(forceRefresh: Boolean = false): List<Article> = mutex.withLock {
        if (forceRefresh) { cache = emptyList(); loadedPages = 0; endReached = false }
        if (cache.isNotEmpty() && loadedPages > 0 && !forceRefresh) return cache
        fetchNextPageLocked()
        cache
    }

    suspend fun loadMore(): List<Article> = mutex.withLock {
        if (!endReached) fetchNextPageLocked()
        cache
    }

    private suspend fun fetchNextPageLocked() {
        val next = loadedPages + 1
        val page = withContext(Dispatchers.IO) { api.posts(perPage = 20, page = next) }
        if (page.isNullOrEmpty()) { endReached = true; return }
        loadedPages = next
        cache = cache + (page ?: emptyList()).map { Article.from(it) }
        if (page.orEmpty().size < 20) endReached = true
    }

    suspend fun articleById(id: Int): Article? {
        articles()
        cache.firstOrNull { it.id == id }?.let { return it }
        // walk pages (bounded) for deep links / process death restore
        var guard = 0
        while (!endReached && guard++ < 10) {
            loadMore()
            cache.firstOrNull { it.id == id }?.let { return it }
        }
        return null
    }
}

class CafeRepository(private val content: ContentRepository) {
    suspend fun all(forceRefresh: Boolean = false) = content.cafes(forceRefresh)
    suspend fun byId(id: Int) = content.cafeById(id)
}

class PlaceRepository(private val content: ContentRepository) {
    suspend fun all(forceRefresh: Boolean = false) = content.places(forceRefresh)
    suspend fun byId(id: Int) = content.placeById(id)
}

class CityRepository(private val content: ContentRepository) {
    suspend fun all(forceRefresh: Boolean = false) = content.cities(forceRefresh)
    suspend fun cafesIn(slug: String) = content.cafes().filter { it.citySlug == slug }
    suspend fun placesIn(slug: String) = content.places().filter { it.citySlug == slug }
}
