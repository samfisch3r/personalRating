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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import com.personalrating.android.ui.viewmodel.DrinkViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

private val EditDrinkTypes = listOf("Wine", "Beer", "Cocktail")

@Composable
fun EditDrinkScreen(
    drinkId: Long,
    onNavigateBack: () -> Unit,
    viewModel: DrinkViewModel = viewModel(),
) {
    LaunchedEffect(drinkId) {
        viewModel.loadDrink(drinkId)
    }

    val selectedDrink by viewModel.selectedDrink.collectAsStateWithLifecycle()

    var isInitialized by rememberSaveable(drinkId) { mutableStateOf(false) }
    var title by rememberSaveable(drinkId) { mutableStateOf("") }
    var drinkType by rememberSaveable(drinkId) { mutableStateOf("Beer") }
    var expanded by remember { mutableStateOf(false) }
    var comment by rememberSaveable(drinkId) { mutableStateOf("") }
    var country by rememberSaveable(drinkId) { mutableStateOf("") }
    var whereFrom by rememberSaveable(drinkId) { mutableStateOf("") }
    var rating by rememberSaveable(drinkId) { mutableFloatStateOf(5f) }
    var originalPictureUri by rememberSaveable(drinkId) { mutableStateOf<String?>(null) }
    var pictureUri by rememberSaveable(drinkId) { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedDrink) {
        val drink = selectedDrink
        if (!isInitialized && drink != null && drink.id == drinkId) {
            title = drink.title
            drinkType = drink.drinkType
            comment = drink.comment
            country = drink.country
            whereFrom = drink.whereFrom
            rating = drink.rating
            originalPictureUri = drink.pictureUri
            pictureUri = drink.pictureUri
            isInitialized = true
        }
    }

    val titleValidation = ValidationUtils.validateTitle(title)
    val commentValidation = ValidationUtils.validateComment(comment)
    val whereFromValidation = ValidationUtils.validateLocation(whereFrom)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        commentValidation is ValidationUtils.ValidationResult.Success &&
        whereFromValidation is ValidationUtils.ValidationResult.Success &&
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
                    ImageHelper.deleteImageFromInternalStorage(context, previousUnsaved)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Drink") },
            text = { Text("Are you sure you want to delete this drink? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDrink?.let { drink ->
                            showDeleteDialog = false
                            val unsavedReplacement = pictureUri.takeIf { it != originalPictureUri }
                            scope.launch {
                                ImageHelper.deleteImageFromInternalStorage(context, unsavedReplacement)
                                viewModel.deleteDrink(drink) {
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
                title = { Text("Edit Drink") },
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
                label = { Text("Name *") },
                placeholder = { Text("e.g., Merlot 2020, Heineken, Mojito") },
                isError = title.isNotEmpty() && titleValidation is ValidationUtils.ValidationResult.Error,
                supportingText = if (title.isNotEmpty() && titleValidation is ValidationUtils.ValidationResult.Error) {
                    { Text(titleValidation.message) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = drinkType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Type *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    EditDrinkTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = {
                                drinkType = type
                                expanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional notes about this drink") },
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

            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("Country") },
                placeholder = { Text("e.g., France, Germany, Mexico") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedTextField(
                value = whereFrom,
                onValueChange = { whereFrom = it },
                label = { Text("Where From *") },
                placeholder = { Text("e.g., Local store, Bar, Brewery") },
                isError = whereFrom.isNotEmpty() && whereFromValidation is ValidationUtils.ValidationResult.Error,
                supportingText = if (whereFrom.isNotEmpty() && whereFromValidation is ValidationUtils.ValidationResult.Error) {
                    { Text(whereFromValidation.message) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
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
                    contentDescription = "Drink Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }

            Button(
                onClick = {
                    if (isFormValid) {
                        selectedDrink?.let { drink ->
                            val updatedDrink = drink.copy(
                                title = title.trim(),
                                drinkType = drinkType,
                                pictureUri = pictureUri,
                                comment = comment.trim(),
                                country = country.trim(),
                                whereFrom = whereFrom.trim(),
                                rating = rating,
                            )
                            val removedOriginal = originalPictureUri.takeIf { it != pictureUri }
                            viewModel.updateDrink(
                                drink = updatedDrink,
                                removedImageUri = removedOriginal,
                                onSuccess = onNavigateBack,
                            )
                        }
                    }
                },
                enabled = isFormValid && selectedDrink != null,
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
                Text("Delete Drink")
            }
        }
    }
}
