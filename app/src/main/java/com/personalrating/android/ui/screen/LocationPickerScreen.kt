package com.personalrating.android.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Formats an Address object into a human-readable string.
 */
private fun Address.toFormattedString(): String {
    return buildString {
        thoroughfare?.let { append(it) }
        subThoroughfare?.let {
            if (isNotEmpty()) append(" ")
            append(it)
        }
        postalCode?.let {
            if (isNotEmpty()) append(", ")
            append(it)
        }
        locality?.let {
            if (isNotEmpty()) append(" ")
            append(it)
        }
        countryName?.let {
            if (isNotEmpty()) append(", ")
            append(it)
        }
    }.ifEmpty { getAddressLine(0) ?: "" }
}

/**
 * Gets address from coordinates using the modern async Geocoder API.
 */
private suspend fun getAddressFromCoordinates(
    geocoder: Geocoder,
    latitude: Double,
    longitude: Double
): String = try {
    suspendCancellableCoroutine { continuation ->
        geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
            val address = addresses.firstOrNull()?.toFormattedString() ?: ""
            continuation.resume(address)
        }
    }
} catch (_: Exception) {
    ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerScreen(
    initialLat: Double?,
    initialLng: Double?,
    onLocationSelected: (address: String, lat: Double, lng: Double) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geocoder = remember { Geocoder(context, Locale.getDefault()) }

    // Configure osmdroid
    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    // Default to Zurich if no initial coordinates provided
    val defaultLocation = GeoPoint(47.3769, 8.5417)
    val initialPosition = if (initialLat != null && initialLng != null) {
        GeoPoint(initialLat, initialLng)
    } else {
        defaultLocation
    }

    var selectedPosition by remember { mutableStateOf(initialPosition) }
    var selectedAddress by remember { mutableStateOf("") }
    var isLoadingAddress by remember { mutableStateOf(false) }
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Function to get address from coordinates
    fun getAddressFromLocation(geoPoint: GeoPoint) {
        isLoadingAddress = true
        scope.launch {
            selectedAddress = getAddressFromCoordinates(
                geocoder,
                geoPoint.latitude,
                geoPoint.longitude
            )
            isLoadingAddress = false
        }
    }

    // Function to update marker position
    fun updateMarker(geoPoint: GeoPoint) {
        val map = mapView ?: return
        // Remove existing markers (except the map events overlay at index 0)
        map.overlays.filterIsInstance<Marker>().forEach { map.overlays.remove(it) }
        // Add new marker
        map.overlays.add(Marker(map).apply {
            position = geoPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "Selected Location"
        })
        map.invalidate()
    }

    // Get address for initial position
    LaunchedEffect(Unit) {
        if (initialLat != null && initialLng != null) {
            getAddressFromLocation(initialPosition)
        }
    }

    // Location permission handling
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        val newPosition = GeoPoint(it.latitude, it.longitude)
                        selectedPosition = newPosition
                        mapView?.controller?.animateTo(newPosition, 17.0, 500L)
                        updateMarker(newPosition)
                        getAddressFromLocation(newPosition)
                    }
                }
            } catch (_: SecurityException) {
                // Handle exception
            }
        }
    }

    fun moveToCurrentLocation() {
        when (PackageManager.PERMISSION_GRANTED) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                try {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        location?.let {
                            val newPosition = GeoPoint(it.latitude, it.longitude)
                            selectedPosition = newPosition
                            mapView?.controller?.animateTo(newPosition, 17.0, 500L)
                            updateMarker(newPosition)
                            getAddressFromLocation(newPosition)
                        }
                    }
                } catch (_: SecurityException) {
                    // Handle exception
                }
            }
            else -> {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Location") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (selectedAddress.isNotBlank()) {
                                onLocationSelected(
                                    selectedAddress,
                                    selectedPosition.latitude,
                                    selectedPosition.longitude
                                )
                            }
                        },
                        enabled = selectedAddress.isNotBlank() && !isLoadingAddress
                    ) {
                        Icon(Icons.Default.Check, "Confirm Location")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { moveToCurrentLocation() },
                modifier = Modifier.padding(bottom = 100.dp)
            ) {
                Icon(Icons.Default.MyLocation, "My Location")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // OpenStreetMap View
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(15.0)
                        controller.setCenter(initialPosition)

                        // Add map click listener
                        val mapEventsReceiver = object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                selectedPosition = p
                                updateMarker(p)
                                getAddressFromLocation(p)
                                return true
                            }

                            override fun longPressHelper(p: GeoPoint): Boolean {
                                return false
                            }
                        }
                        overlays.add(0, MapEventsOverlay(mapEventsReceiver))

                        // Add initial marker
                        if (initialLat != null && initialLng != null) {
                            overlays.add(Marker(this).apply {
                                position = initialPosition
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = "Selected Location"
                            })
                        }

                        mapView = this
                    }
                },
                update = { view ->
                    mapView = view
                }
            )

            // Address display card at the bottom
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Selected Address",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (isLoadingAddress) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Loading address...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        Text(
                            text = selectedAddress.ifEmpty { "Tap on the map to select a location" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (selectedAddress.isNotBlank()) {
                                onLocationSelected(
                                    selectedAddress,
                                    selectedPosition.latitude,
                                    selectedPosition.longitude
                                )
                            }
                        },
                        enabled = selectedAddress.isNotBlank() && !isLoadingAddress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Use This Location")
                    }
                }
            }
        }
    }

    // Clean up map view on dispose
    DisposableEffect(Unit) {
        onDispose {
            mapView?.onDetach()
        }
    }
}
