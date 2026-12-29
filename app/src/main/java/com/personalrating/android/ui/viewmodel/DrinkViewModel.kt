package com.personalrating.android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.data.database.AppDatabase
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.data.repository.DrinkRepository
import com.personalrating.android.util.ImageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DrinkViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DrinkRepository

    val drinks: StateFlow<List<Drink>>

    private val _selectedDrink = MutableStateFlow<Drink?>(null)
    val selectedDrink: StateFlow<Drink?> = _selectedDrink.asStateFlow()

    private var loadedDrinkId: Long? = null
    private var loadDrinkJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DrinkRepository(database.drinkDao())

        drinks = repository.getAllDrinks()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )
    }

    fun loadDrink(drinkId: Long) {
        if (loadedDrinkId == drinkId && loadDrinkJob?.isActive == true) return
        loadDrinkJob?.cancel()
        loadedDrinkId = drinkId
        _selectedDrink.value = null
        loadDrinkJob = viewModelScope.launch {
            repository.getDrink(drinkId).collect { _selectedDrink.value = it }
        }
    }

    fun insertDrink(drink: Drink, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertDrink(drink)
            onSuccess()
        }
    }

    fun updateDrink(
        drink: Drink,
        removedImageUri: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateDrink(drink)
            ImageHelper.deleteImageFromInternalStorage(getApplication(), removedImageUri)
            onSuccess()
        }
    }

    fun deleteDrink(drink: Drink, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ImageHelper.deleteImageFromInternalStorage(getApplication(), drink.pictureUri)
            repository.deleteDrink(drink)
            onSuccess()
        }
    }
}
