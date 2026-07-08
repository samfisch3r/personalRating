package com.personalrating.android.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import com.personalrating.android.util.ImageHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRestaurantScreen(
    onNavigateBack: () -> Unit,
    onPickLocation: (lat: Double?, lng: Double?) -> Unit,
    selectedAddress: String? = null,
    selectedLat: Double? = null,
    selectedLng: Double? = null,
    viewModel: RestaurantViewModel = viewModel()
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var comment by remember { mutableStateOf("") }
    var rating by remember { mutableFloatStateOf(5f) }
    var pictureUri by remember { mutableStateOf<Uri?>(null) }

    // Update location when returning from map picker
    LaunchedEffect(selectedAddress, selectedLat, selectedLng) {
        if (selectedAddress != null && selectedLat != null && selectedLng != null) {
            location = selectedAddress
            latitude = selectedLat
            longitude = selectedLng
        }
    }

    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Copy image to internal storage
            val copiedUri = ImageHelper.copyImageToInternalStorage(context, it)
            pictureUri = copiedUri
        }
    }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Restaurant") },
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

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe your experience") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            Text(
                text = "Rating: ${rating.toInt()}/10",
                style = MaterialTheme.typography.bodyLarge
            )

            Slider(
                value = rating,
                onValueChange = { rating = it },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { imagePickerLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddAPhoto, "Add Photo")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Photo (Optional)")
            }

            pictureUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Restaurant Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && location.isNotBlank()) {
                        val restaurant = Restaurant(
                            title = title,
                            location = location,
                            latitude = latitude,
                            longitude = longitude
                        )

                        viewModel.insertRestaurant(restaurant) { restaurantId ->
                            val restaurantRating = RestaurantRating(
                                restaurantId = restaurantId,
                                pictureUri = pictureUri?.toString(),
                                comment = comment,
                                rating = rating
                            )
                            viewModel.insertRating(restaurantRating) {
                                onNavigateBack()
                            }
                        }
                    }
                },
                enabled = title.isNotBlank() && location.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}
