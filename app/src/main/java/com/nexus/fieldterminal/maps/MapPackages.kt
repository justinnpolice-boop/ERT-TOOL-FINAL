package com.nexus.fieldterminal.maps

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.nexus.fieldterminal.core.SystemLog
import java.io.File

data class PackInfo(val file: File, val name: String, val format: String, val minZoom: Int, val maxZoom: Int, val bounds: String)

/** Paquetes de mapa offline en formato MBTiles (raster png/jpg/webp o vector pbf con esquema OpenMapTiles). */
object MapPackages {
    fun dir(ctx: Context) = File(ctx.filesDir, "maps").apply { mkdirs() }
    fun list(ctx: Context): List<File> = dir(ctx).listFiles { f -> f.extension == "mbtiles" }?.sortedBy { it.name } ?: emptyList()

    /** Valida que sea un MBTiles real (tablas tiles y metadata). */
    fun info(f: File): PackInfo? = try {
        SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val tabs = db.rawQuery("SELECT name FROM sqlite_master WHERE type IN ('table','view')", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }
            if ("tiles" !in tabs || "metadata" !in tabs) null else {
                val m = db.rawQuery("SELECT name,value FROM metadata", null).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1) ?: "") } }
                PackInfo(f, m["name"] ?: f.nameWithoutExtension, (m["format"] ?: "").lowercase(), m["minzoom"]?.toIntOrNull() ?: 0, m["maxzoom"]?.toIntOrNull() ?: 14, m["bounds"] ?: "?")
            }
        }
    } catch (e: Exception) { SystemLog.e("MAP", "MBTILES INVALID: ${f.name} ${e.javaClass.simpleName}"); null }

    /** Copia el archivo elegido al almacenamiento de la app y lo valida; si es inválido lo borra. */
    fun import(ctx: Context, uri: Uri, name: String): PackInfo? {
        val dst = File(dir(ctx), name.replace(Regex("[^A-Za-z0-9._-]"), "_").let { if (it.endsWith(".mbtiles")) it else "$it.mbtiles" })
        ctx.contentResolver.openInputStream(uri)?.use { i -> dst.outputStream().use { o -> i.copyTo(o) } } ?: return null
        val inf = info(dst)
        if (inf == null) dst.delete() else SystemLog.i("MAP", "PACKAGE IMPORTED: ${dst.name} (${dst.length() / 1048576} MB)")
        return inf
    }

    /** Estilo MapLibre para el paquete. Vector: capas básicas sin etiquetas (no requiere fuentes offline). */
    fun style(p: PackInfo): String {
        val src = "mbtiles://${p.file.absolutePath}"
        return if (p.format == "pbf") """{"version":8,"sources":{"o":{"type":"vector","url":"$src"}},"layers":[
{"id":"bg","type":"background","paint":{"background-color":"#0a1470"}},
{"id":"wa","type":"fill","source":"o","source-layer":"water","paint":{"fill-color":"#00023f"}},
{"id":"lc","type":"fill","source":"o","source-layer":"landcover","paint":{"fill-color":"#0e2a5c"}},
{"id":"bl","type":"fill","source":"o","source-layer":"building","paint":{"fill-color":"#16318f"}},
{"id":"rd","type":"line","source":"o","source-layer":"transportation","paint":{"line-color":"#1B9AE0","line-width":["interpolate",["linear"],["zoom"],10,0.5,16,5]}}]}"""
        else """{"version":8,"sources":{"o":{"type":"raster","url":"$src","tileSize":256}},"layers":[{"id":"r","type":"raster","source":"o"}]}"""
    }
}
