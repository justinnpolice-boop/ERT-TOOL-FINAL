package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.core.LogLevel
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerminalScreen() {
    val logs by SystemLog.entries.collectAsState()
    var f by remember { mutableStateOf<LogLevel?>(null) }
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ErtButton("TODOS") { f = null }
        LogLevel.values().forEach { l -> ErtButton(l.name) { f = l } }
        ErtButton("LIMPIAR") { SystemLog.clear() }
    }
    LazyColumn(Modifier.fillMaxSize().background(Color(0xFF000530)).padding(8.dp)) {
        items(logs.filter { f == null || it.level == f }.asReversed()) { e ->
            val c = when (e.level) { LogLevel.ERROR -> ErtColors.Error; LogLevel.WARNING -> ErtColors.Warning; LogLevel.DEBUG -> ErtColors.Dim; else -> ErtColors.Ok }
            Text("${fmt.format(Date(e.timestamp))} [${e.module}] ${e.message}", style = ertText(14, c))
        }
    }
}
