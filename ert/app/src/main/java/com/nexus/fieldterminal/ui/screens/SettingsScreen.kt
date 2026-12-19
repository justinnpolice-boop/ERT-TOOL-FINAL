package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.BuildConfig
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var anim by remember { mutableStateOf(SettingsStore.animationsEnabled(ctx)) }
    var hist by remember { mutableStateOf(SettingsStore.historyEnabled(ctx)) }
    var msg by remember { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ErtButton("ANIMACIONES DE INICIO: ${if (anim) "ON" else "OFF"}") { anim = !anim; SettingsStore.setAnimationsEnabled(ctx, anim) }
        ErtButton("HISTORIAL GPS: ${if (hist) "ON" else "OFF"}") { hist = !hist; SettingsStore.setHistoryEnabled(ctx, hist) }
        var voice by remember { mutableStateOf(SettingsStore.voice(ctx)) }
        ErtButton("VOZ DE NAVEGACIÓN: ${if (voice) "ON" else "OFF"}") { voice = !voice; SettingsStore.setVoice(ctx, voice) }
        ErtButton("BORRAR HISTORIAL GPS") {
            scope.launch(Dispatchers.IO) { ErtDb.get(ctx).dao().clearGps() }
            msg = "Historial GPS borrado"
        }
        if (msg.isNotEmpty()) Text(msg, style = ertText(16, ErtColors.Ok))
        Text("ERT v${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · ${android.os.Build.MODEL}", style = ertText(15, ErtColors.Dim))
    }
}
