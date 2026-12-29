package com.personalrating.android.ui.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.ui.components.RatingSlider
import com.personalrating.android.ui.viewmodel.DishViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

@Composable
fun EditDishScreen(
    dishId: Long,
    onNavigateBack: () -> Unit,
    viewModel: DishViewModel = viewModel(),
) {
    LaunchedEffect(dishId) {
        viewModel.loadDish(dishId)
    }

    val selectedDish by viewModel.selectedDish.collectAsStateWithLifecycle()

    var isInitialized by rememberSaveable(dishId) { mutableStateOf(false) }
    var title by rememberSaveable(dishId) { mutableStateOf("") }
    var comment by rememberSaveable(dishId) { mutableStateOf("") }
    var rating by rememberSaveable(dishId) { mutableFloatStateOf(5f) }
    var originalUris by rememberSaveable(dishId) { mutableStateOf<List<String>>(emptyList()) }
    var pictureUris by rememberSaveable(dishId) { mutableStateOf<List<String>>(emptyList()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedDish) {
        val dish = selectedDish
        if (!isInitialized && dish != null && dish.id == dishId) {
            title = dish.title
            comment = dish.comment
            rating = dish.rating
            val parsed = ImageHelper.parseImageUris(dish.pictureUris)
            originalUris = parsed
            pictureUris = parsed
            isInitialized = true
        }
    }

    val titleValidation = ValidationUtils.validateTitle(title)
    val commentValidation = ValidationUtils.validateComment(comment)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        commentValidation is ValidationUtils.ValidationResult.Success &&
        ValidationUtils.isValidRating(rating) &&
        pictureUris.isNotEmpty()

    fun cancelAndCleanup() {
        val unsavedNewUris = pictureUris.filterNot { it in originalUris }
        if (unsavedNewUris.isNotEmpty()) {
            scope.launch {
                ImageHelper.deleteImageUrisFromInternalStorage(context, unsavedNewUris)
                onNavigateBack()
            }
        } else {
            onNavigateBack()
        }
    }

    BackHandler(onBack = ::cancelAndCleanup)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val copied = uris.mapNotNull { uri ->
                    ImageHelper.copyImageToInternalStorage(context, uri)?.toString()
                }
                pictureUris += copied
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Dish") },
            text = { Text("Are you sure you want to delete this dish? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDish?.let { dish ->
                            showDeleteDialog = false
                            val unsavedNewUris = pictureUris.filterNot { it in originalUris }
                            scope.launch {
                                ImageHelper.deleteImageUrisFromInternalStorage(context, unsavedNewUris)
                                viewModel.deleteDish(dish) {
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
                title = { Text("Edit Dish") },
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
                label = { Text("Dish Name *") },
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
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe this dish") },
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
                Icon(Icons.Default.AddAPhoto, "Add Photos")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Photos *")
            }

            if (pictureUris.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(pictureUris, key = { it }) { uri ->
                        Box {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Dish Photo",
                                modifier = Modifier.size(120.dp),
                                contentScale = ContentScale.Crop,
                            )
                            IconButton(
                                onClick = {
                                    pictureUris = pictureUris - uri
                                    // Delete immediately only if it was added during this edit session;
                                    // original photos are deleted only once Save Changes commits.
                                    if (uri !in originalUris) {
                                        scope.launch {
                                            ImageHelper.deleteImageFromInternalStorage(context, uri)
                                        }
                                    }
                                },
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (isFormValid) {
                        selectedDish?.let { dish ->
                            val updatedDish = dish.copy(
                                title = title.trim(),
                                pictureUris = pictureUris.joinToString(","),
                                comment = comment.trim(),
                                rating = rating,
                            )
                            val removedOriginals = originalUris.filterNot { it in pictureUris }
                            viewModel.updateDish(
                                dish = updatedDish,
                                removedImageUris = removedOriginals,
                                onSuccess = onNavigateBack,
                            )
                        }
                    }
                },
                enabled = isFormValid && selectedDish != null,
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
                Text("Delete Dish")
            }
        }
    }
}
