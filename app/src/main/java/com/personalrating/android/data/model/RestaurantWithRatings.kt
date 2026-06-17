package com.personalrating.android.data.model

import androidx.room.Embedded
import androidx.room.Relation
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating

data class RestaurantWithRatings(
    @Embedded val restaurant: Restaurant,
    @Relation(
        parentColumn = "id",
        entityColumn = "restaurantId"
    )
    val ratings: List<RestaurantRating>
)
