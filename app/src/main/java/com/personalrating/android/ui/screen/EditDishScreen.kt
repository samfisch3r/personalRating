package com.personalrating.android.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.ui.viewmodel.DishViewModel
import com.personalrating.android.util.ImageHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDishScreen(
    dishId: Long,
    onNavigateBack: () -> Unit,
    viewModel: DishViewModel = viewModel()
) {
    LaunchedEffect(dishId) {
        viewModel.loadDish(dishId)
    }

    val selectedDish by viewModel.selectedDish.collectAsState()

    var title by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var rating by remember { mutableFloatStateOf(5f) }
    var pictureUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedDish) {
        selectedDish?.let { dish ->
            title = dish.title
            comment = dish.comment
            rating = dish.rating
            pictureUris = dish.pictureUris.split(",").mapNotNull {
                if (it.isNotBlank()) Uri.parse(it.trim()) else null
            }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        // Copy images to internal storage
        val copiedUris = uris.mapNotNull { uri ->
            ImageHelper.copyImageToInternalStorage(context, uri)
        }
        pictureUris = pictureUris + copiedUris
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
                            viewModel.deleteDish(dish)
                            showDeleteDialog = false
                            onNavigateBack()
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Dish") },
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
                label = { Text("Dish Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional - describe this dish") },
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
                Icon(Icons.Default.AddAPhoto, "Add Photos")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Photos")
            }

            if (pictureUris.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(pictureUris) { uri ->
                        Box {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Dish Photo",
                                modifier = Modifier
                                    .size(120.dp),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = {
                                    // Delete image from internal storage
                                    ImageHelper.deleteImageFromInternalStorage(context, uri.toString())
                                    pictureUris = pictureUris - uri
                                },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && pictureUris.isNotEmpty()) {
                        selectedDish?.let { dish ->
                            val updatedDish = dish.copy(
                                title = title,
                                pictureUris = pictureUris.joinToString(",") { it.toString() },
                                comment = comment,
                                rating = rating
                            )
                            viewModel.updateDish(updatedDish) {
                                onNavigateBack()
                            }
                        }
                    }
                },
                enabled = title.isNotBlank() && pictureUris.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }

            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Dish")
            }
        }
    }
}
