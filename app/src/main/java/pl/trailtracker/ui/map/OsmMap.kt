package pl.trailtracker.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.util.GeoPoint
import org.osmdroid.util.GeoPoint as OsmPoint

/** Zdjęcia satelitarne Esri World Imagery (bez klucza API). */
private object EsriSatellite : OnlineTileSourceBase(
    "EsriWorldImagery", 0, 19, 256, ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
    "Esri, Maxar, Earthstar Geographics",
) {
    override fun getTileURLString(index: Long): String =
        baseUrl + MapTileIndex.getZoom(index) + "/" + MapTileIndex.getY(index) + "/" + MapTileIndex.getX(index)
}

/**
 * Mapa OpenStreetMap (osmdroid) w Compose: trasa szlaku, ponumerowane kamienie i pozycja użytkownika.
 * @param recenterKey zmiana wartości wymusza wycentrowanie mapy na użytkowniku.
 */
@Composable
fun OsmTrailMap(
    milestones: List<MilestoneEntity>,
    nextMilestoneId: Long?,
    myLocation: GeoPoint?,
    satellite: Boolean,
    offline: Boolean,
    recenterKey: Int,
    onMilestoneClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val holder = remember { MapHolder() }
    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(13.0)
            isTilesScaledToDpi = true
        }
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.clipToBounds(),
        update = { map ->
            val source = if (satellite) EsriSatellite else TileSourceFactory.OpenTopo
            if (map.tileProvider.tileSource.name() != source.name()) map.setTileSource(source)
            map.setUseDataConnection(!offline)

            map.overlays.clear()
            if (milestones.isNotEmpty()) {
                val route = Polyline(map).apply {
                    setPoints(milestones.map { OsmPoint(it.lat, it.lon) })
                    outlinePaint.color = android.graphics.Color.WHITE
                    outlinePaint.strokeWidth = 12f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                map.overlays.add(route)
                milestones.forEach { m ->
                    val color = when {
                        m.unlockedAt != null -> 0xFF2F6B55.toInt()
                        m.id == nextMilestoneId -> 0xFFEC7A3B.toInt()
                        else -> 0xFF1D2A24.toInt()
                    }
                    map.overlays.add(Marker(map).apply {
                        position = OsmPoint(m.lat, m.lon)
                        icon = numberBadge(context, m.orderIndex.toString(), color)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = m.name
                        setOnMarkerClickListener { _, _ -> onMilestoneClick(m.id); true }
                    })
                }
            }
            myLocation?.let { me ->
                map.overlays.add(Marker(map).apply {
                    position = OsmPoint(me.lat, me.lon)
                    icon = locationDot(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    title = "Tu jesteś"
                    setInfoWindow(null)
                })
            }
            map.invalidate()

            // dopasowanie widoku: przy zmianie szlaku – cała trasa, po kliknięciu „lokalizuj” – użytkownik
            val trailKey = milestones.firstOrNull()?.trailId
            if (trailKey != null && holder.fittedTrail != trailKey) {
                holder.fittedTrail = trailKey
                val box = BoundingBox.fromGeoPoints(milestones.map { OsmPoint(it.lat, it.lon) })
                val fit = { map.zoomToBoundingBox(box.increaseByScale(1.35f), false, 48) }
                if (map.width > 0 && map.height > 0) map.post { fit() } else map.addOnFirstLayoutListener { _, _, _, _, _ -> fit() }
            }
            if (recenterKey != holder.recenterKey) {
                holder.recenterKey = recenterKey
                myLocation?.let { map.controller.animateTo(OsmPoint(it.lat, it.lon), 15.5, 600L) }
            }
        },
    )
}

private class MapHolder {
    var fittedTrail: Long? = null
    var recenterKey: Int = 0
}

private fun numberBadge(context: Context, text: String, color: Int): BitmapDrawable {
    val d = context.resources.displayMetrics.density
    val size = (26 * d).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.WHITE
    c.drawCircle(size / 2f, size / 2f, size / 2f, p)
    p.color = color
    c.drawCircle(size / 2f, size / 2f, size / 2f - 2.5f * d, p)
    p.color = android.graphics.Color.WHITE
    p.textSize = 12 * d
    p.isFakeBoldText = true
    p.textAlign = Paint.Align.CENTER
    c.drawText(text, size / 2f, size / 2f - (p.descent() + p.ascent()) / 2, p)
    return BitmapDrawable(context.resources, bmp)
}

private fun locationDot(context: Context): BitmapDrawable {
    val d = context.resources.displayMetrics.density
    val size = (30 * d).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = 0x55EC7A3B
    c.drawCircle(size / 2f, size / 2f, size / 2f, p)
    p.color = android.graphics.Color.WHITE
    c.drawCircle(size / 2f, size / 2f, 8 * d, p)
    p.color = 0xFFEC7A3B.toInt()
    c.drawCircle(size / 2f, size / 2f, 6 * d, p)
    return BitmapDrawable(context.resources, bmp)
}
