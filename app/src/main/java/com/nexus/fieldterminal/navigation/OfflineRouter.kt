package com.nexus.fieldterminal.navigation

import com.nexus.fieldterminal.core.SystemLog
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.io.File
import java.util.PriorityQueue
import kotlin.math.*

class GEdge(val a: Int, val b: Int, val len: Double, val spd: Double, val ow: Int, val name: Int, val geom: List<DoubleArray>)
class OfflineGraph(val nodes: List<DoubleArray>, val edges: List<GEdge>, val names: List<String>) {
    val adj: Array<MutableList<IntArray>> = Array(nodes.size) { mutableListOf() }   // [edge, dir, to]
    val firstEdge: Map<Int, GEdge> by lazy { HashMap<Int, GEdge>().also { m -> for (e in edges) m.putIfAbsent(e.name, e) } }
    init { edges.forEachIndexed { i, e -> if (e.ow >= 0) adj[e.a].add(intArrayOf(i, 1, e.b)); if (e.ow <= 0) adj[e.b].add(intArrayOf(i, -1, e.a)) } }
}
class RStep(val text: String, val idx: Int)
class OfflineRoute(val pts: List<DoubleArray>, val cum: DoubleArray, val steps: List<RStep>, val dist: Double, val dur: Double)

/** Port Kotlin del router A* probado en JS (index.html). Mismo formato de grafo (tools/build_graph.py). */
object OfflineRouter {
    var graph: OfflineGraph? = null
    val current = MutableStateFlow<OfflineRoute?>(null)
    @Volatile var dest: DoubleArray? = null
    private var off = 0
    private var lastCalc = 0L
    @Volatile private var busy = false

    /** Recalcula si te alejas >60 m de la ruta en 3 lecturas seguidas (evita falsos positivos por ruido GPS). */
    fun checkDeviation(la: Double, lo: Double) {
        val r = current.value ?: return; val d = dest ?: return
        val dm = r.pts.minOf { hvm(it[0], it[1], la, lo) }
        if (dm <= 60) { off = 0; return }
        if (++off >= 3 && !busy && System.currentTimeMillis() - lastCalc > 15000) {
            busy = true; lastCalc = System.currentTimeMillis()
            SystemLog.w("NAV", "DEVIATION ${dm.roundToInt()} m: RECALCULATING")
            try { route(la, lo, d[0], d[1]) } finally { busy = false }
        }
    }

    fun hvm(a: Double, b: Double, c: Double, d: Double): Double {
        val r = PI / 180; val x = sin((c - a) * r / 2).pow(2) + cos(a * r) * cos(c * r) * sin((d - b) * r / 2).pow(2)
        return 12742000 * asin(sqrt(x))
    }
    private fun brg(p: DoubleArray, q: DoubleArray): Double {
        val r = PI / 180; val y = sin((q[1] - p[1]) * r) * cos(q[0] * r)
        val x = cos(p[0] * r) * sin(q[0] * r) - sin(p[0] * r) * cos(q[0] * r) * cos((q[1] - p[1]) * r)
        return (atan2(y, x) / r + 360) % 360
    }

    fun load(f: File): Int {
        val j = JSONObject(f.readText())
        val n = j.getJSONArray("n"); val e = j.getJSONArray("e"); val nm = j.getJSONArray("names")
        val nodes = List(n.length()) { n.getJSONArray(it).let { p -> doubleArrayOf(p.getDouble(0), p.getDouble(1)) } }
        val edges = List(e.length()) {
            val x = e.getJSONArray(it); val g = x.getJSONArray(6)
            GEdge(x.getInt(0), x.getInt(1), x.getDouble(2), x.getDouble(3), x.getInt(4), x.getInt(5),
                List(g.length()) { k -> g.getJSONArray(k).let { p -> doubleArrayOf(p.getDouble(0), p.getDouble(1)) } })
        }
        graph = OfflineGraph(nodes, edges, List(nm.length()) { nm.getString(it) })
        SystemLog.i("NAV", "GRAPH LOADED: ${nodes.size} NODES, ${edges.size} EDGES")
        return edges.size
    }

