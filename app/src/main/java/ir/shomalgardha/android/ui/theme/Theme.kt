package ir.shomalgardha.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.shomalgardha.android.R

// Shomal palette: deep Caspian forest, sea-glass teal, warm amber sun, cream paper.
val Forest900 = Color(0xFF0C2721)
val Forest800 = Color(0xFF10352C)
val Forest700 = Color(0xFF17453A)
val SeaTeal = Color(0xFF2E7D6B)
val SeaGlass = Color(0xFF7FC8B5)
val AmberSun = Color(0xFFE9A93B)
val AmberSoft = Color(0xFFF3C96B)
val Paper = Color(0xFFF6F1E7)
val PaperDim = Color(0xFFEFE7D8)
val Ink = Color(0xFF1C2A26)
val InkMuted = Color(0xFF5F726B)
val CoralPop = Color(0xFFE2703A)

val Vazir = FontFamily(
    Font(R.font.vazir_regular, FontWeight.Normal),
    Font(R.font.vazir_medium, FontWeight.Medium),
    Font(R.font.vazir_bold, FontWeight.Bold),
    Font(R.font.vazir_extrabold, FontWeight.ExtraBold),
    Font(R.font.vazir_black, FontWeight.Black),
)

private val LightColors = lightColorScheme(
    primary = Forest700, onPrimary = Paper,
    secondary = SeaTeal, onSecondary = Color.White,
    tertiary = AmberSun, onTertiary = Forest900,
    background = Paper, onBackground = Ink,
    surface = Color(0xFFFFFBF2), onSurface = Ink,
    surfaceVariant = PaperDim, onSurfaceVariant = InkMuted,
    error = CoralPop,
)
private val DarkColors = darkColorScheme(
    primary = SeaGlass, onPrimary = Forest900,
    secondary = AmberSun, tertiary = AmberSoft,
    background = Forest900, onBackground = Paper,
    surface = Forest800, onSurface = Paper,
    surfaceVariant = Forest700, onSurfaceVariant = SeaGlass,
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 52.sp),
    headlineLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

@Composable
fun ShomalgardhaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
