package com.nexus.fieldterminal.maps

import android.content.Context
import com.nexus.fieldterminal.core.SystemLog
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

/** Descarga de zonas del estilo MapTiler al caché offline de MapLibre. Luego el mapa funciona solo sin internet (mismo estilo/URL). */
object OfflineRegions {
    // Gran Santiago: minlon, minlat, maxlon, maxlat
    val SANTIAGO = doubleArrayOf(-70.85, -33.65, -70.45, -33.30)

    fun name(r: OfflineRegion): String = runCatching { JSONObject(String(r.metadata)).optString("name", "región") }.getOrDefault("región")

    fun list(ctx: Context, cb: (List<OfflineRegion>) -> Unit) {
        MapLibre.getInstance(ctx)
        OfflineManager.getInstance(ctx).listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(offlineRegions: Array<OfflineRegion>?) { cb(offlineRegions?.toList() ?: emptyList()) }
            override fun onError(error: String) { SystemLog.e("MAP", "LIST REGIONS: $error"); cb(emptyList()) }
        })
    }

    /** onStatus(tilesListos, tilesRequeridos, bytes, completo) */
    fun download(ctx: Context, name: String, styleUrl: String, b: DoubleArray, minZ: Double, maxZ: Double,
                 onStatus: (Long, Long, Long, Boolean) -> Unit, onErr: (String) -> Unit) {
        MapLibre.getInstance(ctx)
        val def = OfflineTilePyramidRegionDefinition(styleUrl, LatLngBounds.from(b[3], b[2], b[1], b[0]), minZ, maxZ, ctx.resources.displayMetrics.density)
        val meta = JSONObject().put("name", name).toString().toByteArray()
        OfflineManager.getInstance(ctx).createOfflineRegion(def, meta, object : OfflineManager.CreateOfflineRegionCallback {
            override fun onCreate(offlineRegion: OfflineRegion) {
                offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                    override fun onStatusChanged(status: OfflineRegionStatus) {
                        onStatus(status.completedResourceCount, status.requiredResourceCount, status.completedResourceSize, status.isComplete)
                        if (status.isComplete) SystemLog.i("MAP", "OFFLINE REGION COMPLETE: $name (${status.completedResourceSize / 1048576} MB)")
                    }
                    override fun onError(error: OfflineRegionError) { SystemLog.e("MAP", "OFFLINE ERROR: ${error.reason} ${error.message}"); onErr("${error.reason}: ${error.message}") }
                    override fun mapboxTileCountLimitExceeded(limit: Long) { onErr("Límite de tiles excedido ($limit)") }
                })
                offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                SystemLog.i("MAP", "OFFLINE REGION DOWNLOAD STARTED: $name")
            }
            override fun onError(error: String) { SystemLog.e("MAP", "CREATE REGION: $error"); onErr(error) }
        })
    }

    fun delete(r: OfflineRegion, done: () -> Unit) {
        r.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
            override fun onDelete() { done() }
            override fun onError(error: String) { SystemLog.e("MAP", "DELETE REGION: $error"); done() }
        })
    }
}
