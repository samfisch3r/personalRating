package com.personalrating.android.data.dao

import androidx.room.*
import com.personalrating.android.data.entity.Dish
import kotlinx.coroutines.flow.Flow

@Dao
interface DishDao {
    @Query("SELECT * FROM dishes ORDER BY date DESC")
    fun getAllDishes(): Flow<List<Dish>>

    @Query("SELECT * FROM dishes WHERE id = :dishId")
    fun getDish(dishId: Long): Flow<Dish?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDish(dish: Dish): Long

    @Delete
    suspend fun deleteDish(dish: Dish)

    @Query("SELECT * FROM dishes WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%' ORDER BY date DESC")
    fun searchDishes(query: String): Flow<List<Dish>>
}
