package com.personalrating.android.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalrating.android.ui.viewmodel.RestaurantViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRestaurantScreen(
    restaurantId: Long,
    onNavigateBack: () -> Unit,
    onPickLocation: (lat: Double?, lng: Double?) -> Unit,
    selectedAddress: String? = null,
    selectedLat: Double? = null,
    selectedLng: Double? = null,
    viewModel: RestaurantViewModel = viewModel()
) {
    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    val selectedRestaurant by viewModel.selectedRestaurant.collectAsState()

    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(selectedRestaurant) {
        selectedRestaurant?.restaurant?.let { restaurant ->
            title = restaurant.title
            location = restaurant.location
            latitude = restaurant.latitude
            longitude = restaurant.longitude
        }
    }

    // Update location when returning from map picker
    LaunchedEffect(selectedAddress, selectedLat, selectedLng) {
        if (selectedAddress != null && selectedLat != null && selectedLng != null) {
            location = selectedAddress
            latitude = selectedLat
            longitude = selectedLng
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Restaurant") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Restaurant Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location *") },
                placeholder = { Text("Select on map or enter address") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 2,
                trailingIcon = {
                    IconButton(
                        onClick = { onPickLocation(latitude, longitude) }
                    ) {
                        Icon(Icons.Default.Map, "Select on map")
                    }
                }
            )

            Text(
                text = "💡 Tip: Tap the map icon to select a location on the map",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    if (title.isNotBlank() && location.isNotBlank()) {
                        selectedRestaurant?.restaurant?.let { restaurant ->
                            val updatedRestaurant = restaurant.copy(
                                title = title,
                                location = location,
                                latitude = latitude,
                                longitude = longitude
                            )
                            viewModel.updateRestaurant(updatedRestaurant) {
                                onNavigateBack()
                            }
                        }
                    }
                },
                enabled = title.isNotBlank() && location.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
        }
    }
}
