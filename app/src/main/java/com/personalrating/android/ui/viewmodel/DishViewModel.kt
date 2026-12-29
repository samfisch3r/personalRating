package com.personalrating.android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.data.database.AppDatabase
import com.personalrating.android.data.entity.Dish
import com.personalrating.android.data.repository.DishRepository
import com.personalrating.android.util.ImageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DishViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DishRepository

    val dishes: StateFlow<List<Dish>>

    private val _selectedDish = MutableStateFlow<Dish?>(null)
    val selectedDish: StateFlow<Dish?> = _selectedDish.asStateFlow()

    private var loadedDishId: Long? = null
    private var loadDishJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DishRepository(database.dishDao())

        dishes = repository.getAllDishes()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )
    }

    fun loadDish(dishId: Long) {
        if (loadedDishId == dishId && loadDishJob?.isActive == true) return
        loadDishJob?.cancel()
        loadedDishId = dishId
        _selectedDish.value = null
        loadDishJob = viewModelScope.launch {
            repository.getDish(dishId).collect { _selectedDish.value = it }
        }
    }

    fun insertDish(dish: Dish, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertDish(dish)
            onSuccess()
        }
    }

    fun updateDish(
        dish: Dish,
        removedImageUris: Collection<String> = emptyList(),
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateDish(dish)
            ImageHelper.deleteImageUrisFromInternalStorage(getApplication(), removedImageUris)
            onSuccess()
        }
    }

    fun deleteDish(dish: Dish, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ImageHelper.deleteImagesFromInternalStorage(getApplication(), dish.pictureUris)
            repository.deleteDish(dish)
            onSuccess()
        }
    }
}
