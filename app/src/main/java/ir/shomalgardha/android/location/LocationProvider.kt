package ir.shomalgardha.android.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * Foreground-only location built purely on the framework [LocationManager]
 * (no Google Play Services dependency — works on every Android device).
 *
 * Every entry point is defensive: missing permission, disabled providers,
 * SecurityException, timeouts and cancellation all degrade to `null`
 * instead of throwing. Callers must still request permission at runtime
 * (Nearby screen does, only when that screen is opened).
 */
class LocationProvider(context: Context) {
    private val app = context.applicationContext
    private val manager: LocationManager? =
        app.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun isGpsEnabled(): Boolean = runCatching {
        val m = manager ?: return false
        m.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)

    /** Fresh-ish last known fix from any provider, or null. Never throws. */
    fun lastKnown(): Location? {
        if (!hasPermission()) return null
        val m = manager ?: return null
        return runCatching {
            val candidates = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )
            candidates.firstNotNullOfOrNull { provider ->
                runCatching { m.getLastKnownLocation(provider) }.getOrNull()
            }?.takeIf { it.isValid() }
        }.getOrNull()
    }

    /**
     * One-shot current fix with timeout. Returns a recent last-known fix
     * immediately when available; otherwise waits for the first live update.
     * Returns null on permission/provider/timeout/cancellation — never throws.
     */
    suspend fun current(timeoutMs: Long = 12_000L): Location? {
        if (!hasPermission()) return null
        val m = manager ?: return null
        lastKnown()?.takeIf { System.currentTimeMillis() - it.time < 5 * 60_000 }?.let { return it }
        if (!isGpsEnabled()) return lastKnown()
        return try {
            suspendCancellableCoroutine<Location?> { cont ->
                val timeout = Runnable {
                    if (cont.isActive) cont.resume(null)
                }
                val handler = android.os.Handler(Looper.getMainLooper())
                handler.postDelayed(timeout, timeoutMs)

                fun finish(loc: Location?) {
                    handler.removeCallbacks(timeout)
                    if (cont.isActive) cont.resume(loc?.takeIf { it.isValid() })
                }

                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = finish(location)
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }

                var requested = false
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        // API 30+: single-shot fix, framework-managed timeout/cancel.
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { runCatching { signal.cancel() } }
                        val executor = Executors.newSingleThreadExecutor()
                        val provider = bestProvider(m)
                        if (provider != null) {
                            m.getCurrentLocation(
                                provider, signal, executor,
                                java.util.function.Consumer { loc -> finish(loc) },
                            )
                            requested = true
                        }
                    }
                }
                if (!requested) {
                    // API < 30 (and fallback): one live update per enabled provider.
                    runCatching {
                        var any = false
                        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                            if (runCatching { m.isProviderEnabled(p) }.getOrDefault(false)) {
                                @Suppress("MissingPermission") // hasPermission() checked above
                                m.requestLocationUpdates(p, 0L, 0f, listener, Looper.getMainLooper())
                                any = true
                            }
                        }
                        requested = any
                    }
                    cont.invokeOnCancellation { runCatching { m.removeUpdates(listener) } }
                    if (!requested) finish(lastKnown())
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun bestProvider(m: LocationManager): String? = when {
        runCatching { m.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
            LocationManager.GPS_PROVIDER
        runCatching { m.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
            LocationManager.NETWORK_PROVIDER
        else -> null
    }

    private fun Location.isValid(): Boolean =
        latitude in -90.0..90.0 && longitude in -180.0..180.0 && !(latitude == 0.0 && longitude == 0.0)
}
