package com.dronerange.app.ui

import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Circle
import org.osmdroid.views.overlay.Marker

@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    radiusKm: Double,
    onPointSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapView(context).apply {
                setMultiTouchControls(true)
                controller.setZoom(10.5)
                controller.setCenter(GeoPoint(latitude, longitude))
                setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        val projection = projection
                        val point = projection.fromPixels(event.x.toInt(), event.y.toInt()) as GeoPoint
                        onPointSelected(point.latitude, point.longitude)
                    }
                    false
                }
            }
        },
        update = { map ->
            val center = GeoPoint(latitude, longitude)
            map.overlays.clear()
            val circle = Circle(map).apply {
                position = center
                radius = radiusKm * 1000.0
                fillColor = 0x2219B9D2
                outlinePaint.color = android.graphics.Color.rgb(25, 185, 210)
                outlinePaint.strokeWidth = 3f
            }
            val marker = Marker(map).apply {
                position = center
                title = "Точка старта"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(circle)
            map.overlays.add(marker)
            map.invalidate()
        }
    )
}
