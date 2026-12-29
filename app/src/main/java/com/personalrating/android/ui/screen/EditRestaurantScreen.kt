package com.personalrating.android.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import com.personalrating.android.util.ValidationUtils

@Composable
fun EditRestaurantScreen(
    restaurantId: Long,
    onNavigateBack: () -> Unit,
    onDeleted: () -> Unit = onNavigateBack,
    onPickLocation: (lat: Double?, lng: Double?) -> Unit,
    selectedAddress: String? = null,
    selectedLat: Double? = null,
    selectedLng: Double? = null,
    onLocationResultConsumed: () -> Unit = {},
    viewModel: RestaurantViewModel = viewModel(),
) {
    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    val selectedRestaurant by viewModel.selectedRestaurant.collectAsStateWithLifecycle()

    var isInitialized by rememberSaveable(restaurantId) { mutableStateOf(false) }
    var title by rememberSaveable(restaurantId) { mutableStateOf("") }
    var location by rememberSaveable(restaurantId) { mutableStateOf("") }
    var latitude by rememberSaveable(restaurantId) { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable(restaurantId) { mutableStateOf<Double?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedRestaurant) {
        val restaurant = selectedRestaurant?.restaurant
        if (!isInitialized && restaurant != null && restaurant.id == restaurantId) {
            title = restaurant.title
            location = restaurant.location
            latitude = restaurant.latitude
            longitude = restaurant.longitude
            isInitialized = true
        }
    }

    LaunchedEffect(selectedAddress, selectedLat, selectedLng) {
        if (selectedAddress != null && selectedLat != null && selectedLng != null) {
            location = selectedAddress
            latitude = selectedLat
            longitude = selectedLng
            onLocationResultConsumed()
        }
    }

    val titleValidation = ValidationUtils.validateTitle(title)
    val locationValidation = ValidationUtils.validateLocation(location)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        locationValidation is ValidationUtils.ValidationResult.Success

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Restaurant") },
            text = {
                Text("Are you sure you want to delete this restaurant and all of its visits? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedRestaurant?.restaurant?.let { restaurant ->
                            showDeleteDialog = false
                            viewModel.deleteRestaurant(restaurant) {
                                onDeleted()
                            }
                        }
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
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
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Restaurant Name *") },
                isError = title.isNotEmpty() && titleValidation is ValidationUtils.ValidationResult.Error,
                supportingText = if (title.isNotEmpty() && titleValidation is ValidationUtils.ValidationResult.Error) {
                    { Text(titleValidation.message) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location *") },
                placeholder = { Text("Select on map or enter address") },
                isError = location.isNotEmpty() && locationValidation is ValidationUtils.ValidationResult.Error,
                supportingText = if (location.isNotEmpty() && locationValidation is ValidationUtils.ValidationResult.Error) {
                    { Text(locationValidation.message) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 2,
                trailingIcon = {
                    IconButton(onClick = { onPickLocation(latitude, longitude) }) {
                        Icon(Icons.Default.Map, "Select on map")
                    }
                },
            )

            Text(
                text = "Tip: Tap the map icon to select a location on the map",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = {
                    if (isFormValid) {
                        selectedRestaurant?.restaurant?.let { restaurant ->
                            val updatedRestaurant = restaurant.copy(
                                title = title.trim(),
                                location = location.trim(),
                                latitude = latitude,
                                longitude = longitude,
                            )
                            viewModel.updateRestaurant(updatedRestaurant) {
                                onNavigateBack()
                            }
                        }
                    }
                },
                enabled = isFormValid && selectedRestaurant != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Changes")
            }

            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Restaurant")
            }
        }
    }
}
