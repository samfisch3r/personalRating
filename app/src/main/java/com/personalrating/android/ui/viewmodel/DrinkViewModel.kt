package com.personalrating.android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.data.database.AppDatabase
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.data.repository.DrinkRepository
import com.personalrating.android.util.ImageHelper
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

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DrinkRepository(database.drinkDao())

        drinks = repository.getAllDrinks()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    fun loadDrink(drinkId: Long) {
        viewModelScope.launch {
            repository.getDrink(drinkId).collect { _selectedDrink.value = it }
        }
    }

    fun insertDrink(drink: Drink, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertDrink(drink)
            onSuccess()
        }
    }

    fun updateDrink(drink: Drink, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertDrink(drink)
            onSuccess()
        }
    }

    fun deleteDrink(drink: Drink) {
        viewModelScope.launch {
            // Delete associated image from internal storage
            ImageHelper.deleteImageFromInternalStorage(getApplication(), drink.pictureUri)
            repository.deleteDrink(drink)
        }
    }
}
