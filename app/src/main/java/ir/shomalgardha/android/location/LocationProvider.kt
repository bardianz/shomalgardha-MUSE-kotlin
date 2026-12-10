package ir.shomalgardha.android.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Foreground-only location. Callers must hold (fine or coarse) permission —
 * NearbyCafesScreen requests it at runtime, only when that screen is opened.
 */
class LocationProvider(context: Context) {
    private val app = context.applicationContext
    private val fused: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(app)
    private val manager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun isGpsEnabled(): Boolean = runCatching {
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    suspend fun lastKnown(): Location? = try {
        suspendCancellableCoroutine { cont ->
            fused.lastLocation.addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
    } catch (e: Exception) { null }

    @SuppressLint("MissingPermission")
    suspend fun current(timeoutMs: Long = 12_000L): Location? {
        lastKnown()?.takeIf { System.currentTimeMillis() - it.time < 5 * 60_000 }?.let { return it }
        return try {
            suspendCancellableCoroutine<Location?> { cont ->
                val handler = android.os.Handler(Looper.getMainLooper())
                val timeout = Runnable { if (cont.isActive) cont.resume(null) }
                handler.postDelayed(timeout, timeoutMs)
                val req = com.google.android.gms.location.LocationRequest.Builder(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY, 1000L
                ).setMaxUpdates(1).build()
                val cb = object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                        handler.removeCallbacks(timeout)
                        if (cont.isActive) cont.resume(result.lastLocation)
                        runCatching { fused.removeLocationUpdates(this) }
                    }
                }
                fused.requestLocationUpdates(req, cb, Looper.getMainLooper())
                    .addOnFailureListener {
                        handler.removeCallbacks(timeout)
                        if (cont.isActive) cont.resume(null)
                    }
                cont.invokeOnCancellation {
                    handler.removeCallbacks(timeout)
                    runCatching { fused.removeLocationUpdates(cb) }
                }
            }
        } catch (e: Exception) { null }
    }
}
