package com.dronerange.app.ui

import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dronerange.app.R
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.ScaleBarOverlay
import org.osmdroid.views.overlay.compass.CompassOverlay
import org.osmdroid.views.overlay.compass.InternalCompassOrientationProvider

enum class MapLayerType {
    STANDARD,
    TOPO,
    SATELLITE
}

private object MapTileSources {
    val topo: ITileSource = XYTileSource(
        "OpenTopoMap",
        0,
        17,
        256,
        ".png",
        arrayOf(
            "https://a.tile.opentopomap.org/",
            "https://b.tile.opentopomap.org/"
        )
    )

    val satellite: ITileSource = XYTileSource(
        "EsriWorldImagery",
        0,
        18,
        256,
        ".jpg",
        arrayOf(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"
        )
    )

    fun forLayer(layer: MapLayerType): ITileSource = when (layer) {
        MapLayerType.STANDARD -> TileSourceFactory.MAPNIK
        MapLayerType.TOPO -> topo
        MapLayerType.SATELLITE -> satellite
    }
}

@Composable
fun OsmMap(
    latitude: Double,
    longitude: Double,
    radiusKm: Double,
    controlRangeKm: Double,
    targetLat: Double?,
    targetLon: Double?,
    layer: MapLayerType,
    onLayerChange: (MapLayerType) -> Unit,
    centerTrigger: Int,
    onPointSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shape = RoundedCornerShape(14.dp)
    var layerMenuExpanded by remember { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            setTileSource(MapTileSources.forLayer(layer))
            controller.setZoom(10.5)
            controller.setCenter(GeoPoint(latitude, longitude))
        }
    }

    val compassOverlay = remember(mapView) {
        CompassOverlay(context, InternalCompassOrientationProvider(context), mapView).apply {
            enableCompass()
        }
    }

    val scaleBarOverlay = remember(mapView) {
        ScaleBarOverlay(mapView).apply {
            setCentred(false)
            setAlignRight(false)
        }
    }

    DisposableEffect(lifecycleOwner, mapView, compassOverlay) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    compassOverlay.enableCompass()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    compassOverlay.disableCompass()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            compassOverlay.disableCompass()
            mapView.onDetach()
        }
    }

    Card(
        modifier = modifier,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
                factory = {
                    val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                            val point = mapView.projection.fromPixels(e.x.toInt(), e.y.toInt()) as GeoPoint
                            onPointSelected(point.latitude, point.longitude)
                            return true
                        }
                    })
                    mapView.setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                        detector.onTouchEvent(event)
                        false
                    }
                    mapView
                },
                update = { map ->
                    val targetSource = MapTileSources.forLayer(layer)
                    if (map.tileProvider.tileSource.name() != targetSource.name()) {
                        map.setTileSource(targetSource)
                    }

                    val center = GeoPoint(latitude, longitude)
                    if (centerTrigger > 0) {
                        map.controller.animateTo(center)
                    }

                    map.overlays.clear()

                    val rangeCircle = Polygon(map).apply {
                        setPoints(Polygon.pointsAsCircle(center, (radiusKm * 1000.0).coerceAtLeast(10.0)))
                        setFillColor(0x2219B9D2)
                        setStrokeColor(android.graphics.Color.rgb(25, 185, 210))
                        setStrokeWidth(3f)
                    }

                    if (controlRangeKm > 0.0) {
                        val linkCircle = Polygon(map).apply {
                            setPoints(Polygon.pointsAsCircle(center, (controlRangeKm * 1000.0).coerceAtLeast(10.0)))
                            setFillColor(0x149C89C9)
                            setStrokeColor(android.graphics.Color.argb(210, 156, 137, 201))
                            setStrokeWidth(2f)
                        }
                        map.overlays.add(linkCircle)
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

                    map.overlays.add(rangeCircle)
                    map.overlays.add(centerMarker)
                    map.overlays.add(startMarker)

                    if (targetLat != null && targetLon != null) {
                        val targetPoint = GeoPoint(targetLat, targetLon)
                        val line = Polyline(map).apply {
                            setPoints(listOf(center, targetPoint))
                            outlinePaint.color = android.graphics.Color.rgb(156, 137, 201)
                            outlinePaint.strokeWidth = 5f
                        }
                        val targetMarker = Marker(map).apply {
                            position = targetPoint
                            title = "Target"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        }
                        map.overlays.add(line)
                        map.overlays.add(targetMarker)
                    }

                    map.overlays.add(scaleBarOverlay)
                    map.overlays.add(compassOverlay)
                    map.invalidate()
                }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                FilledTonalIconButton(onClick = { layerMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = stringResource(R.string.map_layer_switcher)
                    )
                }
                DropdownMenu(
                    expanded = layerMenuExpanded,
                    onDismissRequest = { layerMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.map_layer_standard)) },
                        onClick = {
                            layerMenuExpanded = false
                            onLayerChange(MapLayerType.STANDARD)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.map_layer_topo)) },
                        onClick = {
                            layerMenuExpanded = false
                            onLayerChange(MapLayerType.TOPO)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.map_layer_satellite)) },
                        onClick = {
                            layerMenuExpanded = false
                            onLayerChange(MapLayerType.SATELLITE)
                        }
                    )
                }
            }
        }
    }
}
