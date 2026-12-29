package com.personalrating.android.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Job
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

private suspend fun getAddressFromCoordinates(
    geocoder: Geocoder,
    latitude: Double,
    longitude: Double,
): String {
    if (!Geocoder.isPresent()) {
        return String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
    }
    return try {
        suspendCancellableCoroutine { continuation ->
            geocoder.getFromLocation(
                latitude,
                longitude,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (continuation.isActive) {
                            val formatted = addresses.firstOrNull()?.toFormattedString().orEmpty()
                            continuation.resume(
                                formatted.ifBlank {
                                    String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
                                },
                            )
                        }
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) {
                            continuation.resume(
                                String.format(Locale.US, "%.5f, %.5f", latitude, longitude),
                            )
                        }
                    }
                },
            )
        }
    } catch (_: Exception) {
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
    }
}

@Composable
fun LocationPickerScreen(
    initialLat: Double?,
    initialLng: Double?,
    onLocationSelected: (address: String, lat: Double, lng: Double) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val geocoder = remember(context) { Geocoder(context, Locale.getDefault()) }

    // Default to Zurich if no initial coordinates provided
    val initialPosition = remember(initialLat, initialLng) {
        if (initialLat != null && initialLng != null) {
            GeoPoint(initialLat, initialLng)
        } else {
            GeoPoint(47.3769, 8.5417)
        }
    }

    var selectedPosition by remember { mutableStateOf(initialPosition) }
    var selectedAddress by remember { mutableStateOf("") }
    var isLoadingAddress by remember { mutableStateOf(false) }
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var geocodeJob by remember { mutableStateOf<Job?>(null) }

    fun getAddressFromLocation(geoPoint: GeoPoint) {
        geocodeJob?.cancel()
        isLoadingAddress = true
        geocodeJob = scope.launch {
            selectedAddress = try {
                getAddressFromCoordinates(
                    geocoder,
                    geoPoint.latitude,
                    geoPoint.longitude,
                )
            } finally {
                isLoadingAddress = false
            }
        }
    }

    fun updateMarker(geoPoint: GeoPoint) {
        val map = mapView ?: return
        map.overlays.filterIsInstance<Marker>().forEach { map.overlays.remove(it) }
        map.overlays.add(
            Marker(map).apply {
                position = geoPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Selected Location"
            },
        )
        map.invalidate()
    }

    fun fetchLastLocation() {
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
            // Permission revoked mid-flight; ignore safely
        }
    }

    LaunchedEffect(initialLat, initialLng) {
        if (initialLat != null && initialLng != null) {
            getAddressFromLocation(initialPosition)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLastLocation()
        }
    }

    fun moveToCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchLastLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val map = mapView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> map?.onResume()
                Lifecycle.Event.ON_PAUSE -> map?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            map?.onPause()
            map?.onDetach()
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
                                    selectedPosition.longitude,
                                )
                            }
                        },
                        enabled = selectedAddress.isNotBlank() && !isLoadingAddress,
                    ) {
                        Icon(Icons.Default.Check, "Confirm Location")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { moveToCurrentLocation() },
                modifier = Modifier.padding(bottom = 100.dp),
            ) {
                Icon(Icons.Default.MyLocation, "My Location")
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    // Configure osmdroid user agent before initializing MapView
                    Configuration.getInstance().userAgentValue = ctx.packageName
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(15.0)
                        controller.setCenter(initialPosition)

                        val mapEventsReceiver = object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                selectedPosition = p
                                updateMarker(p)
                                getAddressFromLocation(p)
                                return true
                            }

                            override fun longPressHelper(p: GeoPoint): Boolean = false
                        }
                        overlays.add(0, MapEventsOverlay(mapEventsReceiver))

                        if (initialLat != null && initialLng != null) {
                            overlays.add(
                                Marker(this).apply {
                                    position = initialPosition
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    title = "Selected Location"
                                },
                            )
                        }

                        onResume()
                        mapView = this
                    }
                },
                update = { view ->
                    mapView = view
                },
            )

            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Selected Address",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (isLoadingAddress) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Loading address...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Text(
                            text = selectedAddress.ifEmpty { "Tap on the map to select a location" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (selectedAddress.isNotBlank()) {
                                onLocationSelected(
                                    selectedAddress,
                                    selectedPosition.latitude,
                                    selectedPosition.longitude,
                                )
                            }
                        },
                        enabled = selectedAddress.isNotBlank() && !isLoadingAddress,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Use This Location")
                    }
                }
            }
        }
    }
}
