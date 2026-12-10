package ir.shomalgardha.android.ui.screens
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.ui.UiState
import ir.shomalgardha.android.ui.components.EmptyState
import ir.shomalgardha.android.ui.components.ErrorState
import ir.shomalgardha.android.ui.components.Fa
import ir.shomalgardha.android.ui.components.FilterChipRow
import ir.shomalgardha.android.ui.components.GlassChip
import ir.shomalgardha.android.ui.components.NetworkImage
import ir.shomalgardha.android.ui.components.VenueCard
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.SeaGlass

@Composable
fun PageHeader(title: String, subtitle: String, count: Int? = null) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (count != null) Text("${Fa.num(count)} مورد", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
fun SearchField(query: String, onChange: (String) -> Unit, hint: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .15f), RoundedCornerShape(50))
        .padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(query, onChange, singleLine = true,
                textStyle = TextStyle(fontFamily = ir.shomalgardha.android.ui.theme.Vazir,
                    color = MaterialTheme.colorScheme.onSurface, fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Editorial list: first result is a full-bleed hero, the rest are wide rows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueListScreen(
    title: String, subtitle: String,
    state: UiState<List<Venue>>,
    onRetry: () -> Unit,
    onOpen: (Int) -> Unit,
    searchable: Boolean = true,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    var query by remember(title) { mutableStateOf("") }
    var city by remember(title) { mutableStateOf<String?>(null) }
    var featuredOnly by remember(title) { mutableStateOf(false) }

    when (state) {
        UiState.Loading -> Column(Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) { Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) }
        }
        is UiState.Error -> Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(70.dp)); ErrorState(state.message, onRetry)
        }
        is UiState.Success -> {
            val all = state.data
            val cities = remember(all) { all.map { it.cityName }.filter { it.isNotBlank() }.distinct() }
            val filtered = all.filter { v ->
                (city == null || v.cityName == city) &&
                (!featuredOnly || v.featured) &&
                (query.isBlank() ||
                    v.title.contains(query, true) || v.address.contains(query, true) ||
                    v.cityName.contains(query, true) ||
                    v.features.any { it.name.contains(query, true) } ||
                    v.bestFor.contains(query, true))
            }
            PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item { Spacer(Modifier.height(6.dp)); PageHeader(title, subtitle, filtered.size) }
                if (searchable) item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SearchField(query, { query = it }, "جستجو در نام، آدرس، ویژگی‌ها…")
                        FilterChipRow(cities, city) { city = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TogglePill("فقط منتخب‌ها", featuredOnly) { featuredOnly = it }
                            if (query.isNotBlank() || city != null || featuredOnly)
                                TogglePill("حذف فیلترها", false) { query = ""; city = null; featuredOnly = false }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item { EmptyState("چیزی پیدا نشد", "فیلترها را کمتر کنید یا عبارت دیگری بنویسید.") }
                } else {
                    item { HeroVenueCard(filtered.first()) { onOpen(filtered.first().id) } }
                    items(filtered.drop(1), key = { it.id }) { v ->
                        VenueCard(v, Modifier.fillMaxWidth().padding(horizontal = 20.dp), width = 1000.dp) { onOpen(v.id) }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TogglePill(label: String, active: Boolean, onClick: (Boolean) -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50))
        .background(if (active) ir.shomalgardha.android.ui.theme.AmberSun else MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .2f), RoundedCornerShape(50))
        .clickable { onClick(!active) }.padding(horizontal = 16.dp, vertical = 9.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge,
            color = if (active) ir.shomalgardha.android.ui.theme.Forest900 else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun HeroVenueCard(venue: Venue, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(300.dp)
        .clip(RoundedCornerShape(30.dp)).clickable { onClick() }) {
        NetworkImage(venue.imageUrl, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = .72f)), startY = 420f)))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (venue.cityName.isNotBlank()) GlassChip(venue.cityName)
                if (venue.featured) GlassChip("منتخب")
            }
            Spacer(Modifier.height(8.dp))
            Text(venue.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 2)
            val sub = venue.address.ifBlank { venue.bestFor }
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = SeaGlass, maxLines = 2)
        }
        Box(Modifier.align(Alignment.TopStart).padding(16.dp)
            .clip(RoundedCornerShape(14.dp)).background(Forest800).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text("پیشنهاد امروز", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}
