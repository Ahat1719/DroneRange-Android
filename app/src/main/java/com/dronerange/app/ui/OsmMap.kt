package com.dronerange.app.ui

import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    radiusKm: Double,
    centerTrigger: Int,
    onPointSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            setTileSource(TileSourceFactory.MAPNIK)
            controller.setZoom(10.5)
            controller.setCenter(GeoPoint(latitude, longitude))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = {
            val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val point = mapView.projection.fromPixels(e.x.toInt(), e.y.toInt()) as GeoPoint
                    onPointSelected(point.latitude, point.longitude)
                    return true
                }
            })
            mapView.setOnTouchListener { _, event ->
                detector.onTouchEvent(event)
                false
            }
            mapView
        },
        update = { map ->
            val center = GeoPoint(latitude, longitude)
            if (centerTrigger > 0) {
                map.controller.animateTo(center)
            }

            map.overlays.clear()

            val circle = Polygon(map).apply {
                setPoints(Polygon.pointsAsCircle(center, (radiusKm * 1000.0).coerceAtLeast(10.0)))
                setFillColor(0x2219B9D2)
                setStrokeColor(android.graphics.Color.rgb(25, 185, 210))
                setStrokeWidth(3f)
            }

            val centerMarker = Marker(map).apply {
                position = center
                title = "Zone center"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }

            val startMarker = Marker(map).apply {
                position = center
                title = "Start"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }

            map.overlays.add(circle)
            map.overlays.add(centerMarker)
            map.overlays.add(startMarker)
            map.invalidate()
        }
    )
}