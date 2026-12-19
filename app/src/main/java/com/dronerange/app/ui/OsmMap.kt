
package com.dronerange.app.ui

import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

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
                setTileSource(
                    org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK
                )

                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        val point = projection.fromPixels(
                            event.x.toInt(),
                            event.y.toInt()
                        ) as GeoPoint

                        onPointSelected(
                            point.latitude,
                            point.longitude
                        )
                    }
                    false
                }
            }
        },
        update = { map ->
            val center = GeoPoint(latitude, longitude)

            map.overlays.clear()

            // Расчётный радиус полёта
            val circle = Polygon(map).apply {
                setPoints(
                    Polygon.pointsAsCircle(
                        center,
                        radiusKm * 1000.0
                    )
                )

                setFillColor(0x2219B9D2)
                setStrokeColor(
                    android.graphics.Color.rgb(25, 185, 210)
                )
                setStrokeWidth(3f)
            }

            // Маркер точки старта
            val marker = Marker(map).apply {
                position = center
                title = "Точка старта"
                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            map.overlays.add(circle)
            map.overlays.add(marker)
            map.invalidate()
        }
    )
}
