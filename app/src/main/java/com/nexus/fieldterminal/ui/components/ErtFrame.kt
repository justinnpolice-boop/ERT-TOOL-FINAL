package com.nexus.fieldterminal.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.fieldterminal.R
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.ui.theme.ErtColors

fun ertText(size: Int, color: Color = ErtColors.White, bold: Boolean = false) =
    TextStyle(fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun ErtButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 56.dp).border(2.dp, ErtColors.Cyan).clickable(onClick = onClick).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, style = ertText(18, ErtColors.Cyan, true)) }
}

/** Marco común: cabecera con insignia, barras doradas y estado GPS al pie. Controles grandes para auto. */
@Composable
fun ErtFrame(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    val gps by GpsTracker.state.collectAsState()
    val compact = LocalConfiguration.current.screenWidthDp < 700
    Column(Modifier.fillMaxSize().background(ErtColors.Navy)) {
        Row(Modifier.fillMaxWidth().height(if (compact) 56.dp else 84.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ert_logo), null, Modifier.height(if (compact) 44.dp else 72.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("SISTEMA DE INVESTIGACIÓN POLICIAL", style = ertText(if (compact) 13 else 24, bold = true))
                if (!compact) Text("ELECTRONIC RESEARCH TERMINAL", style = ertText(13, ErtColors.Cyan))
            }
        }
        Box(Modifier.fillMaxWidth().height(5.dp).background(ErtColors.Gold))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), style = ertText(if (compact) 22 else 34, ErtColors.Gold, true))
            Spacer(Modifier.weight(1f))
            if (onBack != null) ErtButton("← VOLVER", onBack)
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), content = content)
        Box(Modifier.fillMaxWidth().height(5.dp).background(ErtColors.Gold))
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            val c = if (gps.status == "GPS ACTIVE") ErtColors.Ok else ErtColors.Warning
            Text(gps.status + (gps.speedKmh?.let { " · %.0f km/h".format(it) } ?: ""), style = ertText(16, c))
        }
    }
}
