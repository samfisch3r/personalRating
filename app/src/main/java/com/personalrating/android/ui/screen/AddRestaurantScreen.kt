package com.personalrating.android.ui.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.ui.components.RatingSlider
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

@Composable
fun AddRestaurantScreen(
    onNavigateBack: () -> Unit,
    onPickLocation: (lat: Double?, lng: Double?) -> Unit,
    selectedAddress: String? = null,
    selectedLat: Double? = null,
    selectedLng: Double? = null,
    onLocationResultConsumed: () -> Unit = {},
    viewModel: RestaurantViewModel = viewModel(),
) {
    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableFloatStateOf(5f) }
    var pictureUri by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val titleValidation = ValidationUtils.validateTitle(title)
    val locationValidation = ValidationUtils.validateLocation(location)
    val commentValidation = ValidationUtils.validateComment(comment)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        locationValidation is ValidationUtils.ValidationResult.Success &&
        commentValidation is ValidationUtils.ValidationResult.Success &&
        ValidationUtils.isValidRating(rating)

    fun cancelAndCleanup() {
        val unsavedUri = pictureUri
        if (unsavedUri != null) {
            scope.launch {
                ImageHelper.deleteImageFromInternalStorage(context, unsavedUri)
                onNavigateBack()
            }
        } else {
            onNavigateBack()
        }
    }

    BackHandler(onBack = ::cancelAndCleanup)

    LaunchedEffect(selectedAddress, selectedLat, selectedLng) {
        if (selectedAddress != null && selectedLat != null && selectedLng != null) {
            location = selectedAddress
            latitude = selectedLat
            longitude = selectedLng
            onLocationResultConsumed()
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { picked ->
            scope.launch {
                val previous = pictureUri
                val copied = ImageHelper.copyImageToInternalStorage(context, picked)
                if (copied != null) {
                    pictureUri = copied.toString()
                    ImageHelper.deleteImageFromInternalStorage(context, previous)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Restaurant") },
                navigationIcon = {
                    IconButton(onClick = ::cancelAndCleanup) {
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

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe your experience") },
                isError = commentValidation is ValidationUtils.ValidationResult.Error,
                supportingText = if (commentValidation is ValidationUtils.ValidationResult.Error) {
                    { Text(commentValidation.message) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5,
            )

            Text(
                text = "Rating: ${rating.toInt()}/10",
                style = MaterialTheme.typography.bodyLarge,
            )

            RatingSlider(
                rating = rating,
                onRatingChange = { rating = it },
            )

            Button(
                onClick = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.AddAPhoto, "Add Photo")
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pictureUri == null) "Add Photo (Optional)" else "Change Photo")
            }

            pictureUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Restaurant Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }

            Button(
                onClick = {
                    if (isFormValid) {
                        val restaurant = Restaurant(
                            title = title.trim(),
                            location = location.trim(),
                            latitude = latitude,
                            longitude = longitude,
                        )
                        viewModel.insertRestaurantWithRating(
                            restaurant = restaurant,
                            pictureUri = pictureUri,
                            comment = comment.trim(),
                            rating = rating,
                            onSuccess = onNavigateBack,
                        )
                    }
                },
                enabled = isFormValid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }
        }
    }
}
