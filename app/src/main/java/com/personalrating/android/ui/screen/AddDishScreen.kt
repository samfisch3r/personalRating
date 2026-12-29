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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.Dish
import com.personalrating.android.ui.components.RatingSlider
import com.personalrating.android.ui.viewmodel.DishViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

@Composable
fun AddDishScreen(
    onNavigateBack: () -> Unit,
    viewModel: DishViewModel = viewModel(),
) {
    var title by rememberSaveable { mutableStateOf("") }
    var comment by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableFloatStateOf(5f) }
    var pictureUris by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val titleValidation = ValidationUtils.validateTitle(title)
    val commentValidation = ValidationUtils.validateComment(comment)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        commentValidation is ValidationUtils.ValidationResult.Success &&
        ValidationUtils.isValidRating(rating) &&
        pictureUris.isNotEmpty()

    fun cancelAndCleanup() {
        val unsaved = pictureUris
        if (unsaved.isNotEmpty()) {
            scope.launch {
                ImageHelper.deleteImageUrisFromInternalStorage(context, unsaved)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Dish") },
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
                                    scope.launch {
                                        ImageHelper.deleteImageFromInternalStorage(context, uri)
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
                        val dish = Dish(
                            title = title.trim(),
                            pictureUris = pictureUris.joinToString(","),
                            comment = comment.trim(),
                            rating = rating,
                        )
                        viewModel.insertDish(dish) {
                            onNavigateBack()
                        }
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
