package com.nexus.fieldterminal.maps

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.BuildConfig
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import org.maplibre.android.offline.OfflineRegion

@Composable
fun OfflineRegionSection() {
    val ctx = LocalContext.current
    val key = BuildConfig.MAPTILER_KEY
    var regions by remember { mutableStateOf<List<OfflineRegion>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    var ack by remember { mutableStateOf(SettingsStore.str(ctx, "mt_offline_ack") == "1") }
    LaunchedEffect(tick) { OfflineRegions.list(ctx) { regions = it } }
    Text("DESCARGAR ZONA (MAPTILER)", style = ertText(18, ErtColors.Gold, true))
    Text("Guarda en este equipo los mapas del Gran Santiago (zoom 9–15) para usarlos sin internet. Los términos de MapTiler Cloud solo permiten un caché personal para un único usuario: úsalo para pruebas personales y confirma con MapTiler antes de un uso institucional o comercial.", style = ertText(13, ErtColors.Dim))
    when {
        key.isBlank() -> Text("Falta MAPTILER_KEY (secret de GitHub).", style = ertText(15, ErtColors.Warning))
        !ack -> ErtButton("ENTIENDO LOS TÉRMINOS") { SettingsStore.setStr(ctx, "mt_offline_ack", "1"); ack = true }
        else -> ErtButton("DESCARGAR GRAN SANTIAGO") {
            msg = "Iniciando descarga…"
            OfflineRegions.download(ctx, "Gran Santiago", "https://api.maptiler.com/maps/streets-v2-dark/style.json?key=$key", OfflineRegions.SANTIAGO, 9.0, 15.0,
                onStatus = { done, req, bytes, complete ->
                    msg = if (complete) "Completo: $done recursos, ${bytes / 1048576} MB. Ya funciona sin internet." else "Descargando… $done / $req (${bytes / 1048576} MB)"
                    if (complete) tick++
                },
                onErr = { msg = "Error: $it" })
        }
    }
    if (msg.isNotEmpty()) Text(msg, style = ertText(15, ErtColors.Gold))
    regions.forEach { r ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("✶ ${OfflineRegions.name(r)}", style = ertText(16, ErtColors.White))
            ErtButton("BORRAR") { OfflineRegions.delete(r) { tick++ } }
        }
    }
    Text("Con la zona descargada, el modo ONLINE del mapa usa el caché automáticamente cuando no hay internet.", style = ertText(13, ErtColors.Dim))
}
