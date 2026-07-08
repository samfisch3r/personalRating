package com.personalrating.android.data.dao

import androidx.room.*
import com.personalrating.android.data.entity.Drink
import kotlinx.coroutines.flow.Flow

@Dao
interface DrinkDao {
    @Query("SELECT * FROM drinks ORDER BY date DESC")
    fun getAllDrinks(): Flow<List<Drink>>

    @Query("SELECT * FROM drinks WHERE id = :drinkId")
    fun getDrink(drinkId: Long): Flow<Drink?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrink(drink: Drink): Long

    @Delete
    suspend fun deleteDrink(drink: Drink)

    @Query("SELECT * FROM drinks WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%' OR LOWER(country) LIKE '%' || LOWER(:query) || '%' OR LOWER(whereFrom) LIKE '%' || LOWER(:query) || '%' ORDER BY date DESC")
    fun searchDrinks(query: String): Flow<List<Drink>>
}
