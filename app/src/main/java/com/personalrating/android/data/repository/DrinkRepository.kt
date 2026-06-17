package com.personalrating.android.data.repository

import com.personalrating.android.data.dao.DrinkDao
import com.personalrating.android.data.entity.Drink
import kotlinx.coroutines.flow.Flow

class DrinkRepository(private val drinkDao: DrinkDao) {

    fun getAllDrinks(): Flow<List<Drink>> = drinkDao.getAllDrinks()

    fun getDrink(drinkId: Long): Flow<Drink?> = drinkDao.getDrink(drinkId)

    suspend fun insertDrink(drink: Drink): Long = drinkDao.insertDrink(drink)

    suspend fun deleteDrink(drink: Drink) = drinkDao.deleteDrink(drink)

    fun searchDrinks(query: String): Flow<List<Drink>> = drinkDao.searchDrinks(query)
}
