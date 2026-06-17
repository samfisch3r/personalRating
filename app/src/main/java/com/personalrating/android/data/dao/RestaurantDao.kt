package com.personalrating.android.data.dao

import androidx.room.*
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
    @Query("SELECT * FROM restaurants WHERE id = :restaurantId")
    fun getRestaurantWithRatings(restaurantId: Long): Flow<RestaurantWithRatings?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestaurant(restaurant: Restaurant): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRating(rating: RestaurantRating): Long

    @Delete
    suspend fun deleteRestaurant(restaurant: Restaurant)

    @Delete
    suspend fun deleteRating(rating: RestaurantRating)

    @Query("SELECT * FROM restaurants WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%' ORDER BY createdAt DESC")
    fun searchRestaurants(query: String): Flow<List<Restaurant>>
}
