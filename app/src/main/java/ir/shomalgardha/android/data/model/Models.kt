package ir.shomalgardha.android.data.model

import com.google.gson.annotations.SerializedName

// ---------------------------------------------------------------------------
// Verified live schemas (inspected 2026-12 against shomalgardha.ir):
//  GET /wp-json/shomalgardha/v1/cafes?per_page=100
//    -> { items:[VenueDto], total, pages }   lat/lng are strings or null
//  GET /wp-json/shomalgardha/v1/places?per_page=100   -> same shape
//  GET /wp-json/shomalgardha/v1/cities -> [CityDto]
//  GET /wp-json/shomalgardha/v1/config -> { site, cities, blog_categories, version }
//  GET /wp-json/wp/v2/posts?per_page=100&_embed=1 -> [WpPost] (fallback articles)
//  GET /wp-json/wp/v2/cafes|places?per_page=100&_embed=1 -> [WpVenue] with
//    meta.sg_lat / sg_lng / sg_address ... (fallback if custom endpoint fails)
// ---------------------------------------------------------------------------

data class VenueListResponse(
    val items: List<VenueDto> = emptyList(),
    val total: Int = 0,
    val pages: Int = 0,
)

data class VenueImage(val thumb: String? = null, val large: String? = null, val full: String? = null) {
    val best: String? get() = large ?: full ?: thumb
}

data class VenueCity(val id: Int = 0, val name: String = "", val slug: String = "")

data class VenueFeature(val id: Int = 0, val name: String = "", val slug: String = "", val icon: String = "")

data class VenueDto(
    val id: Int = 0,
    val type: String = "",
    val slug: String = "",
    val title: String = "",
    val url: String = "",
    val excerpt: String = "",
    val content: String = "",
    val image: VenueImage? = null,
    val city: VenueCity? = null,
    val features: List<VenueFeature> = emptyList(),
    val website: String = "",
    val menu_url: String = "",
    val avg_cost: String = "",
    val best_for: String = "",
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val address: String = "",
    val phone: String = "",
    val instagram: String = "",
    val hours: String = "",
    // API returns numeric strings ("36.5992101") or null.
    val lat: String? = null,
    val lng: String? = null,
    val price: Int = 0,
    val rating: Double = 0.0,
    val neshan_url: String = "",
    val google_url: String = "",
    val featured: Boolean = false,
    val rating_user: Double = 0.0,
    val rating_count: Int = 0,
    val video: String = "",
    val updated: String = "",
) {
    val latitude: Double? get() = lat?.trim()?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val longitude: Double? get() = lng?.trim()?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
}

data class CityDto(
    val id: Int = 0,
    val name: String = "",
    val slug: String = "",
    val parent: Int = 0,
    val description: String = "",
    val cafe_count: Int = 0,
    val place_count: Int = 0,
    val count: Int = 0,
    val url: String = "",
) { val totalCount: Int get() = if (count > 0) count else cafe_count + place_count }

data class AppConfig(
    val site: SiteInfo? = null,
    val cities: List<CityDto> = emptyList(),
    val blog_categories: List<BlogCategory> = emptyList(),
    val version: String = "",
)
data class SiteInfo(val name: String = "", val url: String = "")
data class BlogCategory(val id: Int = 0, val name: String = "", val slug: String = "", val count: Int = 0)

// ---------------- WordPress fallback / articles ----------------

data class WpRendered(val rendered: String = "")

data class WpMediaItem(
    val source_url: String = "",
    val alt_text: String = "",
    val media_details: WpMediaDetails? = null,
)
data class WpMediaDetails(val sizes: Map<String, WpSize>? = null)
data class WpSize(val source_url: String = "", val width: Int = 0, val height: Int = 0)

data class WpTerm(val id: Int = 0, val name: String = "", val slug: String = "", val taxonomy: String = "")

data class WpEmbedded(
    @SerializedName("wp:featuredmedia") val featuredMedia: List<WpMediaItem>? = null,
    @SerializedName("wp:term") val terms: List<List<WpTerm>>? = null,
)

data class WpPost(
    val id: Int = 0,
    val slug: String = "",
    val link: String = "",
    val date: String = "",
    val date_fa: String = "",
    val title: WpRendered = WpRendered(),
    val excerpt: WpRendered = WpRendered(),
    val content: WpRendered = WpRendered(),
    val categories: List<Int> = emptyList(),
    val _embedded: WpEmbedded? = null,
) {
    val imageUrl: String?
        get() = _embedded?.featuredMedia?.firstOrNull()?.let { m ->
            m.media_details?.sizes?.get("large")?.source_url
                ?: m.media_details?.sizes?.get("medium_large")?.source_url
                ?: m.source_url
        }
    val categoryNames: List<String>
        get() = _embedded?.terms?.flatten()?.filter { it.taxonomy == "category" }?.map { it.name } ?: emptyList()
}

