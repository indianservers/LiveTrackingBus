package com.indianservers.parentbustracker.presentation.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.indianservers.parentbustracker.core.map.MapUtils
import com.indianservers.parentbustracker.core.map.OsmdroidInitializer
import com.indianservers.parentbustracker.domain.model.RoutePoint
import com.indianservers.parentbustracker.domain.model.SchoolStop
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun BusMapView(
    selectedBusId: String,
    latitude: Double,
    longitude: Double,
    zoom: Double,
    statusText: String,
    routePoints: List<RoutePoint> = emptyList(),
    schoolStops: List<SchoolStop> = emptyList(),
    selectedStopId: String = "",
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        MapPreviewSurface(
            selectedBusId = selectedBusId,
            statusText = statusText,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        OsmdroidInitializer.initialize(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
        }
    }

    LaunchedEffect(
        mapView,
        selectedBusId,
        latitude,
        longitude,
        zoom,
        statusText,
        routePoints,
        schoolStops,
        selectedStopId,
    ) {
        mapView.showSelectedBusMarker(
            selectedBusId = selectedBusId,
            latitude = latitude,
            longitude = longitude,
            zoom = zoom,
            statusText = statusText,
            routePoints = routePoints,
            schoolStops = schoolStops,
            selectedStopId = selectedStopId,
        )
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_DESTROY -> mapView.onDetach()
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
        factory = { mapView },
        update = { view ->
            view.showSelectedBusMarker(
                selectedBusId = selectedBusId,
                latitude = latitude,
                longitude = longitude,
                zoom = zoom,
                statusText = statusText,
                routePoints = routePoints,
                schoolStops = schoolStops,
                selectedStopId = selectedStopId,
            )
        },
    )
}

private fun MapView.showSelectedBusMarker(
    selectedBusId: String,
    latitude: Double,
    longitude: Double,
    zoom: Double,
    statusText: String,
    routePoints: List<RoutePoint>,
    schoolStops: List<SchoolStop>,
    selectedStopId: String,
) {
    val busPoint = MapUtils.busGeoPoint(latitude, longitude)

    overlays.clear()
    controller.setZoom(zoom)
    controller.setCenter(busPoint)

    if (routePoints.size >= 2) {
        val routeLine = Polyline().apply {
            setPoints(routePoints.map { MapUtils.busGeoPoint(it.latitude, it.longitude) })
            outlinePaint.color = android.graphics.Color.rgb(21, 101, 192)
            outlinePaint.strokeWidth = 6f
        }
        overlays.add(routeLine)
    }

    schoolStops.forEach { stop ->
        val stopLatitude = stop.latitude
        val stopLongitude = stop.longitude
        if (stopLatitude != null && stopLongitude != null) {
            val isSelected = stop.stopId.equals(selectedStopId, ignoreCase = true)
            val stopMarker = Marker(this).apply {
                position = MapUtils.busGeoPoint(stopLatitude, stopLongitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = if (isSelected) {
                    "Selected Stop: ${stop.stopName}"
                } else {
                    "School Stop: ${stop.stopName}"
                }
                snippet = stop.scheduledTime?.let { "Scheduled: $it" } ?: "Pickup point"
            }
            overlays.add(stopMarker)
        }
    }

    val marker = Marker(this).apply {
        position = busPoint
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        title = MapUtils.markerTitle(selectedBusId)
        snippet = statusText
    }

    overlays.add(marker)
    invalidate()
}

@Composable
private fun MapPreviewSurface(
    selectedBusId: String,
    statusText: String,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${MapUtils.markerTitle(selectedBusId)}\n$statusText",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
