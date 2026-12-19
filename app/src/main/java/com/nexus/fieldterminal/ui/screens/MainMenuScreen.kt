package com.nexus.fieldterminal.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors

private val items = listOf(
    "NEXUS NAVIGATION" to "nav", "TACTICAL MAP" to "map", "OFFLINE MAPS" to "maps", "GPS TRACKING" to "gps", "BÚSQUEDA" to "find",
    "INSTITUTIONS" to "inst", "RADAR" to "radar", "DATABASE ACCESS" to "db", "SYSTEM TERMINAL" to "term", "CONSULTA AUTORIZADA" to "auth", "SETTINGS" to "set"
)

/** 2 columnas en radio/tablet, 1 columna con scroll en celular. */
@Composable
fun MainMenuScreen(onOpen: (String) -> Unit) {
    var sel by remember { mutableIntStateOf(1) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = if (maxWidth < 700.dp) 1 else 2
        val rowH = if (cols == 1) 58.dp else 66.dp
        Column(Modifier.verticalScroll(rememberScrollState())) {
            items.withIndex().chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth().height(rowH)) {
                    row.forEach { (i, it) ->
                        val (name, target) = it
                        val color = when { i == sel -> ErtColors.White; target == null -> ErtColors.Dim; else -> ErtColors.Cyan }
                        Row(Modifier.weight(1f).fillMaxHeight().clickable { sel = i; if (target != null) onOpen(target) }, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (i == sel) "✶" else "", style = ertText(24, ErtColors.White), modifier = Modifier.width(34.dp))
                            Text(name + if (target == null) " · PRÓXIMAMENTE" else "", style = ertText(if (target == null) 19 else 24, color, true))
                        }
                    }
                }
            }
        }
    }
}
