package com.personalrating.android.data.repository

import com.personalrating.android.data.dao.DishDao
import com.personalrating.android.data.dao.DrinkDao
import com.personalrating.android.data.dao.RestaurantDao
import com.personalrating.android.data.entity.Dish
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import com.personalrating.android.data.model.RestaurantWithRatings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryTest {

    @Test
    fun restaurantRepository_updateCallsUpdateNotInsert_preservingCascadeChildren() = runTest {
        val fakeDao = FakeRestaurantDao()
        val repository = RestaurantRepository(fakeDao)

        val restaurant = Restaurant(id = 1L, title = "Old Name", location = "Old Addr")
        val rating = RestaurantRating(id = 10L, restaurantId = 1L, comment = "Great", rating = 9f)
        repository.insertRestaurant(restaurant)
        repository.insertRating(rating)

        repository.updateRestaurant(restaurant.copy(title = "New Name"))

        assertEquals(1, fakeDao.updateRestaurantCalls)
        assertEquals(1, fakeDao.insertRestaurantCalls)
        assertEquals(listOf(rating), repository.getRatingsForRestaurant(1L))
    }

    @Test
    fun dishRepository_updateDelegatesToDaoUpdate() = runTest {
        val fakeDao = FakeDishDao()
        val repository = DishRepository(fakeDao)
        val dish = Dish(id = 1L, title = "Pasta", pictureUris = "file:///a.jpg", comment = "", rating = 8f)

        repository.updateDish(dish)
        assertTrue(fakeDao.updatedDishes.contains(dish))
    }

    @Test
    fun drinkRepository_updateDelegatesToDaoUpdate() = runTest {
        val fakeDao = FakeDrinkDao()
        val repository = DrinkRepository(fakeDao)
        val drink = Drink(id = 1L, title = "Merlot", whereFrom = "Shop", rating = 8f)

        repository.updateDrink(drink)
        assertTrue(fakeDao.updatedDrinks.contains(drink))
    }

    private class FakeRestaurantDao : RestaurantDao {
        var insertRestaurantCalls = 0
        var updateRestaurantCalls = 0
        private val restaurants = mutableMapOf<Long, Restaurant>()
        private val ratings = mutableListOf<RestaurantRating>()

        override fun getAllRestaurantsWithRatings(): Flow<List<RestaurantWithRatings>> = flowOf(emptyList())
        override suspend fun getAllRestaurantsWithRatingsOnce(): List<RestaurantWithRatings> = emptyList()
        override fun getRestaurantWithRatings(restaurantId: Long): Flow<RestaurantWithRatings?> = flowOf(null)
        override suspend fun getRatingsForRestaurant(restaurantId: Long): List<RestaurantRating> =
            ratings.filter { it.restaurantId == restaurantId }

        override suspend fun insertRestaurant(restaurant: Restaurant): Long {
            insertRestaurantCalls++
            // Simulate SQLite REPLACE deleting cascaded ratings
            ratings.removeAll { it.restaurantId == restaurant.id }
            restaurants[restaurant.id] = restaurant
            return restaurant.id
        }

        override suspend fun insertRestaurants(restaurants: List<Restaurant>) {
            restaurants.forEach { this.restaurants[it.id] = it }
        }

        override suspend fun updateRestaurant(restaurant: Restaurant) {
            updateRestaurantCalls++
            restaurants[restaurant.id] = restaurant
        }

        override suspend fun insertRating(rating: RestaurantRating): Long {
            ratings.add(rating)
            return rating.id
        }

        override suspend fun insertRatings(ratings: List<RestaurantRating>) {
            this.ratings.addAll(ratings)
        }

        override suspend fun updateRating(rating: RestaurantRating) {
            ratings.removeAll { it.id == rating.id }
            ratings.add(rating)
        }

        override suspend fun deleteRestaurant(restaurant: Restaurant) {
            restaurants.remove(restaurant.id)
            ratings.removeAll { it.restaurantId == restaurant.id }
        }

        override suspend fun deleteRating(rating: RestaurantRating) {
            ratings.remove(rating)
        }

        override suspend fun deleteAllRestaurants() {
            restaurants.clear()
            ratings.clear()
        }
    }

    private class FakeDishDao : DishDao {
        val updatedDishes = mutableListOf<Dish>()
        override fun getAllDishes(): Flow<List<Dish>> = flowOf(emptyList())
        override suspend fun getAllDishesOnce(): List<Dish> = emptyList()
        override fun getDish(dishId: Long): Flow<Dish?> = flowOf(null)
        override suspend fun insertDish(dish: Dish): Long = dish.id
        override suspend fun insertDishes(dishes: List<Dish>) = Unit
        override suspend fun updateDish(dish: Dish) {
            updatedDishes.add(dish)
        }
        override suspend fun deleteDish(dish: Dish) = Unit
        override suspend fun deleteAllDishes() = Unit
    }

    private class FakeDrinkDao : DrinkDao {
        val updatedDrinks = mutableListOf<Drink>()
        override fun getAllDrinks(): Flow<List<Drink>> = flowOf(emptyList())
        override suspend fun getAllDrinksOnce(): List<Drink> = emptyList()
        override fun getDrink(drinkId: Long): Flow<Drink?> = flowOf(null)
        override suspend fun insertDrink(drink: Drink): Long = drink.id
        override suspend fun insertDrinks(drinks: List<Drink>) = Unit
        override suspend fun updateDrink(drink: Drink) {
            updatedDrinks.add(drink)
        }
        override suspend fun deleteDrink(drink: Drink) = Unit
        override suspend fun deleteAllDrinks() = Unit
    }
}
