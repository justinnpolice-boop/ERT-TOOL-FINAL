package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.database.Institution
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.maps.MapTarget
import com.nexus.fieldterminal.navigation.OfflineRouter
import com.nexus.fieldterminal.navigation.routeTo
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer

private fun norm(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/** Búsqueda 100% local: coordenadas, instituciones guardadas y nombres de calles del grafo offline. */
@Composable
fun SearchScreen(onShowMap: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gps by GpsTracker.state.collectAsState()
    var q by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var ins by remember { mutableStateOf<List<Institution>>(emptyList()) }
    LaunchedEffect(Unit) { ins = withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().allInstitutions() } }
    val n = norm(q.trim())
    val coord = Regex("^(-?\\d+(?:\\.\\d+)?)\\s*[, ]\\s*(-?\\d+(?:\\.\\d+)?)$").find(q.trim())?.let { m -> doubleArrayOf(m.groupValues[1].toDouble(), m.groupValues[2].toDouble()) }?.takeIf { it[0] in -90.0..90.0 && it[1] in -180.0..180.0 }
    val hits = remember(n, ins) { if (n.length < 2) emptyList() else ins.filter { norm(it.name + " " + it.address).contains(n) }.take(15) }
    val streets = remember(n) {
        val g = OfflineRouter.graph
        if (g == null || n.length < 3) emptyList() else g.names.withIndex().filter { it.index > 0 && norm(it.value).contains(n) }.take(15)
            .mapNotNull { (i, name) -> g.firstEdge[i]?.let { e -> Triple(name, e.geom[e.geom.size / 2][0], e.geom[e.geom.size / 2][1]) } }
    }
    @Composable fun result(label: String, la: Double, lo: Double) {
        Text(label, style = ertText(18, bold = true))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ErtButton("CENTRAR") { MapTarget.target.value = doubleArrayOf(la, lo); onShowMap() }
            ErtButton("RUTA") { scope.launch { val e = routeTo(gps, la, lo); if (e == null) onShowMap() else msg = e } }
        }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(q, { q = it }, label = { Text("Institución, calle o coordenadas (-33.45, -70.66)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (msg.isNotEmpty()) Text(msg, style = ertText(15, ErtColors.Warning))
        coord?.let { result("Coordenadas ${it[0]}, ${it[1]}", it[0], it[1]) }
        hits.forEach { result("${it.name} · ${it.address}", it.latitude, it.longitude) }
        streets.forEach { (name, la, lo) -> result("Calle: $name", la, lo) }
        if (n.length >= 2 && coord == null && hits.isEmpty() && streets.isEmpty())
            Text("Sin resultados. Calles: ${if (OfflineRouter.graph == null) "carga un grafo en NEXUS NAVIGATION" else "no coinciden"}. Instituciones: ${ins.size} guardadas. (Sin números de casa.)", style = ertText(14, ErtColors.Dim))
    }
}
