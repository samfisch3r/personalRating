package com.personalrating.android.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTest {

    @Test
    fun createRoutes_produceExpectedPaths() {
        assertEquals("restaurant_detail/42", Screen.RestaurantDetail.createRoute(42L))
        assertEquals("edit_restaurant/7", Screen.EditRestaurant.createRoute(7L))
        assertEquals("add_restaurant_rating/9", Screen.AddRestaurantRating.createRoute(9L))
        assertEquals("edit_restaurant_rating/9/15", Screen.EditRestaurantRating.createRoute(9L, 15L))
        assertEquals("edit_dish/3", Screen.EditDish.createRoute(3L))
        assertEquals("edit_drink/5", Screen.EditDrink.createRoute(5L))
    }

    @Test
    fun locationPickerRoute_handlesOptionalCoordinates() {
        assertEquals("location_picker", Screen.LocationPicker.createRoute())
        assertEquals("location_picker", Screen.LocationPicker.createRoute(lat = 47.3, lng = null))
        assertEquals(
            "location_picker?lat=47.3769&lng=8.5417",
            Screen.LocationPicker.createRoute(47.3769, 8.5417),
        )
    }
}
