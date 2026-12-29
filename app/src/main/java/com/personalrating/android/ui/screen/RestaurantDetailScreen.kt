package com.personalrating.android.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.ui.components.PreviewableImage
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RestaurantDetailScreen(
    restaurantId: Long,
    onNavigateBack: () -> Unit,
    onEditRestaurant: (Long) -> Unit,
    onAddRating: (Long) -> Unit,
    onEditRating: (restaurantId: Long, ratingId: Long) -> Unit,
    viewModel: RestaurantViewModel = viewModel(),
) {
    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    val restaurantWithRatings by viewModel.selectedRestaurant.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun openInMaps(location: String, latitude: Double?, longitude: Double?) {
        val uri = if (latitude != null && longitude != null) {
            "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(location)})".toUri()
        } else {
            "geo:0,0?q=${Uri.encode(location)}".toUri()
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No maps app available to open this location", Toast.LENGTH_SHORT).show()
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Restaurant") },
            text = {
                Text("Are you sure you want to delete this restaurant and all of its visits? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        restaurantWithRatings?.restaurant?.let { restaurant ->
                            showDeleteDialog = false
                            viewModel.deleteRestaurant(restaurant) {
                                onNavigateBack()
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
                title = { Text(restaurantWithRatings?.restaurant?.title ?: "Restaurant") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (restaurantWithRatings != null) {
                        IconButton(onClick = { onEditRestaurant(restaurantId) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Restaurant")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Restaurant")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAddRating(restaurantId) }) {
                Icon(Icons.Default.Add, "Add Rating")
            }
        },
    ) { paddingValues ->
        restaurantWithRatings?.let { data ->
            val sortedRatings = remember(data.ratings) {
                data.ratings.sortedByDescending { it.date }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "header") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.clickable {
                                    openInMaps(
                                        data.restaurant.location,
                                        data.restaurant.latitude,
                                        data.restaurant.longitude,
                                    )
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = "Location",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = data.restaurant.location,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.Underline,
                                )
                            }

                            if (data.ratings.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val avgRating = data.ratings.map { it.rating }.average()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Average Rating",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Average: ${"%.1f".format(Locale.US, avgRating)}",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "visits_title") {
                    Text(
                        text = "Visits (${data.ratings.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                items(
                    items = sortedRatings,
                    key = { it.id },
                ) { rating ->
                    RatingCard(
                        rating = rating,
                        onEditClick = { onEditRating(restaurantId, rating.id) },
                    )
                }
            }
        } ?: Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
fun RatingCard(
    rating: RestaurantRating,
    onEditClick: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = dateFormat.format(Date(rating.date)),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (rating.comment.isNotBlank()) {
                    Text(
                        text = rating.comment,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                rating.pictureUri?.let { uri ->
                    PreviewableImage(
                        imageUri = uri,
                        contentDescription = "Rating Photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = rating.rating.toInt().toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Rating",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
