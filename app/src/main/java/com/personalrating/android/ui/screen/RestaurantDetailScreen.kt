package com.personalrating.android.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.ui.viewmodel.RestaurantViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    restaurantId: Long,
    onNavigateBack: () -> Unit,
    onAddRating: (Long) -> Unit,
    onEditRating: (restaurantId: Long, ratingId: Long) -> Unit,
    viewModel: RestaurantViewModel = viewModel()
) {
    LaunchedEffect(restaurantId) {
        viewModel.loadRestaurant(restaurantId)
    }

    val restaurantWithRatings by viewModel.selectedRestaurant.collectAsState()
    val context = LocalContext.current

    // Function to open location in maps
    fun openInMaps(location: String, latitude: Double?, longitude: Double?) {
        val uri = if (latitude != null && longitude != null) {
            // Use coordinates if available
            "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(location)})".toUri()
        } else {
            // Fall back to address search
            "geo:0,0?q=${Uri.encode(location)}".toUri()
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAddRating(restaurantId) }) {
                Icon(Icons.Default.Add, "Add Rating")
            }
        }
    ) { paddingValues ->
        restaurantWithRatings?.let { data ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        openInMaps(
                                            data.restaurant.location,
                                            data.restaurant.latitude,
                                            data.restaurant.longitude
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = "Location",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = data.restaurant.location,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.Underline
                                )
                            }

                            if (data.ratings.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val avgRating = data.ratings.map { it.rating }.average()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Average Rating",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Average: ${"%.1f".format(Locale.US, avgRating)}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Visits (${data.ratings.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(data.ratings.sortedByDescending { it.date }) { rating ->
                    RatingCard(
                        rating = rating,
                        onEditClick = { onEditRating(restaurantId, rating.id) }
                    )
                }
            }
        } ?: Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
fun RatingCard(
    rating: RestaurantRating,
    onEditClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    var showImagePreview by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Left side: Date, Comment, and optional image
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = dateFormat.format(Date(rating.date)),
                    style = MaterialTheme.typography.titleSmall
                )
                if (rating.comment.isNotBlank()) {
                    Text(
                        text = rating.comment,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                rating.pictureUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Rating Photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clickable { showImagePreview = true },
                        contentScale = ContentScale.Crop
                    )

                    if (showImagePreview) {
                        com.personalrating.android.ui.components.ImagePreviewDialog(
                            imageUri = uri,
                            onDismiss = { showImagePreview = false }
                        )
                    }
                }
            }

            // Right side: Rating and Edit button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${rating.rating.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Rating",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