/** WP-native cafe/place post type used only as fallback. Meta keys are sg_*. */
data class WpVenue(
    val id: Int = 0,
    val slug: String = "",
    val link: String = "",
    val title: WpRendered = WpRendered(),
    val excerpt: WpRendered = WpRendered(),
    val content: WpRendered = WpRendered(),
    val meta: WpVenueMeta? = null,
    val _embedded: WpEmbedded? = null,
) {
    fun toVenueDto(type: String, cityName: String = ""): VenueDto {
        val m = meta
        val media = _embedded?.featuredMedia?.firstOrNull()
        val sizes = media?.media_details?.sizes
        return VenueDto(
            id = id, type = type, slug = slug,
            title = HtmlText.decodeEntities(title.rendered),
            url = link,
            excerpt = excerpt.rendered,
            content = content.rendered,
            image = VenueImage(
                thumb = sizes?.get("medium")?.source_url ?: media?.source_url,
                large = sizes?.get("large")?.source_url ?: media?.source_url,
                full = media?.source_url,
            ),
            city = VenueCity(name = cityName),
            website = m?.sg_website.orEmpty(), menu_url = m?.sg_menu_url.orEmpty(),
            avg_cost = m?.sg_avg_cost.orEmpty(), best_for = m?.sg_best_for.orEmpty(),
            address = m?.sg_address.orEmpty(), phone = m?.sg_phone.orEmpty(),
            instagram = m?.sg_instagram.orEmpty(), hours = m?.sg_hours.orEmpty(),
            lat = m?.sg_lat?.takeIf { it.isNotBlank() }, lng = m?.sg_lng?.takeIf { it.isNotBlank() },
            neshan_url = m?.sg_neshan_url.orEmpty(), google_url = m?.sg_google_url.orEmpty(),
            video = m?.sg_video.orEmpty(),
        )
    }
}

data class WpVenueMeta(
    val sg_address: String = "", val sg_phone: String = "", val sg_instagram: String = "",
    val sg_neshan_url: String = "", val sg_google_url: String = "", val sg_website: String = "",
    val sg_menu_url: String = "", val sg_hours: String = "", val sg_lat: String = "",
    val sg_lng: String = "", val sg_price: Int = 0, val sg_avg_cost: String = "",
    val sg_best_for: String = "", val sg_rating: Double = 0.0, val sg_video: String = "",
)

/** Domain model used by every screen (cafe or place). */
data class Venue(
    val id: Int,
    val kind: VenueKind,
    val title: String,
    val slug: String,
    val url: String,
    val imageUrl: String?,
    val thumbUrl: String?,
    val cityName: String,
    val citySlug: String,
    val excerptHtml: String,
    val contentHtml: String,
    val features: List<VenueFeature>,
    val address: String,
    val phone: String,
    val instagram: String,
    val hours: String,
    val bestFor: String,
    val avgCost: String,
    val menuUrl: String,
    val website: String,
    val neshanUrl: String,
    val googleUrl: String,
    val lat: Double?,
    val lng: Double?,
    val featured: Boolean,
    val pros: List<String>,
    val cons: List<String>,
) {
    val hasCoordinates get() = lat != null && lng != null
    companion object {
        fun from(dto: VenueDto, kind: VenueKind) = Venue(
            id = dto.id, kind = kind, title = dto.title, slug = dto.slug, url = dto.url,
            imageUrl = dto.image?.best, thumbUrl = dto.image?.thumb ?: dto.image?.best,
            cityName = dto.city?.name.orEmpty(), citySlug = dto.city?.slug.orEmpty(),
            excerptHtml = dto.excerpt, contentHtml = dto.content,
            features = dto.features, address = dto.address, phone = dto.phone,
            instagram = dto.instagram, hours = dto.hours, bestFor = dto.best_for,
            avgCost = dto.avg_cost, menuUrl = dto.menu_url, website = dto.website,
            neshanUrl = dto.neshan_url, googleUrl = dto.google_url,
            lat = dto.latitude, lng = dto.longitude, featured = dto.featured,
            pros = dto.pros.filter { it.isNotBlank() }, cons = dto.cons.filter { it.isNotBlank() },
        )
    }
}

enum class VenueKind { CAFE, PLACE }

data class Article(
    val id: Int, val title: String, val slug: String, val url: String,
    val imageUrl: String?, val excerptHtml: String, val contentHtml: String,
    val dateFa: String, val categories: List<String>,
) {
    companion object {
        fun from(p: WpPost) = Article(
            id = p.id, title = HtmlText.decodeEntities(p.title.rendered), slug = p.slug, url = p.link,
            imageUrl = p.imageUrl, excerptHtml = p.excerpt.rendered, contentHtml = p.content.rendered,
            dateFa = p.date_fa, categories = p.categoryNames,
        )
    }
}

/** Tiny entity decoder for WP titles ("&#038;" etc.) without pulling in Jsoup here. */
object HtmlText {
    fun decodeEntities(s: String): String = s
        .replace("&#038;", "&").replace("&amp;", "&").replace("&#8211;", "–")
        .replace("&#8212;", "—").replace("&nbsp;", " ").replace("&#039;", "'")
        .replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toIntOrNull()?.let { c -> c.toChar().toString() } ?: it.value }
        .replace(Regex("<[^>]+>"), "").trim()
}
