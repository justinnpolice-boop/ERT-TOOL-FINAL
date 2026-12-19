package com.nexus.fieldterminal.navigation

import com.nexus.fieldterminal.gps.GpsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Calcula la ruta offline desde la posición GPS actual. Devuelve null si salió bien, o el motivo del error. */
suspend fun routeTo(gps: GpsState, la: Double, lo: Double): String? {
    val gl = gps.lat; val go = gps.lon
    if (gl == null || go == null) return "Sin posición GPS: no hay origen."
    var err: String? = null
    val r = withContext(Dispatchers.Default) { OfflineRouter.route(gl, go, la, lo) { err = it } }
    return if (r != null) null else (err ?: "Sin ruta")
}
