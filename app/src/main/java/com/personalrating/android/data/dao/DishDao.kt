package com.personalrating.android.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalrating.android.data.entity.Dish
import kotlinx.coroutines.flow.Flow

@Dao
interface DishDao {
    @Query("SELECT * FROM dishes ORDER BY date DESC")
    fun getAllDishes(): Flow<List<Dish>>

    @Query("SELECT * FROM dishes ORDER BY date DESC")
    suspend fun getAllDishesOnce(): List<Dish>

    @Query("SELECT * FROM dishes WHERE id = :dishId")
    fun getDish(dishId: Long): Flow<Dish?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDish(dish: Dish): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDishes(dishes: List<Dish>)

    @Update
    suspend fun updateDish(dish: Dish)

    @Delete
    suspend fun deleteDish(dish: Dish)

    @Query("DELETE FROM dishes")
    suspend fun deleteAllDishes()
}
