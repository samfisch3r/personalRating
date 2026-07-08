package com.personalrating.android.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.ui.viewmodel.DrinkViewModel
import com.personalrating.android.util.ImageHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDrinkScreen(
    onNavigateBack: () -> Unit,
    viewModel: DrinkViewModel = viewModel()
) {
    var title by remember { mutableStateOf("") }
    var drinkType by remember { mutableStateOf("Beer") }
    var expanded by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var whereFrom by remember { mutableStateOf("") }
    var rating by remember { mutableFloatStateOf(5f) }
    var pictureUri by remember { mutableStateOf<Uri?>(null) }

    val drinkTypes = listOf("Wine", "Beer", "Cocktail")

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
                title = { Text("Add Drink") },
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
                label = { Text("Name *") },
                placeholder = { Text("e.g., Merlot 2020, Heineken, Mojito") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = drinkType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Type *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    drinkTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = {
                                drinkType = type
                                expanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Comment") },
                placeholder = { Text("Optional notes about this drink") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("Country") },
                placeholder = { Text("e.g., France, Germany, Mexico") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = whereFrom,
                onValueChange = { whereFrom = it },
                label = { Text("Where From *") },
                placeholder = { Text("e.g., Local store, Bar, Brewery") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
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
                    contentDescription = "Drink Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && whereFrom.isNotBlank()) {
                        val Drink = Drink(
                            title = title,
                            drinkType = drinkType,
                            pictureUri = pictureUri?.toString(),
                            comment = comment,
                            country = country,
                            whereFrom = whereFrom,
                            rating = rating
                        )
                        viewModel.insertDrink(Drink) {
                            onNavigateBack()
                        }
                    }
                },
                enabled = title.isNotBlank() && whereFrom.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}
