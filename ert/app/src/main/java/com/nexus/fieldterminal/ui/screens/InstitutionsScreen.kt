package com.nexus.fieldterminal.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.database.Institution
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.institutions.Categories
import com.nexus.fieldterminal.maps.MapTarget
import com.nexus.fieldterminal.navigation.OfflineRouter
import com.nexus.fieldterminal.navigation.routeTo
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private suspend fun importFile(ctx: Context, uri: Uri): String {
    val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return "No se pudo leer el archivo."
    val rows = ArrayList<Institution>(); var bad = 0; val now = System.currentTimeMillis()
    fun add(n: String, c: String, a: String, la: Double?, lo: Double?, s: String) {
        if (n.isBlank() || c !in Categories.all || la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) bad++
        else rows.add(Institution(name = n.trim(), category = c, address = a, latitude = la, longitude = lo, source = s.ifBlank { "(sin fuente)" }, updatedAt = now))
    }
    try {
        if (text.trimStart().startsWith("{")) {
            val fs = JSONObject(text).getJSONArray("features")
            for (i in 0 until fs.length()) {
                val f = fs.getJSONObject(i); val p = f.optJSONObject("properties") ?: JSONObject(); val c = f.optJSONObject("geometry")?.optJSONArray("coordinates")
                add(p.optString("name"), p.optString("category"), p.optString("address"), c?.optDouble(1), c?.optDouble(0), p.optString("source"))
            }
        } else {
            val lines = text.lines().filter { it.isNotBlank() }; val h = lines.first().split(",").map { it.trim().lowercase() }
            lines.drop(1).forEach { l -> val v = l.split(","); fun g(k: String) = v.getOrNull(h.indexOf(k))?.trim() ?: ""
                add(g("name"), g("category"), g("address"), g("lat").toDoubleOrNull(), g("lon").toDoubleOrNull(), g("source")) }
        }
    } catch (e: Exception) { return "Archivo inválido: ${e.javaClass.simpleName}" }
    val dao = ErtDb.get(ctx).dao(); var ok = 0
    rows.forEach { if (dao.insertInstitution(it) > 0) ok++ }
    SystemLog.i("DATABASE", "IMPORT: $ok NEW, ${rows.size - ok} DUPLICATES, $bad INVALID")
    return "Importados $ok · duplicados ${rows.size - ok} · inválidos $bad"
}

@Composable
fun InstitutionsScreen(onShowMap: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gps by GpsTracker.state.collectAsState()
    var all by remember { mutableStateOf<List<Institution>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    val active = remember { mutableStateListOf<String>().apply { addAll(Categories.all.keys) } }
    LaunchedEffect(tick) { all = withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().allInstitutions() } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch { msg = "Importando…"; msg = withContext(Dispatchers.IO) { importFile(ctx, uri) }; tick++ }
    }
    fun dist(i: Institution): Double? { val la = gps.lat; val lo = gps.lon; return if (la == null || lo == null) null else OfflineRouter.hvm(la, lo, i.latitude, i.longitude) / 1000 }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ErtButton("IMPORTAR CSV/GEOJSON") { picker.launch(arrayOf("*/*")) }
            ErtButton("VACIAR") { scope.launch { withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().clearInstitutions() }; tick++ } }
        }
        Text("CSV: name,category,address,lat,lon,source · categorías: ${Categories.all.keys.joinToString()}", style = ertText(12, ErtColors.Dim))
        if (msg.isNotEmpty()) Text(msg, style = ertText(15, ErtColors.Gold))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Categories.all.keys.forEach { c -> ErtButton((if (c in active) "✔ " else "") + c) { if (c in active) active.remove(c) else active.add(c) } }
        }
        val shown = all.filter { it.category in active }.sortedBy { dist(it) ?: Double.MAX_VALUE }.take(60)
        if (shown.isEmpty()) Text("0 registros. No hay datos precargados: importa instituciones verificadas.", style = ertText(16, ErtColors.Dim))
        shown.forEach { i ->
            Text("${i.name}${dist(i)?.let { "  · %.1f km".format(it) } ?: ""}", style = ertText(18, Color(android.graphics.Color.parseColor(Categories.color(i.category))), true))
            Text("${i.address} · ${i.source}", style = ertText(12, ErtColors.Dim))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ErtButton("CENTRAR") { MapTarget.target.value = doubleArrayOf(i.latitude, i.longitude); onShowMap() }
                ErtButton("RUTA") { scope.launch { val e = routeTo(gps, i.latitude, i.longitude); if (e == null) onShowMap() else msg = e } }
            }
        }
    }
}
