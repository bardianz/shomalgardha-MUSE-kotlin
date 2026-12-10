package ir.shomalgardha.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import ir.shomalgardha.android.data.model.Article
import ir.shomalgardha.android.data.model.ContentBlock
import ir.shomalgardha.android.data.model.HtmlParser
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest700
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass
import ir.shomalgardha.android.ui.theme.SeaTeal

@Composable
fun NetworkImage(url: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val ctx = LocalContext.current
    Box(modifier.background(Brush.linearGradient(listOf(SeaTeal, Forest700)))) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = remember(url) { ImageRequest.Builder(ctx).data(url).crossfade(true).build() },
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Illustrated placeholder: mountain + sun drawn natively.
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(AmberSun, radius = size.minDimension * 0.12f,
                    center = Offset(size.width * 0.78f, size.height * 0.26f))
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width * 0.35f, size.height * 0.45f)
                    lineTo(size.width * 0.55f, size.height * 0.72f)
                    lineTo(size.width * 0.75f, size.height * 0.5f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(path, SeaGlass.copy(alpha = 0.55f))
            }
        }
    }
}

@Composable
fun GlassChip(text: String, dark: Boolean = true, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(
            if (dark) Color.Black.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.85f)
        ).border(1.dp, Color.White.copy(alpha = if (dark) 0.35f else 0.2f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium,
            color = if (dark) Color.White else Forest900, fontWeight = FontWeight.Bold)
    }
}

/** Big editorial venue card used in rails & lists. */
@Composable
fun VenueCard(
    venue: Venue, modifier: Modifier = Modifier, width: androidx.compose.ui.unit.Dp = 250.dp,
    distanceText: String? = null, onClick: () -> Unit,
) {
    Column(
        (if (width >= 900.dp) modifier else modifier.width(width)).clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .clickable { onClick() },
    ) {
        Box(Modifier.fillMaxWidth().height(170.dp)) {
            NetworkImage(venue.imageUrl, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                    startY = 240f)))
            Row(Modifier.align(Alignment.TopStart).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (venue.cityName.isNotBlank()) GlassChip(venue.cityName)
                if (venue.featured) GlassChip("منتخب", dark = true)
            }
            if (distanceText != null) {
                Row(
                    Modifier.align(Alignment.BottomStart).padding(12.dp)
                        .clip(RoundedCornerShape(50)).background(AmberSun)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LocationOn, null, Modifier.size(14.dp), tint = Forest900)
                    Spacer(Modifier.width(4.dp))
                    Text(distanceText, style = MaterialTheme.typography.labelMedium,
                        color = Forest900, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Column(Modifier.padding(16.dp)) {
            Text(venue.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            if (venue.features.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(venue.features.take(3).joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            val sub = venue.address.ifBlank { venue.bestFor }
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(sub, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

@Composable
fun ArticleCard(article: Article, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            .clickable { onClick() }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetworkImage(article.imageUrl, Modifier.size(92.dp).clip(RoundedCornerShape(18.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (article.categories.isNotEmpty())
                Text(article.categories.first(), style = MaterialTheme.typography.labelMedium,
                    color = SeaTeal, fontWeight = FontWeight.Bold)
            Text(article.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(plainExcerpt(article.excerptHtml, 90), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            if (article.dateFa.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(article.dateFa, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (actionText != null && onAction != null) {
            Box(Modifier.clip(RoundedCornerShape(50)).clickable { onAction() }
                .padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(actionText, style = MaterialTheme.typography.labelLarge, color = SeaTeal)
            }
        }
    }
}

@Composable
fun FilterChipRow(options: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            val sel = selected == null
            Box(Modifier.clip(RoundedCornerShape(50))
                .background(if (sel) Forest800 else MaterialTheme.colorScheme.surface)
                .border(1.dp, if (sel) Forest800 else MaterialTheme.colorScheme.outline.copy(alpha = .25f), RoundedCornerShape(50))
                .clickable { onSelect(null) }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                Text("همه", color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
        items(options) { opt ->
            val sel = selected == opt
            Box(Modifier.clip(RoundedCornerShape(50))
                .background(if (sel) AmberSun else MaterialTheme.colorScheme.surface)
                .border(1.dp, if (sel) AmberSun else MaterialTheme.colorScheme.outline.copy(alpha = .25f), RoundedCornerShape(50))
                .clickable { onSelect(opt) }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                Text(opt, color = if (sel) Forest900 else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("اوه…", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Forest800)) {
            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
            Text("تلاش دوباره")
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Native rich-text reader for WordPress HTML (no WebView). Links open externally. */
@Composable
fun HtmlContentView(html: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val blocks = remember(html) { HtmlParser.parse(html) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        blocks.forEach { block ->
            when (block) {
                is ContentBlock.Heading -> Text(
                    block.text,
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineLarge
                        2 -> MaterialTheme.typography.headlineMedium
                        else -> MaterialTheme.typography.titleLarge
                    },
                    modifier = Modifier.padding(top = 10.dp),
                )
                is ContentBlock.Paragraph -> ClickableText(block.text, style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Justify)) { offset ->
                    block.text.getStringAnnotations("URL", offset, offset).firstOrNull()
                        ?.let { openExternal(context, it.item) }
                }
                is ContentBlock.Image -> NaturalImage(block)
                is ContentBlock.Quote -> Row {
                    Box(Modifier.width(4.dp).height(56.dp).clip(RoundedCornerShape(4.dp)).background(AmberSun))
                    Spacer(Modifier.width(12.dp))
                    Text(block.text, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                is ContentBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    block.items.forEachIndexed { i, item ->
                        Row {
                            Text(if (block.ordered) "${Fa.num(i + 1)}." else "•",
                                style = MaterialTheme.typography.bodyLarge, color = SeaTeal, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(10.dp))
                            ClickableText(item, style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface)) { offset ->
                                item.getStringAnnotations("URL", offset, offset).firstOrNull()
                                    ?.let { openExternal(context, it.item) }
                            }
                        }
                    }
                }
                ContentBlock.Divider -> Box(Modifier.fillMaxWidth().height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)))
            }
        }
    }
}

/**
 * Inline article image at its natural aspect ratio: full width, no fixed
 * height, no cropping. Ratio comes from the WP img width/height attributes
 * when present, otherwise from the loaded bitmap's intrinsic size.
 */
@Composable
private fun NaturalImage(block: ContentBlock.Image) {
    val context = LocalContext.current
    val painter = rememberAsyncImagePainter(
        remember(block.url) {
            ImageRequest.Builder(context).data(block.url).crossfade(true).build()
        }
    )
    val intrinsic = painter.intrinsicSize
    val ratio = when {
        block.width > 0 && block.height > 0 -> block.width.toFloat() / block.height
        intrinsic != Size.Unspecified && intrinsic.height > 0f -> intrinsic.width / intrinsic.height
        else -> 4f / 3f
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(SeaTeal, Forest700)))
    ) {
        Image(
            painter = painter,
            contentDescription = block.alt,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun RatingStars(rating: Double) {
    if (rating <= 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, null, Modifier.size(16.dp), tint = AmberSun)
        Spacer(Modifier.width(4.dp))
        Text(Fa.num(rating.toString()), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CircleBackButton(onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.38f))
        .clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = Color.White)
    }
}
