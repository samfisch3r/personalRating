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
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.ui.components.RatingSlider
import com.personalrating.android.ui.viewmodel.DrinkViewModel
import com.personalrating.android.util.ImageHelper
import com.personalrating.android.util.ValidationUtils
import kotlinx.coroutines.launch

private val DrinkTypes = listOf("Wine", "Beer", "Cocktail")

@Composable
fun AddDrinkScreen(
    onNavigateBack: () -> Unit,
    viewModel: DrinkViewModel = viewModel(),
) {
    var title by rememberSaveable { mutableStateOf("") }
    var drinkType by rememberSaveable { mutableStateOf("Beer") }
    var expanded by remember { mutableStateOf(false) }
    var comment by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("") }
    var whereFrom by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableFloatStateOf(5f) }
    var pictureUri by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val titleValidation = ValidationUtils.validateTitle(title)
    val commentValidation = ValidationUtils.validateComment(comment)
    val whereFromValidation = ValidationUtils.validateLocation(whereFrom)
    val isFormValid = titleValidation is ValidationUtils.ValidationResult.Success &&
        commentValidation is ValidationUtils.ValidationResult.Success &&
        whereFromValidation is ValidationUtils.ValidationResult.Success &&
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
                title = { Text("Add Drink") },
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
                    DrinkTypes.forEach { type ->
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
                Icon(Icons.Default.AddAPhoto, "Add Photo")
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
                        val drink = Drink(
                            title = title.trim(),
                            drinkType = drinkType,
                            pictureUri = pictureUri,
                            comment = comment.trim(),
                            country = country.trim(),
                            whereFrom = whereFrom.trim(),
                            rating = rating,
                        )
                        viewModel.insertDrink(drink) {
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
