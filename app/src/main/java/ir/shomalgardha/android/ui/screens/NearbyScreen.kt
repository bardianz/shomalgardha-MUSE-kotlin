package ir.shomalgardha.android.ui.screens

import android.Manifest
import android.content.Intent
import android.location.Location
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
import androidx.lifecycle.viewModelScope
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.data.repository.ContentRepository
import ir.shomalgardha.android.location.LocationProvider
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NearbyStatus { IDLE, LOADING, READY, NO_PERMISSION, GPS_OFF, NO_FIX, ERROR }

data class NearbyItem(val venue: Venue, val distanceMeters: Double)

data class NearbyState(
    val status: NearbyStatus = NearbyStatus.IDLE,
    val items: List<NearbyItem> = emptyList(),
    val totalCafes: Int = 0,
    val totalWithCoords: Int = 0,
    val staleFix: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Owns Nearby discovery end-to-end. Scoped to the activity (created in the
 * NavHost root), so location + API work keeps running in `viewModelScope`
 * even when the user navigates to other screens, and results are preserved
 * instead of restarting on every visit.
 *
 * All heavy work is off the main thread: location and café fetching run
 * concurrently, distance computation on [Dispatchers.Default]. Duplicate
 * starts are ignored while a job is active; `force` cancels and restarts.
 * The provider/repository never throw into this scope — every failure maps
 * to a [NearbyStatus] instead of a crash.
 */
class NearbyViewModel(
    private val provider: LocationProvider,
    private val content: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(NearbyState())
    val state: StateFlow<NearbyState> = _state

    private var job: Job? = null

    fun hasPermission(): Boolean = runCatching { provider.hasPermission() }.getOrDefault(false)

    fun startDiscovery(force: Boolean = false) {
        if (job?.isActive == true && !force) return
        if (!force && _state.value.status == NearbyStatus.READY) return
        job?.cancel()
        job = viewModelScope.launch {
            if (!hasPermission()) {
                _state.value = NearbyState(status = NearbyStatus.NO_PERMISSION)
                return@launch
            }
            _state.value = _state.value.copy(status = NearbyStatus.LOADING, errorMessage = null)

            // Concurrent: live GPS fix + café API (cached in repository).
            val cafesDeferred = async { runCatching { content.cafes() } }
            val fixDeferred = async { runCatching { provider.current() }.getOrNull() }

            val cafesResult = cafesDeferred.await()
            var fix: Location? = fixDeferred.await()
            var stale = false
            if (fix == null) {
                val last = runCatching { provider.lastKnown() }.getOrNull()
                if (last != null) {
                    fix = last
                    stale = true
                }
            }

            val cafes = cafesResult.getOrNull()
            if (cafes == null) {
                _state.value = NearbyState(
                    status = NearbyStatus.ERROR,
                    errorMessage = "اتصال به سرور برقرار نشد. اینترنت را بررسی و دوباره تلاش کنید.",
                )
                return@launch
            }

            val resolvedFix = fix
            if (resolvedFix == null) {
                val gpsOn = runCatching { provider.isGpsEnabled() }.getOrDefault(false)
                _state.value = NearbyState(
                    status = if (gpsOn) NearbyStatus.NO_FIX else NearbyStatus.GPS_OFF,
                    totalCafes = cafes.size,
                )
                return@launch
            }

            val items = withContext(Dispatchers.Default) {
                cafes.filter { it.hasCoordinates }
                    .mapNotNull { v ->
                        val vLat = v.lat ?: return@mapNotNull null
                        val vLng = v.lng ?: return@mapNotNull null
                        NearbyItem(v, haversineMeters(resolvedFix.latitude, resolvedFix.longitude, vLat, vLng))
                    }
                    .sortedBy { it.distanceMeters }
            }
            _state.value = NearbyState(
                status = NearbyStatus.READY,
                items = items,
                totalCafes = cafes.size,
                totalWithCoords = items.size,
                staleFix = stale,
            )
        }
    }

    fun onPermissionDenied() {
        _state.value = NearbyState(status = NearbyStatus.NO_PERMISSION)
    }
}

@Suppress("UNCHECKED_CAST")
internal fun nearbyFactory(provider: LocationProvider, content: ContentRepository): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NearbyViewModel(provider, content) as T
    }

