package com.personalrating.android.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.data.model.RestaurantWithRatings
import kotlinx.coroutines.flow.Flow

@Dao
interface RestaurantDao {
    @Transaction
    @Query("SELECT * FROM restaurants ORDER BY createdAt DESC")
    fun getAllRestaurantsWithRatings(): Flow<List<RestaurantWithRatings>>

    @Transaction
    @Query("SELECT * FROM restaurants ORDER BY createdAt DESC")
    suspend fun getAllRestaurantsWithRatingsOnce(): List<RestaurantWithRatings>

    @Transaction
    @Query("SELECT * FROM restaurants WHERE id = :restaurantId")
    fun getRestaurantWithRatings(restaurantId: Long): Flow<RestaurantWithRatings?>

    @Query("SELECT * FROM restaurant_ratings WHERE restaurantId = :restaurantId")
    suspend fun getRatingsForRestaurant(restaurantId: Long): List<RestaurantRating>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestaurant(restaurant: Restaurant): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestaurants(restaurants: List<Restaurant>)

    @Update
    suspend fun updateRestaurant(restaurant: Restaurant)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRating(rating: RestaurantRating): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRatings(ratings: List<RestaurantRating>)

    @Update
    suspend fun updateRating(rating: RestaurantRating)

    @Delete
    suspend fun deleteRestaurant(restaurant: Restaurant)

    @Delete
    suspend fun deleteRating(rating: RestaurantRating)

    @Query("DELETE FROM restaurants")
    suspend fun deleteAllRestaurants()
}
