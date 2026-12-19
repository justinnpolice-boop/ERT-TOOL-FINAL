package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.database.AuditRow
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Consulta a un servicio institucional AUTORIZADO. Sin endpoint = modo DEMO (datos ficticios). Cada consulta se audita; no se guardan los datos devueltos. */
@Composable
fun AuthScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var ep by remember { mutableStateOf(SettingsStore.str(ctx, "auth_ep")) }
    var op by remember { mutableStateOf(SettingsStore.str(ctx, "auth_op")) }
    var tok by remember { mutableStateOf("") }          // solo en memoria
    var kind by remember { mutableStateOf("patente") }
    var q by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    var res by remember { mutableStateOf("") }
    var audit by remember { mutableStateOf<List<AuditRow>>(emptyList()) }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    suspend fun reload() { audit = withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().lastAudit(8) } }
    LaunchedEffect(Unit) { reload() }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Sin endpoint HTTPS configurado funciona en modo DEMO. Motivo obligatorio; cada consulta queda en auditoría.", style = ertText(13, ErtColors.Dim))
        OutlinedTextField(ep, { ep = it }, label = { Text("Endpoint autorizado (https://…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(tok, { tok = it }, label = { Text("Token (solo esta sesión)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(op, { op = it }, label = { Text("Operador / placa de servicio") }, singleLine = true, modifier = Modifier.fillMaxWidth(), visualTransformation = VisualTransformation.None)
        ErtButton("TIPO: ${kind.uppercase()}") { kind = if (kind == "patente") "rut" else "patente" }
        OutlinedTextField(q, { q = it }, label = { Text("Término") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(why, { why = it }, label = { Text("Motivo (mín. 10 caracteres)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ErtButton("CONSULTAR") {
            if (op.isBlank() || q.isBlank() || why.trim().length < 10) { res = "Operador, término y motivo (mín. 10 caracteres) son obligatorios."; return@ErtButton }
            if (ep.isNotBlank() && !ep.startsWith("https://")) { res = "El endpoint debe ser HTTPS."; return@ErtButton }
            SettingsStore.setStr(ctx, "auth_ep", ep); SettingsStore.setStr(ctx, "auth_op", op)
            scope.launch {
                val demo = ep.isBlank()
                val (st, body, ok) = if (demo) Triple("OK", "{\"DEMO\":true,\"aviso\":\"Simulación, sin datos reales\",\"tipo\":\"$kind\",\"resultado\":\"SIN COINCIDENCIAS (DEMO)\"}", true)
                else withContext(Dispatchers.IO) {
                    try {
                        val c = (URL(ep).openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"; doOutput = true; connectTimeout = 10000; readTimeout = 15000
                            setRequestProperty("Content-Type", "application/json"); setRequestProperty("Authorization", "Bearer $tok")
                        }
                        c.outputStream.use { it.write(JSONObject().put("tipo", kind).put("termino", q).put("motivo", why).put("operador", op).toString().toByteArray()) }
                        val code = c.responseCode
                        Triple("HTTP $code", (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: "", code < 400)
                    } catch (e: Exception) { Triple("ERROR", "{\"error\":\"${e.javaClass.simpleName}\"}", false) }
                }
                res = (if (demo) "MODO DEMO — DATOS FICTICIOS\n" else "") + body
                val masked = q.take(1) + "***" + q.takeLast(1)
                withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().insertAudit(AuditRow(ts = System.currentTimeMillis(), operator = op, kind = kind, maskedTerm = masked, reason = why, mode = if (demo) "DEMO" else "REAL", status = st, ok = ok)) }
                SystemLog.i("AUTH", "${if (demo) "DEMO" else "REAL"} $kind $st")
                reload()
            }
        }
        if (res.isNotEmpty()) Text(res, style = ertText(14, ErtColors.White))
        Text("AUDITORÍA", style = ertText(16, ErtColors.Gold, true))
        audit.forEach { Text("${fmt.format(Date(it.ts))} · ${it.operator} · ${it.kind} ${it.maskedTerm} · ${it.mode} ${it.status}", style = ertText(13, if (it.ok) ErtColors.Ok else ErtColors.Error)) }
    }
}
