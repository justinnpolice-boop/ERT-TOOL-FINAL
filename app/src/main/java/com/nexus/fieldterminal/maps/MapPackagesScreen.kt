package com.nexus.fieldterminal.maps

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MapPackagesScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            msg = "Importando…"
            val name = ctx.contentResolver.query(uri, null, null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null } ?: "paquete.mbtiles"
            val inf = withContext(Dispatchers.IO) { runCatching { MapPackages.import(ctx, uri, name) }.getOrNull() }
            msg = if (inf == null) "Archivo inválido: no es un MBTiles (tablas tiles/metadata)." else "Importado: ${inf.name}"
            tick++
        }
    }
    val sel = SettingsStore.offlinePack(ctx)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ErtButton("IMPORTAR .MBTILES") { picker.launch(arrayOf("*/*")) }
        if (msg.isNotEmpty()) Text(msg, style = ertText(16, ErtColors.Gold))
        key(tick) {
            val files = MapPackages.list(ctx)
            if (files.isEmpty()) Text("Sin paquetes. Importa un MBTiles de tu región (raster o vector OpenMapTiles).", style = ertText(16, ErtColors.Dim))
            files.forEach { f ->
                val inf = MapPackages.info(f)
                Text("${if (f.name == sel) "✶ " else ""}${inf?.name ?: f.name} · ${f.length() / 1048576} MB · ${inf?.format ?: "INVÁLIDO"} · z${inf?.minZoom}-${inf?.maxZoom} · ${inf?.bounds}", style = ertText(16, if (inf == null) ErtColors.Error else ErtColors.White))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (inf != null) ErtButton("USAR") { SettingsStore.setOfflinePack(ctx, f.name); SettingsStore.setOfflineMode(ctx, true); tick++ }
                    ErtButton("BORRAR") { f.delete(); if (f.name == sel) SettingsStore.setOfflinePack(ctx, null); tick++ }
                }
            }
        }
        OfflineRegionSection()
        Text("Offline real: el mapa solo se ve donde el paquete tenga cobertura y zoom.", style = ertText(13, ErtColors.Dim))
    }
}
