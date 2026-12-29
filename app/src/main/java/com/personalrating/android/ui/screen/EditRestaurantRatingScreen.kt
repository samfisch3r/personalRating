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
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.ui.components.RatingSlider
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

@Composable
fun EditRestaurantRatingScreen(
    restaurantId: Long,
    ratingId: Long,
    onNavigateBack: () -> Unit,
    viewModel: RestaurantViewModel = viewModel(),
) {
    LaunchedEffect(restaurantId, ratingId) {
        viewModel.loadRating(restaurantId, ratingId)
    }

    val selectedRating by viewModel.selectedRating.collectAsStateWithLifecycle()

    var isInitialized by rememberSaveable(ratingId) { mutableStateOf(false) }
    var comment by rememberSaveable(ratingId) { mutableStateOf("") }
    var rating by rememberSaveable(ratingId) { mutableFloatStateOf(5f) }
    var originalPictureUri by rememberSaveable(ratingId) { mutableStateOf<String?>(null) }
    var pictureUri by rememberSaveable(ratingId) { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedRating) {
        val ratingData = selectedRating
        if (!isInitialized && ratingData != null && ratingData.id == ratingId) {
            comment = ratingData.comment
            rating = ratingData.rating
            originalPictureUri = ratingData.pictureUri
            pictureUri = ratingData.pictureUri
            isInitialized = true
        }
    }

    val commentValidation = ValidationUtils.validateComment(comment)
    val isFormValid = commentValidation is ValidationUtils.ValidationResult.Success &&
        ValidationUtils.isValidRating(rating)

    fun cancelAndCleanup() {
        val unsavedReplacement = pictureUri.takeIf { it != originalPictureUri }
        if (unsavedReplacement != null) {
            scope.launch {
                ImageHelper.deleteImageFromInternalStorage(context, unsavedReplacement)
                onNavigateBack()
            }
        } else {
            onNavigateBack()
        }
    }

    BackHandler(onBack = ::cancelAndCleanup)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { picked ->
            scope.launch {
                val previousUnsaved = pictureUri.takeIf { it != originalPictureUri }
                val copied = ImageHelper.copyImageToInternalStorage(context, picked)
                if (copied != null) {
                    pictureUri = copied.toString()
                    // Only delete previously staged unsaved photo; keep original until Save succeeds
                    ImageHelper.deleteImageFromInternalStorage(context, previousUnsaved)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Visit Rating") },
            text = { Text("Are you sure you want to delete this visit rating? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedRating?.let { ratingToDelete ->
                            showDeleteDialog = false
                            val unsavedReplacement = pictureUri.takeIf { it != originalPictureUri }
                            scope.launch {
                                ImageHelper.deleteImageFromInternalStorage(context, unsavedReplacement)
                                viewModel.deleteRating(ratingToDelete) {
                                    onNavigateBack()
                                }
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
                title = { Text("Edit Rating") },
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
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe this visit") },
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
                Icon(Icons.Default.AddAPhoto, "Change Photo")
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pictureUri == null) "Add Photo (Optional)" else "Change Photo")
            }

            pictureUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Rating Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }

            Button(
                onClick = {
                    if (isFormValid) {
                        selectedRating?.let { oldRating ->
                            val updatedRating = oldRating.copy(
                                pictureUri = pictureUri,
                                comment = comment.trim(),
                                rating = rating,
                            )
                            val removedOriginal = originalPictureUri.takeIf { it != pictureUri }
                            viewModel.updateRating(
                                rating = updatedRating,
                                removedImageUri = removedOriginal,
                                onSuccess = onNavigateBack,
                            )
                        }
                    }
                },
                enabled = isFormValid && selectedRating != null,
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
                Text("Delete Visit Rating")
            }
        }
    }
}
