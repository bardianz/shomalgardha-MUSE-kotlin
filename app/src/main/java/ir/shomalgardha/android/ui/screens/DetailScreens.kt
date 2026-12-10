package ir.shomalgardha.android.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.shomalgardha.android.data.model.Article
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.data.model.VenueKind
import ir.shomalgardha.android.ui.UiState
import ir.shomalgardha.android.ui.components.CircleBackButton
import ir.shomalgardha.android.ui.components.ErrorState
import ir.shomalgardha.android.ui.components.GlassChip
import ir.shomalgardha.android.ui.components.HtmlContentView
import ir.shomalgardha.android.ui.components.NetworkImage
import ir.shomalgardha.android.data.model.isValidHttpUrl
import ir.shomalgardha.android.ui.components.dial
import ir.shomalgardha.android.ui.components.isValidInstagram
import ir.shomalgardha.android.ui.components.isValidPhone
import ir.shomalgardha.android.ui.components.openExternal
import ir.shomalgardha.android.ui.components.openInstagram
import ir.shomalgardha.android.ui.components.openMaps
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VenueDetailScreen(
    state: UiState<Venue>, kind: VenueKind, onBack: () -> Unit,
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (state) {
            UiState.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
            is UiState.Error -> Column(Modifier.fillMaxSize().padding(bottom = 90.dp)) {
                Spacer(Modifier.height(90.dp)); ErrorState(state.message, onBack)
            }
            is UiState.Success -> {
                val v = state.data
                val canRoute = v.hasCoordinates
                val canCall = isValidPhone(v.phone)
                val canMenu = v.menuUrl.isValidHttpUrl()
                val canInstagram = isValidInstagram(v.instagram)
                val canWebsite = v.website.isValidHttpUrl()
                val hasInfo = v.address.isNotBlank() || v.hours.isNotBlank() ||
                    v.bestFor.isNotBlank() || v.avgCost.isNotBlank() || canCall

                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(bottom = 120.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(380.dp)) {
                        NetworkImage(v.imageUrl, Modifier.fillMaxSize())
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = .3f), Color.Transparent, Color.Black.copy(alpha = .65f)),
                                    startY = 0f,
                                )
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircleBackButton(onBack)
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = .38f))
                                    .clickable {
                                        val text = buildString {
                                            append(v.title)
                                            if (v.url.isValidHttpUrl()) append("\n").append(v.url)
                                        }
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, v.title)
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        runCatching {
                                            ContextCompat.startActivity(
                                                context,
                                                Intent.createChooser(send, "اشتراک‌گذاری"), null,
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Share, "اشتراک‌گذاری", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassChip(if (kind == VenueKind.CAFE) "کافه" else "جاذبه گردشگری")
                                if (v.cityName.isNotBlank()) GlassChip(v.cityName)
                                if (v.featured) GlassChip("منتخب")
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(v.title, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        }
                    }

                    Column(
                        Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Spacer(Modifier.height(2.dp))

                        // Primary actions — near the top, before the introduction.
                        // Each action is rendered only when its data is valid.
                        if (canRoute || canCall || canMenu || canInstagram || canWebsite) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (canRoute) ActionTile("مسیریابی", Icons.Filled.LocationOn, true, Modifier.weight(1f)) {
                                    openMaps(context, v.lat, v.lng, v.title, v.googleUrl.ifBlank { v.neshanUrl })
                                }
                                if (canCall) ActionTile("تماس", Icons.Filled.Call, !canRoute, Modifier.weight(1f)) { dial(context, v.phone) }
                                if (canMenu) ActionTile("منو", Icons.AutoMirrored.Filled.MenuBook, false, Modifier.weight(1f)) { openExternal(context, v.menuUrl) }
                                if (canInstagram) ActionTile("اینستاگرام", Icons.Filled.PhotoCamera, false, Modifier.weight(1f)) { openInstagram(context, v.instagram) }
                                if (canWebsite) ActionTile("وب‌سایت", Icons.Filled.Language, false, Modifier.weight(1f)) { openExternal(context, v.website) }
                            }
                        }

                        if (hasInfo) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .1f), RoundedCornerShape(24.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (v.address.isNotBlank())
                                    InfoRow(
                                        Icons.Filled.LocationOn, "آدرس", v.address,
                                        onClick = if (canRoute) {
                                            { openMaps(context, v.lat, v.lng, v.title, v.googleUrl.ifBlank { v.neshanUrl }) }
                                        } else null,
                                    )
                                if (v.hours.isNotBlank()) InfoRow(Icons.Filled.Schedule, "ساعت کاری", v.hours, null)
                                if (v.bestFor.isNotBlank()) InfoRow(Icons.Filled.Star, "مناسب برای", v.bestFor, null)
                                if (v.avgCost.isNotBlank()) InfoRow(Icons.Filled.Wallet, "هزینه متوسط", v.avgCost, null)
                                if (canCall) InfoRow(Icons.Filled.Call, "تماس", v.phone) { dial(context, v.phone) }
                            }
                        }

                        if (v.features.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("ویژگی‌ها", style = MaterialTheme.typography.titleLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    v.features.forEach { f ->
                                        Box(
                                            Modifier.clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .15f), RoundedCornerShape(50))
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                        ) {
                                            Text(
                                                (f.icon.takeIf { it.isNotBlank() }?.plus("  ") ?: "") + f.name,
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (v.pros.isNotEmpty() || v.cons.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                if (v.pros.isNotEmpty()) ProsConsBox("نقاط قوت", v.pros, good = true, Modifier.weight(1f))
                                if (v.cons.isNotEmpty()) ProsConsBox("نقاط ضعف", v.cons, good = false, Modifier.weight(1f))
                            }
                        }

                        if (v.contentHtml.isNotBlank()) {
                            Text(
                                if (kind == VenueKind.CAFE) "درباره این کافه" else "درباره این جاذبه",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            HtmlContentView(v.contentHtml)
                        }

                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, onClick: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        verticalAlignment = Alignment.Top) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Forest800),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = SeaGlass, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ProsConsBox(title: String, items: List<String>, good: Boolean, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .1f), RoundedCornerShape(20.dp))
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = if (good) MaterialTheme.colorScheme.secondary else ir.shomalgardha.android.ui.theme.CoralPop)
        items.forEach { item ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(if (good) Icons.Filled.Check else Icons.Filled.Close, null, Modifier.size(18.dp),
                    tint = if (good) MaterialTheme.colorScheme.secondary else ir.shomalgardha.android.ui.theme.CoralPop)
                Spacer(Modifier.width(6.dp))
                Text(item, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ActionTile(
    label: String, icon: ImageVector, primary: Boolean, modifier: Modifier, onClick: () -> Unit,
) {
    Column(
        modifier.height(72.dp).clip(RoundedCornerShape(20.dp))
            .background(if (primary) AmberSun else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (primary) AmberSun else MaterialTheme.colorScheme.outline.copy(alpha = .12f),
                RoundedCornerShape(20.dp),
            )
            .clickable { onClick() }.padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (primary) Forest900 else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(5.dp))
        Text(
            label, style = MaterialTheme.typography.labelMedium,
            color = if (primary) Forest900 else MaterialTheme.colorScheme.onSurface, maxLines = 1,
        )
    }
}

@Composable
fun ArticleDetailScreen(state: UiState<Article>, onBack: () -> Unit) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (state) {
            UiState.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
            is UiState.Error -> Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(90.dp)); ErrorState(state.message, onBack)
            }
            is UiState.Success -> {
                val a = state.data
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp)) {
                    Box(Modifier.fillMaxWidth().height(340.dp)) {
                        NetworkImage(a.imageUrl, Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = .28f), Color.Transparent, Color.Black.copy(alpha = .6f)))))
                        Box(Modifier.padding(18.dp)) { CircleBackButton(onBack) }
                        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                            if (a.categories.isNotEmpty()) GlassChip(a.categories.first())
                            Spacer(Modifier.height(8.dp))
                            Text(a.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            if (a.dateFa.isNotBlank()) Text(a.dateFa, style = MaterialTheme.typography.labelLarge, color = SeaGlass)
                        }
                    }
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HtmlContentView(a.contentHtml)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { openExternal(context, a.url) }.padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("خواندن در وب‌سایت", style = MaterialTheme.typography.titleMedium)
                                Text("shomalgardha.ir", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("باز کردن ↗", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}
