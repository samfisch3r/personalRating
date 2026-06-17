package com.personalrating.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalrating.android.ui.navigation.Screen
import com.personalrating.android.ui.screen.*
import com.personalrating.android.ui.theme.PersonalRatingTheme
import com.personalrating.android.ui.viewmodel.DishViewModel
import com.personalrating.android.ui.viewmodel.DrinkViewModel
import com.personalrating.android.ui.viewmodel.RestaurantViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PersonalRatingTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PersonalRatingApp()
                }
            }
        }
    }
}

@Composable
fun PersonalRatingApp() {
    val navController = rememberNavController()

    // Share ViewModels across the navigation graph
    val restaurantViewModel: RestaurantViewModel = viewModel()
    val dishViewModel: DishViewModel = viewModel()
    val drinkViewModel: DrinkViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onCategoryClick = { route ->
                    navController.navigate(route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        // Restaurant screens
        composable(Screen.RestaurantList.route) {
            RestaurantListScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddClick = { navController.navigate(Screen.AddRestaurant.route) },
                onRestaurantClick = { restaurantId ->
                    navController.navigate(Screen.RestaurantDetail.createRoute(restaurantId))
                },
                viewModel = restaurantViewModel
            )
        }

        composable(Screen.AddRestaurant.route) { backStackEntry ->
            val selectedAddress = backStackEntry.savedStateHandle.get<String>("selected_address")
            val selectedLat = backStackEntry.savedStateHandle.get<Double>("selected_lat")
            val selectedLng = backStackEntry.savedStateHandle.get<Double>("selected_lng")

            AddRestaurantScreen(
                onNavigateBack = { navController.popBackStack() },
                onPickLocation = { lat, lng ->
                    navController.navigate(Screen.LocationPicker.createRoute(lat, lng))
                },
                selectedAddress = selectedAddress,
                selectedLat = selectedLat,
                selectedLng = selectedLng,
                viewModel = restaurantViewModel
            )
        }

        composable(
            route = Screen.EditRestaurant.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType })
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            val selectedAddress = backStackEntry.savedStateHandle.get<String>("selected_address")
            val selectedLat = backStackEntry.savedStateHandle.get<Double>("selected_lat")
            val selectedLng = backStackEntry.savedStateHandle.get<Double>("selected_lng")

            EditRestaurantScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                onPickLocation = { lat, lng ->
                    navController.navigate(Screen.LocationPicker.createRoute(lat, lng))
                },
                selectedAddress = selectedAddress,
                selectedLat = selectedLat,
                selectedLng = selectedLng,
                viewModel = restaurantViewModel
            )
        }

        composable(
            route = Screen.RestaurantDetail.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType })
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            RestaurantDetailScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                onAddRating = { id ->
                    navController.navigate(Screen.AddRestaurantRating.createRoute(id))
                },
                onEditRating = { restId, ratingId ->
                    navController.navigate(Screen.EditRestaurantRating.createRoute(restId, ratingId))
                },
                viewModel = restaurantViewModel
            )
        }

        composable(
            route = Screen.AddRestaurantRating.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType })
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            AddRestaurantRatingScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = restaurantViewModel
            )
        }

        composable(
            route = Screen.EditRestaurantRating.route,
            arguments = listOf(
                navArgument("restaurantId") { type = NavType.LongType },
                navArgument("ratingId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            val ratingId = backStackEntry.arguments?.getLong("ratingId") ?: 0L
            EditRestaurantRatingScreen(
                restaurantId = restaurantId,
                ratingId = ratingId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = restaurantViewModel
            )
        }

        composable(
            route = Screen.LocationPicker.route,
            arguments = listOf(
                navArgument("lat") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("lng") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val latStr = backStackEntry.arguments?.getString("lat")
            val lngStr = backStackEntry.arguments?.getString("lng")
            val lat = latStr?.toDoubleOrNull()
            val lng = lngStr?.toDoubleOrNull()

            LocationPickerScreen(
                initialLat = lat,
                initialLng = lng,
                onLocationSelected = { address, selectedLat, selectedLng ->
                    // Save the result and navigate back
                    navController.previousBackStackEntry?.savedStateHandle?.apply {
                        set("selected_address", address)
                        set("selected_lat", selectedLat)
                        set("selected_lng", selectedLng)
                    }
                    navController.popBackStack()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Dish screens
        composable(Screen.DishList.route) {
            DishListScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddClick = { navController.navigate(Screen.AddDish.route) },
                onEditClick = { dishId ->
                    navController.navigate(Screen.EditDish.createRoute(dishId))
                },
                viewModel = dishViewModel
            )
        }

        composable(Screen.AddDish.route) {
            AddDishScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = dishViewModel
            )
        }

        composable(
            route = Screen.EditDish.route,
            arguments = listOf(navArgument("dishId") { type = NavType.LongType })
        ) { backStackEntry ->
            val dishId = backStackEntry.arguments?.getLong("dishId") ?: 0L
            EditDishScreen(
                dishId = dishId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = dishViewModel
            )
        }

        // Drink screens
        composable(Screen.DrinkList.route) {
            DrinkListScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddClick = { navController.navigate(Screen.AddDrink.route) },
                onEditClick = { drinkId ->
                    navController.navigate(Screen.EditDrink.createRoute(drinkId))
                },
                viewModel = drinkViewModel
            )
        }

        composable(Screen.AddDrink.route) {
            AddDrinkScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = drinkViewModel
            )
        }

        composable(
            route = Screen.EditDrink.route,
            arguments = listOf(navArgument("drinkId") { type = NavType.LongType })
        ) { backStackEntry ->
            val drinkId = backStackEntry.arguments?.getLong("drinkId") ?: 0L
            EditDrinkScreen(
                drinkId = drinkId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = drinkViewModel
            )
        }

        // Settings screen
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
