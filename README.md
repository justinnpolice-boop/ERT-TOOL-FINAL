# ERT — Sistema de Investigación Policial (NEXUS FIELD TERMINAL)

App Android nativa (Kotlin + Jetpack Compose) para radio multimedia 1280x720 horizontal.
ERT es la identidad de este software; no es software oficial de ninguna institución.

## Compilar con GitHub
1. Crear un repositorio y subir el contenido de esta carpeta.
2. Pestaña **Actions** → workflow **Build ERT APK** (corre solo con cada push, o "Run workflow").
3. Al terminar, descargar el artefacto **ERT-debug-apk** (contiene app-debug.apk).
4. Si falla, copiar el log del paso "Build debug APK" para corregirlo.

No hay Gradle wrapper en el repo: el workflow instala Gradle 8.9 y JDK 17.

## Mapa (MapTiler)
La key NO va en el repo. En GitHub: Settings → Secrets and variables → Actions → New repository secret → nombre `MAPTILER_KEY`.
En MapTiler restringe la key por dominio/uso.

## Probar en el PC
`docs/index.html` es la versión web. Desde esa carpeta: `python -m http.server 8000` y abrir http://localhost:8000 (el GPS del navegador necesita localhost o HTTPS). También sirve con GitHub Pages (Settings → Pages → carpeta /docs).

## Estado por fases (SIN COMPILAR: se corrige con los logs de Actions)
| Fase | Estado |
|---|---|
| 1–3 Entorno, arquitectura, intro | Hechas (intro con insignia y estilo policial) |
| 4 Menú principal | Hecho (estilo terminal, controles grandes); módulos sin hacer figuran "PRÓXIMAMENTE" |
| 5 GPS | Implementado (LocationManager). Satélites: N/D |
| 6 Mapa | Implementado con MapLibre + MapTiler ONLINE |
| 7 Mapas offline | Pendiente |
| 8 Room | Tablas institutions, gps_history, system_logs; historial GPS opcional. Faltan MapPackages y UserSettings |
| 9–16 | Pendientes (instituciones, DB access WebView, radar, navegación, terminal, ajustes, auditoría de consultas) |

## v0.3
Menú adaptable (radio/tablet 2 columnas, celular 1 columna), pantallas Terminal, Settings y Database Access (WebView). `docs/index.html` además trae navegación online (OSRM), consulta autorizada con auditoría y modo DEMO. Sin compilar.

## v0.4 — offline
- `tools/build_graph.py`: convierte un `.osm.pbf` de tu región en el grafo JSON del router (`pip install osmium`). `tools/grafo_prueba.json` es un grafo mínimo de prueba (9 nodos).
- Router A* probado en JS con un mapa sintético; el port Kotlin (`OfflineRouter.kt`) NO está compilado.
- Mapas offline: importa un `.mbtiles` en OFFLINE MAPS (raster png/jpg/webp o vector OpenMapTiles).
- Pendiente: la guía no recalcula sola al desviarte en Android; snap a nodos (no a tramos); búsqueda de calles.

## v0.5
Android: Instituciones (Room, import CSV/GeoJSON, filtros, distancia, centrar y ruta), Búsqueda local (coordenadas, instituciones y calles del grafo), Radar (sensor o rumbo GPS), puntos de instituciones en el mapa y recálculo automático al desviarse (>60 m, 3 lecturas, máx. 1 vez/15 s). Sin compilar.
Pendiente: consulta autorizada en Android, snap a tramos (hoy a nodos), recorte por tramo parcial.

## v0.5
Android: Instituciones (import CSV/GeoJSON, filtros, marcadores), Búsqueda local (coordenadas, instituciones, calles del grafo), Radar, recálculo automático de ruta, voz en español (opcional en Settings), Consulta autorizada (modo DEMO + auditoría en Room). Sin compilar: se corrige con los logs de GitHub Actions.

## Sin Python
Los datos de Santiago se preparan desde `docs/index.html` (Settings -> "Construir grafo desde .osm.pbf"; Instituciones -> "Importar Excel institucional"). Luego se exportan (`grafo_santiago.json`, `instituciones_rm.geojson`) y se importan en la app Android.

## Mapa offline sin Python/Java
OFFLINE MAPS -> "Descargar Gran Santiago (MapTiler)": usa el OfflineManager de MapLibre. Ojo con los términos de MapTiler Cloud (caché personal de un solo usuario).

## Antes del primer build
1. Crea el secret `MAPTILER_KEY` (Settings -> Secrets and variables -> Actions).
2. Haz push. En Actions se generan dos artefactos: `ERT-debug-apk` y `build-log` (el log completo, util si algo falla).
3. Settings -> Pages -> carpeta `/docs` para tener `index.html` en linea (el GPS del navegador necesita HTTPS).
