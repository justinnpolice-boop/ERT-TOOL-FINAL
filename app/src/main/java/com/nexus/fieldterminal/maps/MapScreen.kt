package com.nexus.fieldterminal.maps

import android.graphics.Color as AColor
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.nexus.fieldterminal.BuildConfig
import com.nexus.fieldterminal.core.SystemLog
import com.nexus.fieldterminal.gps.GpsTracker
import com.nexus.fieldterminal.navigation.OfflineRouter
import com.nexus.fieldterminal.settings.SettingsStore
import com.nexus.fieldterminal.ui.components.ErtButton
import com.nexus.fieldterminal.ui.components.ertText
import com.nexus.fieldterminal.ui.theme.ErtColors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import com.nexus.fieldterminal.database.ErtDb
import com.nexus.fieldterminal.institutions.Categories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.style.expressions.Expression
import org.maplibre.geojson.Feature
import java.io.File

/** Mapa MapLibre: ONLINE (MapTiler) u OFFLINE (paquete MBTiles). Dibuja la ruta offline y la guía básica. */
@Composable
fun MapScreen() {
    val ctx = LocalContext.current
    val key = BuildConfig.MAPTILER_KEY
    val pack = remember { SettingsStore.offlinePack(ctx)?.let { MapPackages.info(File(MapPackages.dir(ctx), it)) } }
    if (key.isBlank() && pack == null) {
        Text("Sin mapa: configura MAPTILER_KEY (online) o importa un paquete en OFFLINE MAPS.", style = ertText(20, ErtColors.Warning)); return
    }
    val gps by GpsTracker.state.collectAsState()
    val route by OfflineRouter.current.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapLibre.getInstance(ctx); MapView(ctx) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleOk by remember { mutableStateOf(false) }
    var centered by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf((SettingsStore.offlineMode(ctx) && pack != null) || key.isBlank()) }

    DisposableEffect(lifecycle) {
        mapView.onCreate(null)
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart(); Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause(); Lifecycle.Event.ON_STOP -> mapView.onStop(); else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
    }
    LaunchedEffect(Unit) {
        mapView.addOnDidFailLoadingMapListener { msg -> SystemLog.e("MAP", "LOAD FAILED: $msg") }
        mapView.getMapAsync { m -> map = m }
    }
    LaunchedEffect(map, offline) {
        val m = map ?: return@LaunchedEffect
        styleOk = false
        val loaded = Style.OnStyleLoaded { st ->
            st.addSource(GeoJsonSource("ins"))
            st.addLayer(CircleLayer("ins-l", "ins").withProperties(PropertyFactory.circleRadius(9f), PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))), PropertyFactory.circleStrokeColor(AColor.WHITE), PropertyFactory.circleStrokeWidth(1.5f)))
            st.addSource(GeoJsonSource("route"))
            st.addLayer(LineLayer("route-l", "route").withProperties(PropertyFactory.lineColor(AColor.parseColor("#A855F7")), PropertyFactory.lineWidth(7f)))
            st.addSource(GeoJsonSource("me"))
            st.addLayer(CircleLayer("me-l", "me").withProperties(PropertyFactory.circleRadius(10f), PropertyFactory.circleColor(AColor.parseColor("#F2B705")), PropertyFactory.circleStrokeColor(AColor.WHITE), PropertyFactory.circleStrokeWidth(2f)))
            styleOk = true; SystemLog.i("MAP", "STYLE LOADED (${if (offline) "OFFLINE" else "ONLINE"})")
        }
        if (offline && pack != null) m.setStyle(Style.Builder().fromJson(MapPackages.style(pack)), loaded)
        else m.setStyle("https://api.maptiler.com/maps/streets-v2-dark/style.json?key=$key", loaded)
    }
    LaunchedEffect(gps.lat, gps.lon, styleOk) {
        val la = gps.lat; val lo = gps.lon
        if (styleOk && la != null && lo != null) {
            map?.style?.getSourceAs<GeoJsonSource>("me")?.setGeoJson(Point.fromLngLat(lo, la))
            if (!centered) { map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(la, lo), 15.0)); centered = true }
        }
    }
    LaunchedEffect(route, styleOk) {
        if (!styleOk) return@LaunchedEffect
        val src = map?.style?.getSourceAs<GeoJsonSource>("route"); val r = route
        if (r != null) src?.setGeoJson(LineString.fromLngLats(r.pts.map { Point.fromLngLat(it[1], it[0]) }))
        else src?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
    }
    val tgt by MapTarget.target.collectAsState()
    LaunchedEffect(tgt, styleOk) {
        val t = tgt
        if (styleOk && t != null) { map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(t[0], t[1]), 17.0)); MapTarget.target.value = null }
    }
    LaunchedEffect(styleOk) {
        if (styleOk) {
            val list = withContext(Dispatchers.IO) { ErtDb.get(ctx).dao().allInstitutions() }
            val fc = FeatureCollection.fromFeatures(list.map { i -> Feature.fromGeometry(Point.fromLngLat(i.longitude, i.latitude)).also { f -> f.addStringProperty("color", Categories.color(i.category)) } })
            map?.style?.getSourceAs<GeoJsonSource>("ins")?.setGeoJson(fc)
        }
    }
    val tts = remember { var t: TextToSpeech? = null; t = TextToSpeech(ctx) { if (it == TextToSpeech.SUCCESS) t?.language = Locale("es", "CL") }; t }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }
    val r = route
    val speakKey = run {
        val la = gps.lat; val lo = gps.lon
        if (r == null || la == null || lo == null) "" else {
            val i = r.pts.indices.minByOrNull { (r.pts[it][0] - la).let { d -> d * d } + (r.pts[it][1] - lo).let { d -> d * d } } ?: 0
            val st = r.steps.firstOrNull { it.idx > i } ?: r.steps.last()
            if (r.cum[st.idx] - r.cum[i] < 600) st.text else ""
        }
    }
    LaunchedEffect(speakKey) { if (speakKey.isNotEmpty() && SettingsStore.voice(ctx)) tts.speak(speakKey, TextToSpeech.QUEUE_FLUSH, null, "nav") }
    if (r != null && gps.lat != null && gps.lon != null) {
        val i = r.pts.indices.minByOrNull { (r.pts[it][0] - gps.lat!!).let { d -> d * d } + (r.pts[it][1] - gps.lon!!).let { d -> d * d } } ?: 0
        val st = r.steps.firstOrNull { it.idx > i } ?: r.steps.last()
        val rem = r.cum.last() - r.cum[i]
        Text("▶ ${st.text} · ${"%.0f".format(maxOf(0.0, r.cum[st.idx] - r.cum[i]))} m   |   Restan ${"%.1f".format(rem / 1000)} km · ETA sin tráfico ${"%.0f".format(r.dur * rem / r.cum.last().coerceAtLeast(1.0) / 60)} min", style = ertText(18, ErtColors.Gold, true))
    }
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ErtButton("CENTRAR") { val la = gps.lat; val lo = gps.lon; if (la != null && lo != null) map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(la, lo), 16.0)) }
        ErtButton(if (offline) "MODO: OFFLINE" else "MODO: ONLINE") {
            if (offline && key.isNotBlank()) offline = false else if (!offline && pack != null) offline = true
            SettingsStore.setOfflineMode(ctx, offline)
        }
        Text(if (offline) "Paquete: ${pack?.name}" else "© MapTiler © OpenStreetMap contributors", style = ertText(13, ErtColors.Dim), modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
    }
    AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
}
