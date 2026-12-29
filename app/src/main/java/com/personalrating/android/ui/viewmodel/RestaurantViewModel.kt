package com.personalrating.android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.data.database.AppDatabase
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.data.model.RestaurantWithRatings
import com.personalrating.android.data.repository.RestaurantRepository
import com.personalrating.android.util.ImageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RestaurantViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RestaurantRepository

    val restaurants: StateFlow<List<RestaurantWithRatings>>

    private val _selectedRestaurant = MutableStateFlow<RestaurantWithRatings?>(null)
    val selectedRestaurant: StateFlow<RestaurantWithRatings?> = _selectedRestaurant.asStateFlow()

    private val _selectedRating = MutableStateFlow<RestaurantRating?>(null)
    val selectedRating: StateFlow<RestaurantRating?> = _selectedRating.asStateFlow()

    private var loadedRestaurantId: Long? = null
    private var loadRestaurantJob: Job? = null

    private var loadedRatingKey: Pair<Long, Long>? = null
    private var loadRatingJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = RestaurantRepository(database.restaurantDao())

        restaurants = repository.getAllRestaurantsWithRatings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )
    }

    fun loadRestaurant(restaurantId: Long) {
        if (loadedRestaurantId == restaurantId && loadRestaurantJob?.isActive == true) return
        loadRestaurantJob?.cancel()
        loadedRestaurantId = restaurantId
        _selectedRestaurant.value = null
        loadRestaurantJob = viewModelScope.launch {
            repository.getRestaurantWithRatings(restaurantId)
                .collect { _selectedRestaurant.value = it }
        }
    }

    fun loadRating(restaurantId: Long, ratingId: Long) {
        val key = restaurantId to ratingId
        if (loadedRatingKey == key && loadRatingJob?.isActive == true) return
        loadRatingJob?.cancel()
        loadedRatingKey = key
        _selectedRating.value = null
        loadRatingJob = viewModelScope.launch {
            repository.getRestaurantWithRatings(restaurantId)
                .collect { restaurantWithRatings ->
                    _selectedRating.value = restaurantWithRatings?.ratings?.find { it.id == ratingId }
                }
        }
    }

    fun insertRestaurantWithRating(
        restaurant: Restaurant,
        pictureUri: String?,
        comment: String,
        rating: Float,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val restaurantId = repository.insertRestaurant(restaurant)
            val initialRating = RestaurantRating(
                restaurantId = restaurantId,
                pictureUri = pictureUri,
                comment = comment,
                rating = rating,
            )
            repository.insertRating(initialRating)
            onSuccess()
        }
    }

    fun updateRestaurant(restaurant: Restaurant, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateRestaurant(restaurant)
            onSuccess()
        }
    }

    fun insertRating(rating: RestaurantRating, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertRating(rating)
            onSuccess()
        }
    }

    fun updateRating(
        rating: RestaurantRating,
        removedImageUri: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateRating(rating)
            ImageHelper.deleteImageFromInternalStorage(getApplication(), removedImageUri)
            onSuccess()
        }
    }

    fun deleteRestaurant(restaurant: Restaurant, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val ratings = repository.getRatingsForRestaurant(restaurant.id)
            ratings.forEach { rating ->
                ImageHelper.deleteImageFromInternalStorage(getApplication(), rating.pictureUri)
            }
            repository.deleteRestaurant(restaurant)
            onSuccess()
        }
    }

    fun deleteRating(rating: RestaurantRating, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ImageHelper.deleteImageFromInternalStorage(getApplication(), rating.pictureUri)
            repository.deleteRating(rating)
            onSuccess()
        }
    }
}