@Composable
fun NearbyCafesScreen(
    vm: NearbyViewModel,
    onOpenCafe: (Int) -> Unit,
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    var maxRadiusKm by remember { mutableStateOf<Double?>(null) }
    var denied by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            denied = false
            vm.startDiscovery(force = true)
        } else {
            denied = true
            vm.onPermissionDenied()
        }
    }

    fun ensureDiscovery() {
        denied = false
        if (vm.hasPermission()) {
            vm.startDiscovery(force = true)
        } else {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    // On entry: start discovery only if idle and permission already held.
    // A READY/completed discovery is preserved — no restart on revisit.
    LaunchedEffect(Unit) {
        if (vm.hasPermission() && state.status == NearbyStatus.IDLE) {
            vm.startDiscovery()
        }
    }

    Column(Modifier.fillMaxSize()) {
        NearbyHeader(
            onRelocate = { ensureDiscovery() },
            locating = state.status == NearbyStatus.LOADING,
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
            state.status == NearbyStatus.NO_PERMISSION ||
                (state.status == NearbyStatus.IDLE && !vm.hasPermission()) -> PermissionCard(
                title = "موقعیت تو، برای پیدا کردن نزدیک‌ترین کافه",
                body = "برای مرتب‌کردن کافه‌ها بر اساس فاصله، به موقعیت فعلی‌ات نیاز داریم. موقعیت فقط روی همین گوشی حساب می‌شود و هیچ‌جا ارسال نمی‌شود.",
                button = "مجوز موقعیت را بده",
                onClick = { ensureDiscovery() },
            )
            state.status == NearbyStatus.LOADING -> Column(
                Modifier.fillMaxWidth().padding(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(16.dp))
                Text("در حال پیدا کردن نزدیک‌ترین کافه‌ها…", style = MaterialTheme.typography.titleMedium)
                Text(
                    "GPS را روشن کن و کنار پنجره باش؛ معمولاً چند ثانیه طول می‌کشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
            state.status == NearbyStatus.GPS_OFF -> PermissionCard(
                title = "GPS خاموش است",
                body = "برای نمایش نزدیک‌ترین کافه‌ها، مکان‌یابی گوشی را روشن کن.",
                button = "روشن کردن مکان‌یابی",
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                },
            )
            state.status == NearbyStatus.NO_FIX -> PermissionCard(
                title = "موقعیتی دریافت نشد",
                body = "سیگنال GPS ضعیف بود یا مکان‌یابی خاموش است. دوباره تلاش کن؛ اگر نشد، مطمئن شو Location در تنظیمات روشن است.",
                button = "تلاش دوباره",
                onClick = { ensureDiscovery() },
            )
            state.status == NearbyStatus.ERROR -> ErrorState(
                state.errorMessage ?: "خطایی رخ داد. لطفاً دوباره تلاش کنید.",
            ) { vm.startDiscovery(force = true) }
            state.status == NearbyStatus.READY -> NearbyList(
                state = state,
                maxRadiusKm = maxRadiusKm,
                onRadius = { maxRadiusKm = it },
                onOpenCafe = onOpenCafe,
            )
            else -> PermissionCard(
                title = "موقعیت تو، برای پیدا کردن نزدیک‌ترین کافه",
                body = "برای مرتب‌کردن کافه‌ها بر اساس فاصله، به موقعیت فعلی‌ات نیاز داریم.",
                button = "مجوز موقعیت را بده",
                onClick = { ensureDiscovery() },
            )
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
    state: NearbyState,
    maxRadiusKm: Double?,
    onRadius: (Double?) -> Unit,
    onOpenCafe: (Int) -> Unit,
) {
    val context = LocalContext.current
    val noCoords = state.totalCafes - state.totalWithCoords
    val sorted = state.items.filter { maxRadiusKm == null || it.distanceMeters <= maxRadiusKm * 1000 }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.staleFix) {
                    Text(
                        "از آخرین موقعیت شناخته‌شده استفاده می‌کنیم.",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    "${Fa.num(state.totalWithCoords)} کافه مختصات‌دار" +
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
                    if (state.totalWithCoords == 0) "کافه‌ای با مختصات نیست" else "در این شعاع کافه‌ای نیست",
                    if (state.totalWithCoords == 0) "در حال حاضر هیچ کافه‌ای مختصات ثبت‌شده ندارد."
                    else "شعاع را بیشتر کن تا کافه‌های دورتر هم نشان داده شوند.",
                )
            }
        }
        itemsIndexed(sorted, key = { _, p -> p.venue.id }) { index, item ->
            val (venue, dist) = item
            val isNearest = index == 0 && maxRadiusKm == null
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
