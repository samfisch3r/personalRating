package com.personalrating.android.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalrating.android.data.entity.Drink
import kotlinx.coroutines.flow.Flow

@Dao
interface DrinkDao {
    @Query("SELECT * FROM drinks ORDER BY date DESC")
    fun getAllDrinks(): Flow<List<Drink>>

    @Query("SELECT * FROM drinks ORDER BY date DESC")
    suspend fun getAllDrinksOnce(): List<Drink>

    @Query("SELECT * FROM drinks WHERE id = :drinkId")
    fun getDrink(drinkId: Long): Flow<Drink?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrink(drink: Drink): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrinks(drinks: List<Drink>)

    @Update
    suspend fun updateDrink(drink: Drink)

    @Delete
    suspend fun deleteDrink(drink: Drink)

    @Query("DELETE FROM drinks")
    suspend fun deleteAllDrinks()
}
