package ir.shomalgardha.android.ui.screens
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.shomalgardha.android.data.model.Article
import ir.shomalgardha.android.data.model.CityDto
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.ui.UiState
import ir.shomalgardha.android.ui.components.ArticleCard
import ir.shomalgardha.android.ui.components.EmptyState
import ir.shomalgardha.android.ui.components.ErrorState
import ir.shomalgardha.android.ui.components.Fa
import ir.shomalgardha.android.ui.components.FilterChipRow
import ir.shomalgardha.android.ui.components.NetworkImage
import ir.shomalgardha.android.ui.components.VenueCard
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.SeaGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleListScreen(
    state: UiState<List<Article>>,
    loadingMore: Boolean,
    hasMore: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (Int) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    when (state) {
        UiState.Loading -> Column(Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) }
        }
        is UiState.Error -> Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(70.dp)); ErrorState(state.message, onRetry)
        }
        is UiState.Success -> {
            val all = state.data
            val cats = remember(all) { all.flatMap { it.categories }.distinct() }
            val filtered = all.filter { a ->
                (category == null || category in a.categories) &&
                (query.isBlank() || a.title.contains(query, true))
            }
            PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Spacer(Modifier.height(6.dp))
                        PageHeader("مجله شمال‌گرد", "نوشته‌هایی برای قبل از سفر و بعد از کافه‌گردی", all.size)
                        SearchField(query, { query = it }, "جستجو در عنوان مقالات…")
                        if (cats.isNotEmpty()) FilterChipRow(cats, category) { category = it }
                    }
                }
                if (filtered.isEmpty()) item { EmptyState("مقاله‌ای پیدا نشد", "عبارت یا دسته دیگری را امتحان کنید.") }
                items(filtered, key = { it.id }) { a ->
                    Box(Modifier.padding(horizontal = 20.dp)) { ArticleCard(a) { onOpen(a.id) } }
                }
                if (hasMore && category == null && query.isBlank()) item {
                    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        else Text("مقالات بیشتر", Modifier.clip(RoundedCornerShape(50))
                            .background(Forest800).clickable { onLoadMore() }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                            color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesScreen(
    state: UiState<List<CityDto>>,
    onRetry: () -> Unit,
    onOpenCity: (String, String) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    when (state) {
        UiState.Loading -> Column(Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) }
        }
        is UiState.Error -> Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(70.dp)); ErrorState(state.message, onRetry)
        }
        is UiState.Success -> {
            val all = state.data.sortedByDescending { it.totalCount }
            val filtered = all.filter { query.isBlank() || it.name.contains(query, true) }
            PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Spacer(Modifier.height(6.dp))
                        PageHeader("شهرهای شمال", "هر شهر، یک حال‌وهوای خودش", all.count { it.totalCount > 0 })
                        SearchField(query, { query = it }, "جستجوی شهر…")
                    }
                }
                if (filtered.isEmpty()) item { EmptyState("شهری پیدا نشد", "نام دیگری را امتحان کنید.") }
                items(filtered, key = { it.id }) { city -> CityRow(city) { onOpenCity(city.slug, city.name) } }
            }
        }
        }
    }
}

@Composable
private fun CityRow(city: CityDto, onClick: () -> Unit) {
    val image = remember(city.slug) { cityImages[city.slug] }
    Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(150.dp)
        .clip(RoundedCornerShape(28.dp)).clickable { onClick() }) {
        if (image != null) NetworkImage(image, Modifier.fillMaxSize())
        else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Forest800, SeaGlass.copy(alpha = .7f)))))
            Canvas(Modifier.fillMaxSize()) {
                val p = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width * .4f, size.height * .4f)
                    lineTo(size.width * .62f, size.height * .72f)
                    lineTo(size.width * .8f, size.height * .5f)
                    lineTo(size.width, size.height); close()
                }
                drawPath(p, Color.White.copy(alpha = .22f))
                drawCircle(AmberSun, size.minDimension * .1f, Offset(size.width * .82f, size.height * .3f))
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = .62f)), startY = 200f)))
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(city.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${Fa.num(city.cafe_count)} کافه", style = MaterialTheme.typography.labelLarge, color = SeaGlass)
                Text("${Fa.num(city.place_count)} جاذبه", style = MaterialTheme.typography.labelLarge, color = SeaGlass)
                if (city.totalCount == 0) Text("به‌زودی…", style = MaterialTheme.typography.labelLarge, color = AmberSun)
            }
        }
        Text(Fa.num(city.totalCount), Modifier.align(Alignment.TopStart).padding(16.dp)
            .clip(RoundedCornerShape(14.dp)).background(AmberSun).padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge, color = ir.shomalgardha.android.ui.theme.Forest900,
            fontWeight = FontWeight.Black)
    }
}

// Representative hero photos per well-known city (picked from live venue images at runtime would need
// cross-requests; these URL constants are only decorative card art and are replaced by real venue
// photos automatically when the city has venues — see CityDetailScreen. Kept empty by default so
// no image is ever hardcoded as *content*.)
private val cityImages: Map<String, String> = emptyMap()

@Composable
fun CityDetailScreen(
    cityName: String,
    citySlug: String,
    cafes: List<Venue>,
    places: List<Venue>,
    loading: Boolean,
    onBack: () -> Unit,
    onCafe: (Int) -> Unit,
    onPlace: (Int) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(260.dp)) {
                val hero = (cafes + places).firstOrNull()?.imageUrl
                NetworkImage(hero, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = .25f), Color.Transparent, Color.Black.copy(alpha = .65f)))))
                Box(Modifier.padding(18.dp)) {
                    ir.shomalgardha.android.ui.components.CircleBackButton(onBack)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    Text(cityName, style = MaterialTheme.typography.displayLarge, color = Color.White)
                    Text("${Fa.num(cafes.size)} کافه · ${Fa.num(places.size)} جاذبه",
                        style = MaterialTheme.typography.bodyLarge, color = SeaGlass)
                }
            }
        }
        if (loading) item { Text("در حال بارگذاری…", Modifier.padding(horizontal = 20.dp)) }
        if (cafes.isNotEmpty()) {
            item { Box(Modifier.padding(horizontal = 20.dp)) { Text("کافه‌های $cityName", style = MaterialTheme.typography.headlineMedium) } }
            items(cafes, key = { "c" + it.id }) { v ->
                Box(Modifier.padding(horizontal = 20.dp)) {
                    VenueCard(v, Modifier.fillMaxWidth(), width = 1000.dp) { onCafe(v.id) }
                }
            }
        }
        if (places.isNotEmpty()) {
            item { Box(Modifier.padding(horizontal = 20.dp)) { Text("جاذبه‌های $cityName", style = MaterialTheme.typography.headlineMedium) } }
            items(places, key = { "p" + it.id }) { v ->
                Box(Modifier.padding(horizontal = 20.dp)) {
                    VenueCard(v, Modifier.fillMaxWidth(), width = 1000.dp) { onPlace(v.id) }
                }
            }
        }
        if (!loading && cafes.isEmpty() && places.isEmpty()) {
            item { EmptyState("هنوز چیزی در $cityName منتشر نشده", "به‌زودی کافه و جاذبه‌های این شهر اضافه می‌شود.") }
        }
    }
}
