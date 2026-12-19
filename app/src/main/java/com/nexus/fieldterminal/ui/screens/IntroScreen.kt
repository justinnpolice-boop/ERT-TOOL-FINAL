package com.nexus.fieldterminal.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nexus.fieldterminal.R
import com.nexus.fieldterminal.core.*
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun IntroScreen(animationsEnabled: Boolean, onFinished: (List<CheckResult>) -> Unit) {
    val ctx = LocalContext.current
    var stage by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    val results = remember { mutableStateListOf<CheckResult>() }
    val step = if (animationsEnabled) 450L else 0L

    LaunchedEffect(Unit) {
        SystemLog.i("ERT", "SYSTEM INITIALIZING")
        delay(step); stage = 1; delay(step); stage = 2; delay(step); stage = 3
        val checks: List<() -> CheckResult> = listOf(
            { StartupChecker.checkGps(ctx) }, { StartupChecker.checkDatabase(ctx) },
            { StartupChecker.checkMapEngine() }, { StartupChecker.checkConfig(ctx) }
        )
        checks.forEachIndexed { i, check ->
            val r = withContext(Dispatchers.IO) { check() }
            results.add(r)
            when (r.state) { CheckState.OK -> SystemLog.i(r.module, r.detail); CheckState.ERROR -> SystemLog.e(r.module, r.detail); else -> SystemLog.w(r.module, r.detail) }
            progress = (i + 1) / checks.size.toFloat(); delay(step)
        }
        delay(step); onFinished(results.toList())
    }
    val a1 by animateFloatAsState(if (stage >= 1) 1f else 0f, tween(600), label = "a1")
    val a2 by animateFloatAsState(if (stage >= 2) 1f else 0f, tween(600), label = "a2")
    val a3 by animateFloatAsState(if (stage >= 3) 1f else 0f, tween(600), label = "a3")

    Column(Modifier.fillMaxSize().background(ErtColors.Navy), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Image(painterResource(R.drawable.ert_logo), null, Modifier.height(210.dp).alpha(a1))
        Text("SISTEMA DE INVESTIGACIÓN POLICIAL", Modifier.alpha(a2), style = ertText(26, bold = true))
        Text("ELECTRONIC RESEARCH TERMINAL", Modifier.alpha(a3), style = ertText(15, ErtColors.Cyan))
        Spacer(Modifier.height(10.dp))
        Column(Modifier.widthIn(max = 760.dp).heightIn(min = 100.dp)) {
            results.forEach { r ->
                val c = when (r.state) { CheckState.OK -> ErtColors.Ok; CheckState.WARNING -> ErtColors.Warning; CheckState.ERROR -> ErtColors.Error; CheckState.UNAVAILABLE -> ErtColors.Dim }
                Text("[${r.module}] ${r.detail}", style = ertText(15, c))
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.width(760.dp).height(6.dp).background(ErtColors.NavyLight)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(ErtColors.Gold))
        }
    }
}
