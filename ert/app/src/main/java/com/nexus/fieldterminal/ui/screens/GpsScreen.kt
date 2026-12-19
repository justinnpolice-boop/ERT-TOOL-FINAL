package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.delay

@Composable
fun GpsScreen() {
    val ctx = LocalContext.current
    val s by GpsTracker.state.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hist by remember { mutableStateOf(SettingsStore.historyEnabled(ctx)) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val age = s.fixTime?.let { (now - it) / 1000 }

    @Composable fun row(k: String, v: String, c: Color = ErtColors.White) =
        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(k, style = ertText(20, ErtColors.Cyan), modifier = Modifier.width(220.dp)); Text(v, style = ertText(22, c, true))
        }
    row("ESTADO", s.status, if (s.status == "GPS ACTIVE") ErtColors.Ok else ErtColors.Warning)
    row("LATITUD", s.lat?.let { "%.6f".format(it) } ?: "—")
    row("LONGITUD", s.lon?.let { "%.6f".format(it) } ?: "—")
    row("ALTITUD", s.alt?.let { "%.0f m".format(it) } ?: "—")
    row("VELOCIDAD", s.speedKmh?.let { "%.0f km/h".format(it) } ?: "—")
    row("RUMBO", s.bearing?.let { "%.0f°".format(it) } ?: "—")
    row("PRECISIÓN", s.accuracy?.let { "%.0f m".format(it) } ?: "—")
    row("ÚLTIMO DATO", age?.let { if (it > 10) "hace $it s (NO ES POSICIÓN ACTUAL)" else "hace $it s" } ?: "sin datos", if ((age ?: 0) > 10) ErtColors.Warning else ErtColors.White)
    row("SATÉLITES EN USO", s.sats?.toString() ?: "N/D")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ErtButton("REINTENTAR GPS") { GpsTracker.start(ctx) }
        ErtButton("HISTORIAL: ${if (hist) "ON" else "OFF"}") { hist = !hist; SettingsStore.setHistoryEnabled(ctx, hist) }
    }
}
