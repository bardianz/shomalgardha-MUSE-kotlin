package ir.shomalgardha.android.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.location.LocationProvider
import ir.shomalgardha.android.ui.UiState
import ir.shomalgardha.android.ui.components.EmptyState
import ir.shomalgardha.android.ui.components.ErrorState
import ir.shomalgardha.android.ui.components.Fa
import ir.shomalgardha.android.ui.components.NetworkImage
import ir.shomalgardha.android.ui.components.formatDistance
import ir.shomalgardha.android.ui.components.haversineMeters
import ir.shomalgardha.android.ui.components.openMaps
import ir.shomalgardha.android.ui.theme.AmberSun
import ir.shomalgardha.android.ui.theme.Forest800
import ir.shomalgardha.android.ui.theme.Forest900
import ir.shomalgardha.android.ui.theme.SeaGlass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class NearbyLocationState { UNKNOWN, LOCATING, READY, GPS_OFF_WITH_FIX, GPS_OFF, NO_FIX }

class NearbyViewModel(private val provider: LocationProvider) : ViewModel() {

    private val _locState = MutableStateFlow(NearbyLocationState.UNKNOWN)
    val locState: StateFlow<NearbyLocationState> = _locState

    private val _lat = MutableStateFlow<Double?>(null)
    val lat: StateFlow<Double?> = _lat
    private val _lng = MutableStateFlow<Double?>(null)
    val lng: StateFlow<Double?> = _lng

    /**
     * Resolve a fix. Safe to call repeatedly / concurrently-cancelled:
     * [LocationProvider] never throws and every resume is guarded, so this
     * ViewModel cannot crash the process regardless of permission races.
     */
    suspend fun locate() {
        if (_locState.value == NearbyLocationState.LOCATING) return
        _locState.value = NearbyLocationState.LOCATING
        val fix = runCatching { provider.current() }.getOrNull()
        val gpsOn = runCatching { provider.isGpsEnabled() }.getOrDefault(false)
        when {
            fix != null -> {
                _lat.value = fix.latitude
                _lng.value = fix.longitude
                _locState.value = if (gpsOn) NearbyLocationState.READY else NearbyLocationState.GPS_OFF_WITH_FIX
            }
            !gpsOn -> _locState.value = NearbyLocationState.GPS_OFF
            else -> {
                val last = runCatching { provider.lastKnown() }.getOrNull()
                if (last != null) {
                    _lat.value = last.latitude
                    _lng.value = last.longitude
                    _locState.value = NearbyLocationState.NO_FIX // has (stale) fix; UI can still use it via lat/lng
                } else _locState.value = NearbyLocationState.NO_FIX
            }
        }
    }

    fun resetToAskPermission() {
        _locState.value = NearbyLocationState.UNKNOWN
        _lat.value = null; _lng.value = null
    }
}

@Suppress("UNCHECKED_CAST")
private fun nearbyFactory(provider: LocationProvider): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NearbyViewModel(provider) as T
    }

