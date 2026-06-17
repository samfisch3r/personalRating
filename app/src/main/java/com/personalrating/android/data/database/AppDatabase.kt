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
        Drink::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun restaurantDao(): RestaurantDao
    abstract fun dishDao(): DishDao
    abstract fun drinkDao(): DrinkDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_rating_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
