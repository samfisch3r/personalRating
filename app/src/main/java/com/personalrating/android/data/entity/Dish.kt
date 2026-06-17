package com.personalrating.android.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dishes")
data class Dish(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val pictureUris: String, // Comma-separated URIs
    val comment: String,
    val rating: Float, // 1-10
    val date: Long = System.currentTimeMillis()
)
