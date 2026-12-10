package ir.shomalgardha.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.shomalgardha.android.data.model.Article
import ir.shomalgardha.android.data.model.CityDto
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.data.repository.ContentRepository
import ir.shomalgardha.android.data.repository.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class HomeViewModel(
    private val content: ContentRepository,
    private val posts: PostRepository,
) : ViewModel() {
    data class Data(
        val cafes: List<Venue>, val places: List<Venue>,
        val articles: List<Article>, val cities: List<CityDto>,
        val siteName: String = "",
    )
    private val _state = MutableStateFlow<UiState<Data>>(UiState.Loading)
    val state: StateFlow<UiState<Data>> = _state
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    init { load(false) }

    fun refresh() = load(true)
    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (force) _refreshing.value = true
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            try {
                val cafes = content.cafes(force)
                val places = content.places(force)
                val arts = posts.articles(force)
                val cities = runCatching { content.cities(force) }.getOrDefault(emptyList())
                val siteName = runCatching { content.siteName() }.getOrDefault("")
                _state.value = UiState.Success(Data(cafes, places, arts, cities, siteName))
            } catch (e: Exception) {
                _state.value = UiState.Error("اتصال به سرور برقرار نشد. اینترنت را بررسی و دوباره تلاش کنید.")
            } finally { _refreshing.value = false }
        }
    }
}

class VenueListViewModel(private val content: ContentRepository, val kind: String) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Venue>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Venue>>> = _state
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing
    init { load(false) }
    fun refresh() = load(true)
    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (force) _refreshing.value = true
            try {
                _state.value = UiState.Success(
                    if (kind == "place") content.places(force) else content.cafes(force))
            } catch (e: Exception) { _state.value = UiState.Error(loadError(e)) }
            finally { _refreshing.value = false }
        }
    }
}

class VenueDetailViewModel(private val content: ContentRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Venue>>(UiState.Loading)
    val state: StateFlow<UiState<Venue>> = _state
    fun load(kind: String, id: Int) {
        viewModelScope.launch {
            try {
                val v = if (kind == "place") content.placeById(id) else content.cafeById(id)
                _state.value = v?.let { UiState.Success(it) }
                    ?: UiState.Error("این مورد پیدا نشد.")
            } catch (e: Exception) { _state.value = UiState.Error(loadError(e)) }
        }
    }
}

class ArticlesViewModel(private val posts: PostRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Article>>> = _state
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing
    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore
    val hasMore get() = posts.hasMore
    init { load(false) }
    fun refresh() = load(true)
    fun loadMore() {
        if (_loadingMore.value || !posts.hasMore) return
        _loadingMore.value = true
        viewModelScope.launch {
            runCatching { posts.loadMore() }.onSuccess { _state.value = UiState.Success(it) }
            _loadingMore.value = false
        }
    }
    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (force) _refreshing.value = true
            try { _state.value = UiState.Success(posts.articles(force)) }
            catch (e: Exception) { _state.value = UiState.Error(loadError(e)) }
            finally { _refreshing.value = false }
        }
    }
}

class ArticleDetailViewModel(private val posts: PostRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Article>>(UiState.Loading)
    val state: StateFlow<UiState<Article>> = _state
    fun load(id: Int) {
        viewModelScope.launch {
            try {
                val a = posts.articleById(id)
                _state.value = a?.let { UiState.Success(it) } ?: UiState.Error("مقاله پیدا نشد.")
            } catch (e: Exception) { _state.value = UiState.Error(loadError(e)) }
        }
    }
}

class CitiesViewModel(private val content: ContentRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<CityDto>>>(UiState.Loading)
    val state: StateFlow<UiState<List<CityDto>>> = _state
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing
    init { load(false) }
    fun refresh() = load(true)
    private fun load(force: Boolean) {
        viewModelScope.launch {
            if (force) _refreshing.value = true
            try { _state.value = UiState.Success(content.cities(force)) }
            catch (e: Exception) { _state.value = UiState.Error(loadError(e)) }
            finally { _refreshing.value = false }
        }
    }
}

fun loadError(e: Exception): String =
    if (e is java.net.UnknownHostException || e is java.net.SocketTimeoutException ||
        e.cause is java.io.IOException)
        "اتصال به سرور برقرار نشد. اینترنت را بررسی و دوباره تلاش کنید."
    else "خطایی رخ داد. لطفاً دوباره تلاش کنید."

@Suppress("UNCHECKED_CAST")
fun <T : ViewModel> factory(block: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <V : ViewModel> create(modelClass: Class<V>): V = block() as V
    }
