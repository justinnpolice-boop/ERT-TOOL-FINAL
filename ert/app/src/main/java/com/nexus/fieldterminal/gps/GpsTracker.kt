package com.nexus.fieldterminal.gps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.GnssStatus
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.nexus.fieldterminal.core.SystemLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class GpsState(
    val status: String = "GPS SEARCHING",
    val lat: Double? = null, val lon: Double? = null, val alt: Double? = null,
    val speedKmh: Float? = null, val bearing: Float? = null, val accuracy: Float? = null,
    val fixTime: Long? = null,
    val sats: Int? = null
)

/** GPS real vía LocationManager.GPS_PROVIDER. Nunca inventa coordenadas. */
object GpsTracker : LocationListener {
    private val _state = MutableStateFlow(GpsState())
    val state: StateFlow<GpsState> = _state
    var onFix: ((GpsState) -> Unit)? = null
    private var lm: LocationManager? = null
    private var gnss: Any? = null

    @SuppressLint("MissingPermission")
    fun start(ctx: Context) {
        stop()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            _state.value = GpsState("LOCATION PERMISSION REQUIRED"); return
        }
        val m = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        when {
            !m.allProviders.contains(LocationManager.GPS_PROVIDER) -> { _state.value = GpsState("NO GPS PROVIDER"); return }
            !m.isProviderEnabled(LocationManager.GPS_PROVIDER) -> { _state.value = GpsState("GPS DISABLED"); SystemLog.w("GPS", "PROVIDER DISABLED") }
            else -> { _state.value = _state.value.copy(status = "GPS SEARCHING") }
        }
        lm = m
        m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
        if (Build.VERSION.SDK_INT >= 24) {
            val cb = object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    var used = 0
                    for (i in 0 until status.satelliteCount) if (status.usedInFix(i)) used++
                    _state.value = _state.value.copy(sats = used)
                }
            }
            runCatching { m.registerGnssStatusCallback(cb, Handler(Looper.getMainLooper())); gnss = cb }
        }
        SystemLog.i("GPS", "UPDATES REQUESTED (1 s)")
    }

    fun stop() {
        if (Build.VERSION.SDK_INT >= 24) (gnss as? GnssStatus.Callback)?.let { runCatching { lm?.unregisterGnssStatusCallback(it) } }
        gnss = null
        lm?.removeUpdates(this); lm = null
    }

    override fun onLocationChanged(l: Location) {
        val s = GpsState(
            "GPS ACTIVE", l.latitude, l.longitude,
            if (l.hasAltitude()) l.altitude else null,
            if (l.hasSpeed()) l.speed * 3.6f else null,
            if (l.hasBearing()) l.bearing else null,
            if (l.hasAccuracy()) l.accuracy else null, l.time, _state.value.sats
        )
        _state.value = s
        onFix?.invoke(s)
    }

    override fun onProviderDisabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) { _state.value = _state.value.copy(status = "GPS DISABLED"); SystemLog.w("GPS", "PROVIDER DISABLED") }
    }
    override fun onProviderEnabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) { _state.value = _state.value.copy(status = "GPS SEARCHING"); SystemLog.i("GPS", "PROVIDER ENABLED") }
    }
    @Deprecated("Requerido en APIs antiguas")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
}
