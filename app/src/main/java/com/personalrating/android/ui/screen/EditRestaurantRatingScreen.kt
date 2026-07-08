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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import com.personalrating.android.util.ImageHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRestaurantRatingScreen(
    restaurantId: Long,
    ratingId: Long,
    onNavigateBack: () -> Unit,
    viewModel: RestaurantViewModel = viewModel()
) {
    LaunchedEffect(restaurantId, ratingId) {
        viewModel.loadRating(restaurantId, ratingId)
    }

    val selectedRating by viewModel.selectedRating.collectAsState()

    var comment by remember { mutableStateOf("") }
    var rating by remember { mutableFloatStateOf(5f) }
    var pictureUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(selectedRating) {
        selectedRating?.let { ratingData ->
            comment = ratingData.comment
            rating = ratingData.rating
            pictureUri = ratingData.pictureUri?.let { Uri.parse(it) }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Delete old image if it exists
            pictureUri?.let { oldUri ->
                ImageHelper.deleteImageFromInternalStorage(context, oldUri.toString())
            }
            // Copy new image to internal storage
            val copiedUri = ImageHelper.copyImageToInternalStorage(context, it)
            pictureUri = copiedUri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Rating") },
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
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe this visit") },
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
                Icon(Icons.Default.AddAPhoto, "Change Photo")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Change Photo (Optional)")
            }

            pictureUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Rating Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Button(
                onClick = {
                    selectedRating?.let { oldRating ->
                        val updatedRating = oldRating.copy(
                            pictureUri = pictureUri?.toString(),
                            comment = comment,
                            rating = rating
                        )
                        viewModel.updateRating(updatedRating) {
                            onNavigateBack()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
        }
    }
}
