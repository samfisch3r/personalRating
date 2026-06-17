package com.personalrating.android.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object RestaurantList : Screen("restaurant_list")
    object RestaurantDetail : Screen("restaurant_detail/{restaurantId}") {
        fun createRoute(restaurantId: Long) = "restaurant_detail/$restaurantId"
    }
    object AddRestaurant : Screen("add_restaurant")
    object EditRestaurant : Screen("edit_restaurant/{restaurantId}") {
        fun createRoute(restaurantId: Long) = "edit_restaurant/$restaurantId"
    }
    object AddRestaurantRating : Screen("add_restaurant_rating/{restaurantId}") {
        fun createRoute(restaurantId: Long) = "add_restaurant_rating/$restaurantId"
    }
    object EditRestaurantRating : Screen("edit_restaurant_rating/{restaurantId}/{ratingId}") {
        fun createRoute(restaurantId: Long, ratingId: Long) = "edit_restaurant_rating/$restaurantId/$ratingId"
    }
    object LocationPicker : Screen("location_picker?lat={lat}&lng={lng}") {
        fun createRoute(lat: Double? = null, lng: Double? = null): String {
            return if (lat != null && lng != null) {
                "location_picker?lat=$lat&lng=$lng"
            } else {
                "location_picker"
            }
        }
    }
    object DishList : Screen("dish_list")
    object AddDish : Screen("add_dish")
    object EditDish : Screen("edit_dish/{dishId}") {
        fun createRoute(dishId: Long) = "edit_dish/$dishId"
    }
    object DrinkList : Screen("drink_list")
    object AddDrink : Screen("add_drink")
    object EditDrink : Screen("edit_drink/{drinkId}") {
        fun createRoute(drinkId: Long) = "edit_drink/$drinkId"
    }
    object Settings : Screen("settings")
}
