package com.personalrating.android.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.personalrating.android.data.dao.DishDao
import com.personalrating.android.data.dao.DrinkDao
import com.personalrating.android.data.dao.RestaurantDao
import com.personalrating.android.data.entity.Dish
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating

@Database(
    entities = [
        Restaurant::class,
        RestaurantRating::class,
        Dish::class,
        Drink::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun restaurantDao(): RestaurantDao
    abstract fun dishDao(): DishDao
    abstract fun drinkDao(): DrinkDao

    companion object {
        const val DATABASE_NAME = "personal_rating_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                )
                    // Only allow destructive fallback from legacy pre-v3 schemas;
                    // future schema bumps (v4+) require explicit Room Migrations.
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
