package ir.shomalgardha.android.ui.screens
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ir.shomalgardha.android.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.ui.UiState
import ir.shomalgardha.android.ui.components.ArticleCard
import ir.shomalgardha.android.ui.components.EmptyState
import ir.shomalgardha.android.ui.components.ErrorState
import ir.shomalgardha.android.ui.components.Fa
import ir.shomalgardha.android.ui.components.GlassChip
import ir.shomalgardha.android.ui.components.NetworkImage
import ir.shomalgardha.android.ui.components.SectionHeader
import ir.shomalgardha.android.ui.components.VenueCard
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState<ir.shomalgardha.android.ui.HomeViewModel.Data>,
    onRetry: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onCafe: (Int) -> Unit,
    onPlace: (Int) -> Unit,
    onArticle: (Int) -> Unit,
    onSeeCafes: () -> Unit,
    onSeeArticles: () -> Unit,
    onSeePlaces: () -> Unit,
    onSeeCities: () -> Unit,
    onNearby: () -> Unit,
    onCity: (String, String) -> Unit,
) {
    when (state) {
        UiState.Loading -> HomeSkeleton()
        is UiState.Error -> Column(Modifier.fillMaxSize()) { Spacer(Modifier.height(80.dp)); ErrorState(state.message, onRetry) }
        is UiState.Success -> {
            val d = state.data
            PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                item { HeroHeader(d.cafes, onCafe, onNearby, d.siteName) }
                item {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        // stats strip
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .1f), RoundedCornerShape(24.dp))
                            .padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat(Fa.num(d.cafes.size), "کافه")
                            Stat(Fa.num(d.places.size), "جاذبه")
                            Stat(Fa.num(d.cities.count { it.totalCount > 0 }), "شهر")
                            Stat(Fa.num(d.articles.size), "مقاله")
                        }
                    }
                }
                if (d.cafes.isNotEmpty()) item {
                    Column {
                        Box(Modifier.padding(horizontal = 20.dp)) {
                            SectionHeader("آخرین کافه‌های بررسی‌شده", "دست‌چین شمال‌گردها", "همه کافه‌ها", onSeeCafes)
                        }
                        Spacer(Modifier.height(14.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(d.cafes) { VenueCard(it, onClick = { onCafe(it.id) }) }
                        }
                    }
                }
                item {
                    // Nearby CTA — wide forest banner
                    Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Forest800, Forest900)))
                        .clickable { onNearby() }.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("نزدیک‌ترین کافه به تو", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Spacer(Modifier.height(4.dp))
                            Text("با GPS پیداش می‌کنیم؛ فقط کافه‌هایی که مختصات دارن.",
                                style = MaterialTheme.typography.bodyMedium, color = SeaGlass)
                        }
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(AmberSun),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.LocationOn, null, tint = Forest900, modifier = Modifier.size(30.dp))
                        }
                    }
                }
                if (d.places.isNotEmpty()) item {
                    Column {
                        Box(Modifier.padding(horizontal = 20.dp)) {
                            SectionHeader("جاذبه‌های طبیعت", "دریاچه، سد و دل جنگل", "همه جاذبه‌ها", onSeePlaces)
                        }
                        Spacer(Modifier.height(14.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(d.places) { VenueCard(it, onClick = { onPlace(it.id) }) }
                        }
                    }
                }
                if (d.articles.isNotEmpty()) item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader("تازه‌ترین نوشته‌ها", "مجله شمال‌گردها", "همه مقالات", onSeeArticles)
                        d.articles.take(3).forEach { a -> ArticleCard(a) { onArticle(a.id) } }
                    }
                }
                if (d.cities.isNotEmpty()) item {
                    Column {
                        Box(Modifier.padding(horizontal = 20.dp)) {
                            SectionHeader("شهرها، یک‌به‌یک", "از کجا شروع کنیم؟", "همه شهرها", onSeeCities)
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(d.cities.filter { it.totalCount > 0 }) { city ->
                                Box(Modifier.clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .15f), RoundedCornerShape(50))
                                    .clickable { onCity(city.slug, city.name) }
                                    .padding(horizontal = 18.dp, vertical = 12.dp)) {
                                    Text("${city.name}  ·  ${Fa.num(city.totalCount)}",
                                        style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                if (d.cafes.isEmpty() && d.places.isEmpty() && d.articles.isEmpty()) {
                    item { EmptyState("هنوز چیزی منتشر نشده", "به‌زودی محتوای تازه می‌رسد.") }
                }
            }
        }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.secondary)
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HomeSkeleton() {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(300.dp).background(Forest800))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) { Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HeroHeader(featured: List<Venue>, onCafe: (Int) -> Unit, onNearby: () -> Unit, siteName: String = "") {
    val heroes = featured.filter { it.featured }.ifEmpty { featured }.take(5)
    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Forest900, Forest800)))) {
        // decorative waves
        Canvas(Modifier.fillMaxWidth().height(340.dp)) {
            val p = Path().apply {
                moveTo(0f, size.height * 0.82f)
                quadraticBezierTo(size.width * .25f, size.height * .68f, size.width * .5f, size.height * .82f)
                quadraticBezierTo(size.width * .75f, size.height * .96f, size.width, size.height * .82f)
                lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            drawPath(p, SeaGlass.copy(alpha = 0.16f))
            drawCircle(AmberSun.copy(alpha = .9f), size.minDimension * .07f,
                Offset(size.width * .84f, size.height * .18f))
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 34.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(siteName.ifBlank { "شمال گرد ها" }, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("کافه و طبیعت‌گردی در شمال", style = MaterialTheme.typography.labelMedium, color = SeaGlass)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("شمال،\nاین‌بار متفاوت.", style = MaterialTheme.typography.displayLarge, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text("کافه‌های دنج، دریاچه‌های مه‌آلود و شهرهایی که باید یک بار دید.",
                style = MaterialTheme.typography.bodyMedium, color = SeaGlass)
            Spacer(Modifier.height(20.dp))
            if (heroes.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { heroes.size })
                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(pagerState, heroes.size) {
                    if (heroes.size <= 1) return@LaunchedEffect
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (true) {
                            delay(5_000)
                            if (!pagerState.isScrollInProgress) {
                                pagerState.animateScrollToPage((pagerState.currentPage + 1) % heroes.size)
                            }
                        }
                    }
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                    val v = heroes[page]
                    Box(Modifier.fillMaxWidth().height(210.dp).padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(28.dp)).clickable { onCafe(v.id) }) {
                        NetworkImage(v.imageUrl, Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .68f)),
                                startY = 260f)))
                        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (v.cityName.isNotBlank()) GlassChip(v.cityName)
                                if (v.featured) GlassChip("منتخب سردبیر")
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(v.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 2)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(heroes.size) { i ->
                        Box(Modifier.size(if (i == pagerState.currentPage) 22.dp else 7.dp, 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i == pagerState.currentPage) AmberSun else Color.White.copy(alpha = .4f)))
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                    Text("در حال آماده‌سازی…", color = SeaGlass)
                }
            }
        }
    }
}
