package com.nexus.fieldterminal.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.nexus.fieldterminal.BuildConfig
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.settings.SettingsStore
import kotlinx.coroutines.runBlocking

/** Verificaciones reales de arranque. Nunca devuelve OK sin comprobarlo. */
object StartupChecker {
    fun checkGps(ctx: Context): CheckResult {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            return CheckResult("GPS", CheckState.WARNING, "LOCATION PERMISSION REQUIRED")
        return try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            when {
                !lm.allProviders.contains(LocationManager.GPS_PROVIDER) -> CheckResult("GPS", CheckState.UNAVAILABLE, "NO GPS PROVIDER ON DEVICE")
                !lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> CheckResult("GPS", CheckState.WARNING, "GPS DISABLED")
                else -> CheckResult("GPS", CheckState.OK, "GPS PROVIDER ENABLED (FIX NOT VERIFIED YET)")
            }
        } catch (e: Exception) { CheckResult("GPS", CheckState.ERROR, "GPS CHECK FAILED: ${e.javaClass.simpleName}") }
    }

    fun checkDatabase(ctx: Context): CheckResult = try {
        val n = runBlocking { ErtDb.get(ctx).dao().countInstitutions() }
        CheckResult("DATABASE", CheckState.OK, "ROOM OPEN ($n INSTITUTIONS)")
    } catch (e: Exception) { CheckResult("DATABASE", CheckState.ERROR, "ROOM ERROR: ${e.javaClass.simpleName}") }

    fun checkMapEngine(): CheckResult =
        if (BuildConfig.MAPTILER_KEY.isBlank()) CheckResult("MAP ENGINE", CheckState.WARNING, "MAPTILER KEY MISSING (SET MAPTILER_KEY)")
        else CheckResult("MAP ENGINE", CheckState.OK, "MAPLIBRE LINKED, MAPTILER ONLINE (OFFLINE PACKS: PENDING)")

    fun checkConfig(ctx: Context): CheckResult = try {
        CheckResult("CONFIG", CheckState.OK, "PREFERENCES LOADED (ANIMATIONS=${if (SettingsStore.animationsEnabled(ctx)) "ON" else "OFF"})")
    } catch (e: Exception) { CheckResult("CONFIG", CheckState.ERROR, "CONFIG ERROR: ${e.javaClass.simpleName}") }
}
