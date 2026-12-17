package re.alon.sorties.ui.map

import android.content.Context
import android.location.LocationManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.GeoUtils

/**
 * Carte OpenStreetMap gratuite (osmdroid) sans clé API payante.
 * Ne demande la permission GPS que si l'utilisateur appuie sur "Ma position".
 */
@Composable
fun ReunionOsmMap(
    activities: List<ActivityOuting>,
    focusPoint: GeoPoint,
    userLocation: GeoPoint?,
    onActivitySelected: (ActivityOuting) -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(10.5)
            controller.setCenter(focusPoint)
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

    var lastAnimatedFocus by remember { mutableStateOf<GeoPoint?>(null) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.overlays.clear()

                userLocation?.let { loc ->
                    val meMarker = Marker(view).apply {
                        position = loc
                        title = "Votre position approximative"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(meMarker)
                }

                activities.forEach { outing ->
                    val marker = Marker(view).apply {
                        position = GeoPoint(outing.latitude, outing.longitude)
                        title = outing.title
                        snippet = "${outing.commune} • ${outing.meetingPlace}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onActivitySelected(outing)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }

                if (lastAnimatedFocus != focusPoint) {
                    lastAnimatedFocus = focusPoint
                    view.controller.animateTo(focusPoint)
                }
                view.invalidate()
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "OpenStreetMap • © contributeurs OSM",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        FloatingActionButton(
            onClick = onRequestLocation,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = "Centrer sur ma position")
        }
    }
}

/**
 * Sélecteur cartographique gratuit pour choisir le point de rendez-vous d'une sortie.
 */
@Composable
fun OsmPointPickerDialog(
    initialLat: Double,
    initialLng: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    var pickedPoint by remember { mutableStateOf(GeoPoint(initialLat, initialLng)) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Point de rendez-vous sur la carte",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Touchez la carte pour placer le repère (${"%.4f".format(pickedPoint.latitude)}, ${"%.4f".format(pickedPoint.longitude)}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .padding(vertical = 12.dp)
                ) {
                    AndroidView(
                        factory = {
                            MapView(context).apply {
                                setTileSource(TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)
                                controller.setZoom(13.0)
                                controller.setCenter(pickedPoint)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            view.overlays.clear()
                            val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                    if (p != null) {
                                        pickedPoint = p
                                    }
                                    return true
                                }

                                override fun longPressHelper(p: GeoPoint?): Boolean = false
                            })
                            view.overlays.add(eventsOverlay)
                            val pin = Marker(view).apply {
                                position = pickedPoint
                                title = "Lieu de rendez-vous"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                            view.overlays.add(pin)
                            view.invalidate()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Annuler")
                    }
                    Button(onClick = { onConfirm(pickedPoint.latitude, pickedPoint.longitude) }) {
                        Text("Valider ce point")
                    }
                }
            }
        }
    }
}

@Suppress("MissingPermission")
fun readLastKnownDeviceLocation(context: Context): GeoPoint? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    for (provider in providers) {
        val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        if (loc != null) {
            return GeoPoint(loc.latitude, loc.longitude)
        }
    }
    return GeoPoint(GeoUtils.REUNION_CENTER_LAT, GeoUtils.REUNION_CENTER_LNG)
}