    fun norm(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

    /** Búsqueda offline de calles por nombre en el grafo cargado (sin números domiciliarios). */
    fun findStreets(q: String, max: Int): List<Triple<String, Double, Double>> {
        val g = graph ?: return emptyList(); val n = norm(q); val seen = HashSet<Int>(); val out = ArrayList<Triple<String, Double, Double>>()
        for (e in g.edges) if (e.name > 0 && seen.add(e.name)) {
            val nm = g.names[e.name]
            if (norm(nm).contains(n)) { val m = e.geom[e.geom.size / 2]; out.add(Triple(nm, m[0], m[1])); if (out.size >= max) break }
        }
        return out
    }

    private fun snap(g: OfflineGraph, la: Double, lo: Double): Int {
        var b = -1; var d = Double.MAX_VALUE; val k = cos(la * PI / 180)
        g.nodes.forEachIndexed { i, p -> if (g.adj[i].isNotEmpty()) { val x = (p[0] - la).pow(2) + ((p[1] - lo) * k).pow(2); if (x < d) { d = x; b = i } } }
        return b
    }
    private fun turn(a: Double, nm: String): String {
        val n = if (nm.isEmpty()) "" else " por $nm"; val m = abs(a); val s = if (a > 0) "derecha" else "izquierda"
        return when { m > 150 -> "Haz un giro en U$n"; m <= 30 -> "Continúa$n"; m < 45 -> "Gira ligeramente a la $s$n"; m > 120 -> "Gira cerrado a la $s$n"; else -> "Gira a la $s$n" }
    }

    /** Devuelve la ruta o null; [error] explica el motivo. */
    fun route(la: Double, lo: Double, la2: Double, lo2: Double, error: (String) -> Unit = {}): OfflineRoute? {
        val g = graph ?: run { error("NO HAY GRAFO CARGADO"); return null }
        val s = snap(g, la, lo); val t = snap(g, la2, lo2)
        if (s < 0 || t < 0 || hvm(g.nodes[s][0], g.nodes[s][1], la, lo) > 500 || hvm(g.nodes[t][0], g.nodes[t][1], la2, lo2) > 500) { error("ORIGEN O DESTINO FUERA DEL GRAFO"); return null }
        val n = g.nodes.size; val D = DoubleArray(n) { Double.MAX_VALUE }; val pe = IntArray(n) { -1 }; val pd = IntArray(n); val pn = IntArray(n) { -1 }; val done = BooleanArray(n)
        val q = PriorityQueue<DoubleArray>(compareBy<DoubleArray> { it[0] }); D[s] = 0.0; q.add(doubleArrayOf(0.0, s.toDouble()))
        fun hf(i: Int) = hvm(g.nodes[i][0], g.nodes[i][1], g.nodes[t][0], g.nodes[t][1]) / (120 / 3.6)
        while (q.isNotEmpty()) {
            val u = q.poll()[1].toInt(); if (done[u]) continue; done[u] = true; if (u == t) break
            for (a in g.adj[u]) { val e = g.edges[a[0]]; val c = D[u] + e.len / (e.spd / 3.6)
                if (c < D[a[2]]) { D[a[2]] = c; pe[a[2]] = a[0]; pd[a[2]] = a[1]; pn[a[2]] = u; q.add(doubleArrayOf(c + hf(a[2]), a[2].toDouble())) } }
        }
        if (D[t] == Double.MAX_VALUE) { error("SIN RUTA EN EL GRAFO"); return null }
        val seq = ArrayList<IntArray>(); var v = t; while (v != s) { seq.add(0, intArrayOf(pe[v], pd[v])); v = pn[v] }
        val pts = ArrayList<DoubleArray>(); val steps = ArrayList<RStep>(); var pb = 0.0; var pnm = ""; var dist = 0.0; var dur = 0.0
        seq.forEachIndexed { k, (ei, dir) ->
            val e = g.edges[ei]; val gm = if (dir == 1) e.geom else e.geom.reversed(); val nm = g.names.getOrElse(e.name) { "" }
            dist += e.len; dur += e.len / (e.spd / 3.6); val b0 = brg(gm[0], gm[1])
            if (k == 0) steps.add(RStep("Inicia" + if (nm.isEmpty()) "" else " por $nm", 0))
            else { val a = ((b0 - pb + 540) % 360) - 180; if (nm != pnm || abs(a) > 30) steps.add(RStep(turn(a, nm), pts.size - 1)) }
            gm.forEachIndexed { j, p -> if (!(pts.isNotEmpty() && j == 0)) pts.add(p) }
            pb = brg(gm[gm.size - 2], gm[gm.size - 1]); pnm = nm
        }
        steps.add(RStep("Llegaste a tu destino", pts.size - 1))
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + hvm(pts[i - 1][0], pts[i - 1][1], pts[i][0], pts[i][1])
        return OfflineRoute(pts, cum, steps, dist, dur).also { current.value = it; dest = doubleArrayOf(la2, lo2); off = 0; lastCalc = System.currentTimeMillis(); SystemLog.i("NAV", "OFFLINE ROUTE ${dist.roundToInt()} m") }
    }
}
