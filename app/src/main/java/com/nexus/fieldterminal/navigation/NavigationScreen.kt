package com.nexus.fieldterminal.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Navegación 100% offline: grafo vial local (tools/build_graph.py) + A*. Sin internet, sin tráfico en vivo. */
@Composable
fun NavigationScreen(onShowMap: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gps by GpsTracker.state.collectAsState()
    val route by OfflineRouter.current.collectAsState()
    var dest by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    val gfile = File(ctx.filesDir, "graph.json")
    LaunchedEffect(Unit) {
        if (OfflineRouter.graph == null && gfile.exists()) withContext(Dispatchers.IO) { runCatching { OfflineRouter.load(gfile) } }
        msg = OfflineRouter.graph?.let { "Grafo cargado: ${it.nodes.size} nodos, ${it.edges.size} tramos" } ?: "Sin grafo vial. Importa uno (.json)."
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            msg = "Cargando grafo…"
            msg = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)!!.use { i -> gfile.outputStream().use { o -> i.copyTo(o) } }
                    "Grafo cargado: ${OfflineRouter.load(gfile)} tramos"
                }.getOrElse { gfile.delete(); "Grafo inválido: ${it.javaClass.simpleName}" }
            }
        }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(msg, style = ertText(16, ErtColors.Cyan))
        OutlinedTextField(dest, { dest = it }, label = { Text("Destino: lat, lon") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ErtButton("CALCULAR") {
                val m = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*[, ]\\s*(-?\\d+(?:\\.\\d+)?)\\s*$").find(dest)
                val la = gps.lat; val lo = gps.lon
                when {
                    m == null -> msg = "Formato: -33.45, -70.66"
                    la == null || lo == null -> msg = "Sin posición GPS: no hay origen."
                    else -> scope.launch {
                        var err = ""
                        val r = withContext(Dispatchers.Default) { OfflineRouter.route(la, lo, m.groupValues[1].toDouble(), m.groupValues[2].toDouble()) { err = it } }
                        msg = if (r == null) "Sin ruta: $err" else "Ruta: ${"%.1f".format(r.dist / 1000)} km · ${"%.0f".format(r.dur / 60)} min (sin tráfico)"
                    }
                }
            }
            ErtButton("VER EN MAPA") { onShowMap() }
            ErtButton("CANCELAR") { OfflineRouter.current.value = null; msg = "Ruta cancelada" }
            ErtButton("IMPORTAR GRAFO") { picker.launch(arrayOf("*/*")) }
        }
        route?.steps?.forEach { Text("• ${it.text}", style = ertText(17)) }
    }
}
