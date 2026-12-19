package com.nexus.fieldterminal.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.nexus.fieldterminal.core.CheckResult
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.database.GpsPoint
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.navigation.OfflineRouter
import com.nexus.fieldterminal.maps.MapScreen
import com.nexus.fieldterminal.maps.MapPackagesScreen
import com.nexus.fieldterminal.navigation.NavigationScreen
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtFrame
import com.nexus.fieldterminal.ui.screens.*
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private var lastSave = 0L

@Composable
fun ErtRoot() {
    val ctx = LocalContext.current
    var permissionResolved by remember { mutableStateOf(false) }
    var startup by remember { mutableStateOf<List<CheckResult>?>(null) }
    var screen by remember { mutableStateOf("menu") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissionResolved = true }
    LaunchedEffect(Unit) {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (ok) permissionResolved = true
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(permissionResolved) {
        if (permissionResolved) {
            GpsTracker.onFix = { s ->
                val t = System.currentTimeMillis()
                if (s.lat != null && s.lon != null) CoroutineScope(Dispatchers.Default).launch { OfflineRouter.checkDeviation(s.lat, s.lon) }
                if (SettingsStore.historyEnabled(ctx) && t - lastSave > 5000 && s.lat != null && s.lon != null) {
                    lastSave = t
                    CoroutineScope(Dispatchers.IO).launch {
                        ErtDb.get(ctx).dao().insertGps(GpsPoint(latitude = s.lat, longitude = s.lon, speed = s.speedKmh, altitude = s.alt, accuracy = s.accuracy, timestamp = s.fixTime ?: t))
                    }
                }
            }
            GpsTracker.start(ctx)
        }
    }
    Box(Modifier.fillMaxSize().background(ErtColors.Navy)) {
        when {
            !permissionResolved -> Unit
            startup == null -> IntroScreen(SettingsStore.animationsEnabled(ctx)) { startup = it }
            else -> {
                BackHandler(screen != "menu") { screen = "menu" }
                when (screen) {
                    "gps" -> ErtFrame("GPS Tracking", { screen = "menu" }) { GpsScreen() }
                    "term" -> ErtFrame("System Terminal", { screen = "menu" }) { TerminalScreen() }
                    "set" -> ErtFrame("Settings", { screen = "menu" }) { SettingsScreen() }
                    "db" -> ErtFrame("Database Access", { screen = "menu" }) { DbAccessScreen() }
                    "nav" -> ErtFrame("Nexus Navigation", { screen = "menu" }) { NavigationScreen { screen = "map" } }
                    "maps" -> ErtFrame("Offline Maps", { screen = "menu" }) { MapPackagesScreen() }
                    "inst" -> ErtFrame("Institutions", { screen = "menu" }) { InstitutionsScreen { screen = "map" } }
                    "find" -> ErtFrame("Búsqueda", { screen = "menu" }) { SearchScreen { screen = "map" } }
                    "auth" -> ErtFrame("Consulta autorizada", { screen = "menu" }) { AuthScreen() }
                    "radar" -> ErtFrame("Radar", { screen = "menu" }) { RadarScreen() }
                    "map" -> ErtFrame("Tactical Map", { screen = "menu" }) { MapScreen() }
                    else -> ErtFrame("Main Menu", null) { MainMenuScreen { screen = it } }
                }
            }
        }
    }
}
