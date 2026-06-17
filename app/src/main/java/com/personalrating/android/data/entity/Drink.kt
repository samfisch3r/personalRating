package com.personalrating.android.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "drinks")
data class Drink(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val drinkType: String = "Beer", // Wine, Beer, Cocktail
    val pictureUri: String? = null,
    val comment: String = "",
    val country: String = "",
    val whereFrom: String, // Store, bar, brewery, vineyard, etc.
    val rating: Float, // 1-10
    val date: Long = System.currentTimeMillis()
)
