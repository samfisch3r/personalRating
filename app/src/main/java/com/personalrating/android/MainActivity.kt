package com.personalrating.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalrating.android.ui.navigation.Screen
import com.personalrating.android.ui.screen.AddDishScreen
import com.personalrating.android.ui.screen.AddDrinkScreen
import com.personalrating.android.ui.screen.AddRestaurantRatingScreen
import com.personalrating.android.ui.screen.AddRestaurantScreen
import com.personalrating.android.ui.screen.DishListScreen
import com.personalrating.android.ui.screen.DrinkListScreen
import com.personalrating.android.ui.screen.EditDishScreen
import com.personalrating.android.ui.screen.EditDrinkScreen
import com.personalrating.android.ui.screen.EditRestaurantRatingScreen
import com.personalrating.android.ui.screen.EditRestaurantScreen
import com.personalrating.android.ui.screen.HomeScreen
import com.personalrating.android.ui.screen.LocationPickerScreen
import com.personalrating.android.ui.screen.RestaurantDetailScreen
import com.personalrating.android.ui.screen.RestaurantListScreen
import com.personalrating.android.ui.screen.SettingsScreen
import com.personalrating.android.ui.theme.PersonalRatingTheme
import com.personalrating.android.ui.viewmodel.DishViewModel
import com.personalrating.android.ui.viewmodel.DrinkViewModel
import com.personalrating.android.ui.viewmodel.RestaurantViewModel

private const val KEY_SELECTED_ADDRESS = "selected_address"
private const val KEY_SELECTED_LAT = "selected_lat"
private const val KEY_SELECTED_LNG = "selected_lng"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PersonalRatingTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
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

    val restaurantViewModel: RestaurantViewModel = viewModel()
    val dishViewModel: DishViewModel = viewModel()
    val drinkViewModel: DrinkViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onCategoryClick = { route -> navController.navigate(route) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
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
                viewModel = restaurantViewModel,
            )
        }

        composable(Screen.AddRestaurant.route) { backStackEntry ->
            val savedStateHandle = backStackEntry.savedStateHandle
            val selectedAddress by savedStateHandle
                .getStateFlow<String?>(KEY_SELECTED_ADDRESS, null)
                .collectAsStateWithLifecycle()
            val selectedLat by savedStateHandle
                .getStateFlow<Double?>(KEY_SELECTED_LAT, null)
                .collectAsStateWithLifecycle()
            val selectedLng by savedStateHandle
                .getStateFlow<Double?>(KEY_SELECTED_LNG, null)
                .collectAsStateWithLifecycle()

            AddRestaurantScreen(
                onNavigateBack = { navController.popBackStack() },
                onPickLocation = { lat, lng ->
                    navController.navigate(Screen.LocationPicker.createRoute(lat, lng))
                },
                selectedAddress = selectedAddress,
                selectedLat = selectedLat,
                selectedLng = selectedLng,
                onLocationResultConsumed = {
                    savedStateHandle.remove<String>(KEY_SELECTED_ADDRESS)
                    savedStateHandle.remove<Double>(KEY_SELECTED_LAT)
                    savedStateHandle.remove<Double>(KEY_SELECTED_LNG)
                },
                viewModel = restaurantViewModel,
            )
        }

        composable(
            route = Screen.EditRestaurant.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            val savedStateHandle = backStackEntry.savedStateHandle
            val selectedAddress by savedStateHandle
                .getStateFlow<String?>(KEY_SELECTED_ADDRESS, null)
                .collectAsStateWithLifecycle()
            val selectedLat by savedStateHandle
                .getStateFlow<Double?>(KEY_SELECTED_LAT, null)
                .collectAsStateWithLifecycle()
            val selectedLng by savedStateHandle
                .getStateFlow<Double?>(KEY_SELECTED_LNG, null)
                .collectAsStateWithLifecycle()

            EditRestaurantScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                onDeleted = {
                    navController.popBackStack(Screen.RestaurantList.route, inclusive = false)
                },
                onPickLocation = { lat, lng ->
                    navController.navigate(Screen.LocationPicker.createRoute(lat, lng))
                },
                selectedAddress = selectedAddress,
                selectedLat = selectedLat,
                selectedLng = selectedLng,
                onLocationResultConsumed = {
                    savedStateHandle.remove<String>(KEY_SELECTED_ADDRESS)
                    savedStateHandle.remove<Double>(KEY_SELECTED_LAT)
                    savedStateHandle.remove<Double>(KEY_SELECTED_LNG)
                },
                viewModel = restaurantViewModel,
            )
        }

        composable(
            route = Screen.RestaurantDetail.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            RestaurantDetailScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                onEditRestaurant = { id ->
                    navController.navigate(Screen.EditRestaurant.createRoute(id))
                },
                onAddRating = { id ->
                    navController.navigate(Screen.AddRestaurantRating.createRoute(id))
                },
                onEditRating = { restId, ratingId ->
                    navController.navigate(Screen.EditRestaurantRating.createRoute(restId, ratingId))
                },
                viewModel = restaurantViewModel,
            )
        }

        composable(
            route = Screen.AddRestaurantRating.route,
            arguments = listOf(navArgument("restaurantId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            AddRestaurantRatingScreen(
                restaurantId = restaurantId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = restaurantViewModel,
            )
        }

        composable(
            route = Screen.EditRestaurantRating.route,
            arguments = listOf(
                navArgument("restaurantId") { type = NavType.LongType },
                navArgument("ratingId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getLong("restaurantId") ?: 0L
            val ratingId = backStackEntry.arguments?.getLong("ratingId") ?: 0L
            EditRestaurantRatingScreen(
                restaurantId = restaurantId,
                ratingId = ratingId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = restaurantViewModel,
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
                },
            ),
        ) { backStackEntry ->
            val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull()
            val lng = backStackEntry.arguments?.getString("lng")?.toDoubleOrNull()

            LocationPickerScreen(
                initialLat = lat,
                initialLng = lng,
                onLocationSelected = { address, selectedLat, selectedLng ->
                    navController.previousBackStackEntry?.savedStateHandle?.apply {
                        set(KEY_SELECTED_ADDRESS, address)
                        set(KEY_SELECTED_LAT, selectedLat)
                        set(KEY_SELECTED_LNG, selectedLng)
                    }
                    navController.popBackStack()
                },
                onNavigateBack = { navController.popBackStack() },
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
                viewModel = dishViewModel,
            )
        }

        composable(Screen.AddDish.route) {
            AddDishScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = dishViewModel,
            )
        }

        composable(
            route = Screen.EditDish.route,
            arguments = listOf(navArgument("dishId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val dishId = backStackEntry.arguments?.getLong("dishId") ?: 0L
            EditDishScreen(
                dishId = dishId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = dishViewModel,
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
                viewModel = drinkViewModel,
            )
        }

        composable(Screen.AddDrink.route) {
            AddDrinkScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = drinkViewModel,
            )
        }

        composable(
            route = Screen.EditDrink.route,
            arguments = listOf(navArgument("drinkId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val drinkId = backStackEntry.arguments?.getLong("drinkId") ?: 0L
            EditDrinkScreen(
                drinkId = drinkId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = drinkViewModel,
            )
        }

        // Settings screen
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}
