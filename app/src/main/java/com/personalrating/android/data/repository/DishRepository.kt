package com.personalrating.android.data.repository

import com.personalrating.android.data.dao.DishDao
import com.personalrating.android.data.entity.Dish
import kotlinx.coroutines.flow.Flow

class DishRepository(private val dishDao: DishDao) {

    fun getAllDishes(): Flow<List<Dish>> = dishDao.getAllDishes()

    fun getDish(dishId: Long): Flow<Dish?> = dishDao.getDish(dishId)

    suspend fun insertDish(dish: Dish): Long = dishDao.insertDish(dish)

    suspend fun deleteDish(dish: Dish) = dishDao.deleteDish(dish)

    fun searchDishes(query: String): Flow<List<Dish>> = dishDao.searchDishes(query)
}
