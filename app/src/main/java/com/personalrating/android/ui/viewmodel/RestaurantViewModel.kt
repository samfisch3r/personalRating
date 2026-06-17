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

    init {
        val database = AppDatabase.getDatabase(application)
        repository = RestaurantRepository(database.restaurantDao())

        restaurants = repository.getAllRestaurantsWithRatings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    fun loadRestaurant(restaurantId: Long) {
        viewModelScope.launch {
            repository.getRestaurantWithRatings(restaurantId)
                .collect { _selectedRestaurant.value = it }
        }
    }

    fun loadRating(restaurantId: Long, ratingId: Long) {
        viewModelScope.launch {
            repository.getRestaurantWithRatings(restaurantId)
                .collect { restaurantWithRatings ->
                    _selectedRating.value = restaurantWithRatings?.ratings?.find { it.id == ratingId }
                }
        }
    }

    fun insertRestaurant(restaurant: Restaurant, onSuccess: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.insertRestaurant(restaurant)
            onSuccess(id)
        }
    }

    fun updateRestaurant(restaurant: Restaurant, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertRestaurant(restaurant)
            onSuccess()
        }
    }

    fun insertRating(rating: RestaurantRating, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertRating(rating)
            onSuccess()
        }
    }

    fun updateRating(rating: RestaurantRating, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertRating(rating)
            onSuccess()
        }
    }

    fun deleteRestaurant(restaurant: Restaurant) {
        viewModelScope.launch {
            // Delete all associated rating images
            _selectedRestaurant.value?.ratings?.forEach { rating ->
                ImageHelper.deleteImageFromInternalStorage(getApplication(), rating.pictureUri)
            }
            repository.deleteRestaurant(restaurant)
        }
    }

    fun deleteRating(rating: RestaurantRating) {
        viewModelScope.launch {
            // Delete associated image from internal storage
            ImageHelper.deleteImageFromInternalStorage(getApplication(), rating.pictureUri)
            repository.deleteRating(rating)
        }
    }
}
