package com.nexus.fieldterminal.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors

private const val PATENTE = "https://www.patentechile.com/"
private const val NRF = "https://www.nombrerutyfirma.com/"

/** Vista integrada (WebView): se usa el formulario del propio sitio. Sin puentes JS, solo HTTPS, sin extracción. */
@Composable
fun DbAccessScreen() {
    val ctx = LocalContext.current
    var wv by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ErtButton("PATENTECHILE") { wv?.loadUrl(PATENTE) }
        ErtButton("NOMBRERUTYFIRMA") { wv?.loadUrl(NRF) }
        ErtButton("ATRÁS") { if (wv?.canGoBack() == true) wv?.goBack() }
        ErtButton("NAVEGADOR") { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(wv?.url ?: PATENTE))) }
    }
    Text(if (loading) "CARGANDO…" else "Usa el formulario del sitio. ERT no consulta ni extrae datos por su cuenta.", style = ertText(13, ErtColors.Dim))
    AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
        WebView(c).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(v: WebView?, u: String?, f: Bitmap?) { loading = true; SystemLog.i("DBACCESS", "LOAD $u") }
                override fun onPageFinished(v: WebView?, u: String?) { loading = false }
                override fun onReceivedError(v: WebView?, r: WebResourceRequest?, e: WebResourceError?) {
                    if (r?.isForMainFrame == true) SystemLog.e("DBACCESS", "LOAD ERROR (¿SIN INTERNET?)")
                }
                override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?) = r?.url?.scheme != "https"
            }
            loadUrl(PATENTE); wv = this
        }
    })
}
