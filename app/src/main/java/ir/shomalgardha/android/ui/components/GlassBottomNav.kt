package ir.shomalgardha.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.shomalgardha.android.ui.Routes
import ir.shomalgardha.android.ui.theme.AmberSoft
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass

private data class GlassNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isCenter: Boolean = false,
)

private val glassDestinations = listOf(
    GlassNavDestination(Routes.HOME, "خانه", Icons.Filled.Home),
    GlassNavDestination(Routes.CAFES, "کافه‌ها", Icons.Filled.LocalCafe),
    GlassNavDestination(Routes.NEARBY, "نزدیک من", Icons.Filled.MyLocation, isCenter = true),
    GlassNavDestination(Routes.PLACES, "جاذبه‌ها", Icons.Filled.Terrain),
    GlassNavDestination(Routes.ARTICLES, "مقالات", Icons.AutoMirrored.Filled.Article),
)

/**
 * Floating Liquid-Glass bottom navigation, built from scratch.
 *
 * Layout contract (positioning correctness):
 * - This component is only ever used inside Scaffold's `bottomBar` slot,
 *   which anchors it to the bottom of the window. It contains no
 *   alignment/offset positioning of its own.
 * - Heights wrap content everywhere: the root Box sizes to its Row child.
 *   No `fillMaxSize` is used inside this component — a full-height child
 *   in a loosely-constrained slot was the root cause of the previous
 *   bar rendering at the top of the screen.
 * - `navigationBarsPadding()` keeps the floating surface clear of the
 *   Android system navigation bar (gesture or 3-button).
 * - The gloss sheen uses `matchParentSize()` (sized by the Row sibling)
 *   and has no pointer input, so tab clicks pass through.
 */
@Composable
fun GlassBottomNavigation(
    selectedRoute: String?,
    onSelect: (String) -> Unit,
) {
    Box(
        Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xE61A382C),
                            Color(0xC8122C22),
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = .28f), Color.White.copy(alpha = .07f))
                    ),
                    RoundedCornerShape(36.dp),
                )
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            glassDestinations.forEach { dest ->
                val selected = selectedRoute == dest.route
                if (dest.isCenter) {
                    CenterGlassTab(dest, selected) { onSelect(dest.route) }
                } else {
                    GlassTab(dest, selected) { onSelect(dest.route) }
                }
            }
        }
        // Top gloss sheen (visual only; sized by the Row via matchParentSize).
        Box(
            Modifier.matchParentSize()
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = .12f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun GlassTab(dest: GlassNavDestination, selected: Boolean, onClick: () -> Unit) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = .16f) else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassPill",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) AmberSun else Color.White.copy(alpha = .78f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassTint",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(60.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pillColor)
            .clickable { onClick() }
            .padding(vertical = 7.dp),
    ) {
        Icon(dest.icon, dest.label, Modifier.size(23.dp), tint = tint)
        Spacer(Modifier.height(3.dp))
        Text(
            dest.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun CenterGlassTab(dest: GlassNavDestination, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "glassCenterScale",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp),
    ) {
        Box(
            Modifier.size(54.dp)
                .scale(scale)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(AmberSoft, AmberSun), radius = 90f))
                .border(1.5.dp, Color.White.copy(alpha = .5f), CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(dest.icon, dest.label, tint = Forest900, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            dest.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) AmberSun else SeaGlass,
            fontWeight = FontWeight.Bold,
        )
    }
}
