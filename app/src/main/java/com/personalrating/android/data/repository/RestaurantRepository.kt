package com.personalrating.android.data.repository

import com.personalrating.android.data.dao.RestaurantDao
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.data.model.RestaurantWithRatings
import kotlinx.coroutines.flow.Flow

class RestaurantRepository(private val restaurantDao: RestaurantDao) {

    fun getAllRestaurantsWithRatings(): Flow<List<RestaurantWithRatings>> =
        restaurantDao.getAllRestaurantsWithRatings()

    fun getRestaurantWithRatings(restaurantId: Long): Flow<RestaurantWithRatings?> =
        restaurantDao.getRestaurantWithRatings(restaurantId)

    suspend fun insertRestaurant(restaurant: Restaurant): Long =
        restaurantDao.insertRestaurant(restaurant)

    suspend fun insertRating(rating: RestaurantRating): Long =
        restaurantDao.insertRating(rating)

    suspend fun deleteRestaurant(restaurant: Restaurant) =
        restaurantDao.deleteRestaurant(restaurant)

    suspend fun deleteRating(rating: RestaurantRating) =
        restaurantDao.deleteRating(rating)

    fun searchRestaurants(query: String): Flow<List<Restaurant>> =
        restaurantDao.searchRestaurants(query)
}