@Composable
fun NearbyCafesScreen(
    cafesState: UiState<List<Venue>>,
    onRetryCafes: () -> Unit,
    onOpenCafe: (Int) -> Unit,
) {
    val context = LocalContext.current
    val provider = remember { LocationProvider(context) }
    val vm: NearbyViewModel = viewModel(factory = nearbyFactory(provider))
    val locState by vm.locState.collectAsState()
    val userLat by vm.lat.collectAsState()
    val userLng by vm.lng.collectAsState()
    var maxRadiusKm by remember { mutableStateOf<Double?>(null) }

    var denied by remember { mutableStateOf(false) }
    var pendingLocate by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            pendingLocate = true
        } else {
            denied = true
        }
    }
    fun ensurePermission() {
        denied = false
        if (provider.hasPermission()) {
            pendingLocate = true
        } else {
            launcher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    // Permission is checked (never requested) when the screen appears.
    // The runtime request happens only from the explicit button / refresh.
    LaunchedEffect(Unit) {
        if (provider.hasPermission()) pendingLocate = true
    }
    LaunchedEffect(pendingLocate) {
        if (pendingLocate) {
            vm.locate()
            pendingLocate = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        NearbyHeader(
            onRelocate = { ensurePermission() },
            locating = locState == NearbyLocationState.LOCATING,
        )
        when {
            denied -> PermissionCard(
                title = "مجوز موقعیت داده نشد",
                body = "بدون موقعیت نمی‌توانیم فاصله‌ها را حساب کنیم. می‌توانی از تنظیمات گوشی مجوز را فعال کنی، یا به فهرست کامل کافه‌ها سر بزنی.",
                button = "باز کردن تنظیمات",
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            )
            locState == NearbyLocationState.LOCATING -> Column(
                Modifier.fillMaxWidth().padding(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(16.dp))
                Text("در حال پیدا کردن موقعیت تو…", style = MaterialTheme.typography.titleMedium)
                Text(
                    "GPS را روشن کن و کنار پنجره باش؛ معمولاً چند ثانیه طول می‌کشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
            locState == NearbyLocationState.GPS_OFF -> PermissionCard(
                title = "GPS خاموش است",
                body = "برای نمایش نزدیک‌ترین کافه‌ها، مکان‌یابی گوشی را روشن کن.",
                button = "روشن کردن مکان‌یابی",
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                },
            )
            locState == NearbyLocationState.NO_FIX && userLat == null -> PermissionCard(
                title = "موقعیتی دریافت نشد",
                body = "سیگنال GPS ضعیف بود یا مکان‌یابی خاموش است. دوباره تلاش کن؛ اگر نشد، مطمئن شو Location در تنظیمات روشن است.",
                button = "تلاش دوباره",
                onClick = { ensurePermission() },
            )
            locState == NearbyLocationState.UNKNOWN && userLat == null -> PermissionCard(
                title = "موقعیت تو، برای پیدا کردن نزدیک‌ترین کافه",
                body = "برای مرتب‌کردن کافه‌ها بر اساس فاصله، به موقعیت فعلی‌ات نیاز داریم. موقعیت فقط روی همین گوشی حساب می‌شود و هیچ‌جا ارسال نمی‌شود.",
                button = "مجوز موقعیت را بده",
                onClick = { ensurePermission() },
            )
            else -> {
                val lat = userLat; val lng = userLng
                if (lat != null && lng != null) {
                    if (locState == NearbyLocationState.GPS_OFF_WITH_FIX) {
                        Text(
                            "GPS خاموش است؛ از آخرین موقعیت شناخته‌شده استفاده می‌کنیم.",
                            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error,
                        )
                    }
                    NearbyList(
                        userLat = lat, userLng = lng,
                        cafesState = cafesState, onRetryCafes = onRetryCafes, onOpenCafe = onOpenCafe,
                        maxRadiusKm = maxRadiusKm, onRadius = { maxRadiusKm = it },
                    )
                } else {
                    PermissionCard(
                        title = "موقعیتی دریافت نشد",
                        body = "دوباره تلاش کن؛ اگر نشد، مطمئن شو مکان‌یابی گوشی روشن است.",
                        button = "تلاش دوباره",
                        onClick = { ensurePermission() },
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyHeader(onRelocate: () -> Unit, locating: Boolean) {
    Box(
        Modifier.fillMaxWidth().background(
            Brush.verticalGradient(listOf(Forest900, Forest800))
        )
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(AmberSun),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.MyLocation, null, tint = Forest900, modifier = Modifier.size(27.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("نزدیک من", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "کافه‌هایی که مختصات دارند، از نزدیک‌ترین",
                        style = MaterialTheme.typography.bodyMedium, color = SeaGlass,
                    )
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = .14f))
                        .clickable { onRelocate() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (locating) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Refresh, "به‌روزرسانی موقعیت", tint = Color.White, modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(title: String, body: String, button: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface).padding(26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.LocationOn, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.secondary)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onClick, shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Forest800),
        ) { Text(button) }
    }
}

@Composable
private fun NearbyList(
    userLat: Double,
    userLng: Double,
    cafesState: UiState<List<Venue>>,
    onRetryCafes: () -> Unit,
    onOpenCafe: (Int) -> Unit,
    maxRadiusKm: Double?,
    onRadius: (Double?) -> Unit,
) {
    val context = LocalContext.current
    when (cafesState) {
        UiState.Loading -> Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            repeat(3) {
                Box(
                    Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
        is UiState.Error -> ErrorState(cafesState.message, onRetryCafes)
        is UiState.Success -> {
            val withCoords = cafesState.data.filter { it.hasCoordinates }
            val noCoords = cafesState.data.size - withCoords.size
            // lat/lng are guaranteed non-null by hasCoordinates; still unwrap safely.
            val sorted = withCoords.mapNotNull { v ->
                val vLat = v.lat ?: return@mapNotNull null
                val vLng = v.lng ?: return@mapNotNull null
                v to haversineMeters(userLat, userLng, vLat, vLng)
            }.filter { maxRadiusKm == null || it.second <= maxRadiusKm * 1000 }
                .sortedBy { it.second }

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "${Fa.num(withCoords.size)} کافه مختصات‌دار" +
                                if (noCoords > 0) " · ${Fa.num(noCoords)} کافه بدون مختصات (نمایش داده نمی‌شوند)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(null as Double?, 5.0, 20.0, 50.0).forEach { r ->
                                val sel = maxRadiusKm == r
                                Box(
                                    Modifier.clip(RoundedCornerShape(50))
                                        .background(if (sel) AmberSun else MaterialTheme.colorScheme.surface)
                                        .clickable { onRadius(r) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        if (r == null) "همه فاصله‌ها" else "تا ${Fa.num(r.toInt())} کیلومتر",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (sel) Forest900 else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                if (sorted.isEmpty()) {
                    item {
                        EmptyState(
                            if (withCoords.isEmpty()) "کافه‌ای با مختصات نیست" else "در این شعاع کافه‌ای نیست",
                            if (withCoords.isEmpty()) "در حال حاضر هیچ کافه‌ای مختصات ثبت‌شده ندارد."
                            else "شعاع را بیشتر کن تا کافه‌های دورتر هم نشان داده شوند.",
                        )
                    }
                }
                itemsIndexed(sorted, key = { _, p -> p.first.id }) { index, (venue, dist) ->
                    val isNearest = index == 0
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onOpenCafe(venue.id) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            NetworkImage(venue.thumbUrl, Modifier.size(92.dp).clip(RoundedCornerShape(20.dp)))
                            Box(
                                Modifier.align(Alignment.TopStart).padding(6.dp).size(26.dp)
                                    .clip(CircleShape).background(if (isNearest) AmberSun else Forest800),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    Fa.num(index + 1), style = MaterialTheme.typography.labelMedium,
                                    color = if (isNearest) Forest900 else Color.White, fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            if (isNearest) Text(
                                "نزدیک‌ترین", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold,
                            )
                            Text(venue.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                listOf(venue.cityName, venue.address.ifBlank { venue.bestFor })
                                    .filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.clip(RoundedCornerShape(50)).background(
                                    if (isNearest) AmberSun else MaterialTheme.colorScheme.surfaceVariant
                                ).padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.Navigation, null, Modifier.size(13.dp),
                                    tint = if (isNearest) Forest900 else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    formatDistance(dist), style = MaterialTheme.typography.labelMedium,
                                    color = if (isNearest) Forest900 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Text(
                                when {
                                    dist < 500 -> "در چند قدمی!"
                                    dist < 2000 -> "پیاده هم می‌رسی"
                                    dist < 10000 -> "با ماشین حدود ${Fa.num(Math.round(dist / 500).toInt())} دقیقه"
                                    else -> "دورتره؛ برای آخر هفته"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (venue.hasCoordinates) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(Forest800)
                                    .clickable { openMaps(context, venue.lat, venue.lng, venue.title, venue.googleUrl) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Navigation, "مسیریابی", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
