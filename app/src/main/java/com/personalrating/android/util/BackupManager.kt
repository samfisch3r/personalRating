package com.personalrating.android.util

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.room.withTransaction
import com.personalrating.android.data.database.AppDatabase
import com.personalrating.android.data.entity.Dish
import com.personalrating.android.data.entity.Drink
import com.personalrating.android.data.entity.Restaurant
import com.personalrating.android.data.entity.RestaurantRating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages storage inspection and JSON export/import backups via Storage Access Framework.
 * Android Auto Backup handles automatic cloud backups via data_extraction_rules.xml.
 */
object BackupManager {
    private const val TAG = "BackupManager"
    private const val BACKUP_PREFS = "backup_prefs"
    private const val LAST_EXPORT_KEY = "last_export_time"
    private const val BACKUP_SCHEMA_VERSION = 1

    data class BackupSummary(
        val restaurantCount: Int,
        val ratingCount: Int,
        val dishCount: Int,
        val drinkCount: Int,
    )

    data class StorageInfo(
        val databaseSize: Long,
        val imageCount: Int,
        val imageSize: Long,
        val preferencesSize: Long,
    ) {
        /** Size of data included in Android Auto Backup (database + shared preferences). */
        val autoBackupSize: Long
            get() = databaseSize + preferencesSize
    }

    /**
     * Collects on-device storage usage on an IO dispatcher, including Room WAL/SHM files.
     */
    suspend fun getStorageInfo(context: Context): StorageInfo = withContext(Dispatchers.IO) {
        try {
            val dbBasePath = context.getDatabasePath(AppDatabase.DATABASE_NAME).absolutePath
            val dbSize = sequenceOf(dbBasePath, "$dbBasePath-wal", "$dbBasePath-shm")
                .map { File(it) }
                .filter { it.exists() }
                .sumOf { it.length() }

            val imagesDir = File(context.filesDir, ImageHelper.IMAGES_DIR_NAME)
            val imageFiles = imagesDir.takeIf { it.exists() }?.listFiles().orEmpty()
            val imageCount = imageFiles.size
            val imageSize = imageFiles.sumOf { it.length() }

            val prefsDir = File(context.filesDir.parent, "shared_prefs")
            val prefsSize = prefsDir.takeIf { it.exists() }?.listFiles()?.sumOf { it.length() } ?: 0L

            StorageInfo(
                databaseSize = dbSize,
                imageCount = imageCount,
                imageSize = imageSize,
                preferencesSize = prefsSize,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating storage info", e)
            StorageInfo(0L, 0, 0L, 0L)
        }
    }

    suspend fun getLastExportTime(context: Context): String = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            val timestamp = prefs.getLong(LAST_EXPORT_KEY, 0L)
            if (timestamp == 0L) {
                "Never"
            } else {
                SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading last export time", e)
            "Unknown"
        }
    }

    /**
     * Exports all restaurants, visit ratings, dishes, and drinks to a JSON file at [destinationUri].
     */
    suspend fun exportToJson(context: Context, destinationUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = AppDatabase.getDatabase(context)
                val restaurantsWithRatings = db.restaurantDao().getAllRestaurantsWithRatingsOnce()
                val dishes = db.dishDao().getAllDishesOnce()
                val drinks = db.drinkDao().getAllDrinksOnce()

                var ratingCount = 0
                val restaurantsJson = JSONArray().apply {
                    restaurantsWithRatings.forEach { item ->
                        val r = item.restaurant
                        val ratingsArray = JSONArray().apply {
                            item.ratings.forEach { rating ->
                                ratingCount++
                                put(
                                    JSONObject().apply {
                                        put("id", rating.id)
                                        put("comment", rating.comment)
                                        put("rating", rating.rating.toDouble())
                                        put("date", rating.date)
                                        rating.pictureUri?.let { put("pictureUri", it) }
                                    },
                                )
                            }
                        }
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("title", r.title)
                                put("location", r.location)
                                if (r.latitude != null) put("latitude", r.latitude)
                                if (r.longitude != null) put("longitude", r.longitude)
                                put("createdAt", r.createdAt)
                                put("ratings", ratingsArray)
                            },
                        )
                    }
                }

                val dishesJson = JSONArray().apply {
                    dishes.forEach { dish ->
                        put(
                            JSONObject().apply {
                                put("id", dish.id)
                                put("title", dish.title)
                                put("pictureUris", dish.pictureUris)
                                put("comment", dish.comment)
                                put("rating", dish.rating.toDouble())
                                put("date", dish.date)
                            },
                        )
                    }
                }

                val drinksJson = JSONArray().apply {
                    drinks.forEach { drink ->
                        put(
                            JSONObject().apply {
                                put("id", drink.id)
                                put("title", drink.title)
                                put("drinkType", drink.drinkType)
                                if (drink.pictureUri != null) put("pictureUri", drink.pictureUri)
                                put("comment", drink.comment)
                                put("country", drink.country)
                                put("whereFrom", drink.whereFrom)
                                put("rating", drink.rating.toDouble())
                                put("date", drink.date)
                            },
                        )
                    }
                }

                val root = JSONObject().apply {
                    put("schemaVersion", BACKUP_SCHEMA_VERSION)
                    put("exportedAt", System.currentTimeMillis())
                    put("restaurants", restaurantsJson)
                    put("dishes", dishesJson)
                    put("drinks", drinksJson)
                }

                val outputStream = context.contentResolver.openOutputStream(destinationUri)
                    ?: error("Could not open destination file for writing")
                outputStream.bufferedWriter().use { writer ->
                    writer.write(root.toString(2))
                }

                context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE).edit {
                    putLong(LAST_EXPORT_KEY, System.currentTimeMillis())
                }

                BackupSummary(
                    restaurantCount = restaurantsWithRatings.size,
                    ratingCount = ratingCount,
                    dishCount = dishes.size,
                    drinkCount = drinks.size,
                )
            }
        }

    /**
     * Imports restaurants, visit ratings, dishes, and drinks from a JSON backup at [sourceUri],
     * replacing existing database entries inside a single transaction.
     */
    suspend fun importFromJson(context: Context, sourceUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Could not open selected backup file")
                val jsonText = inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonText)

                val schemaVersion = root.optInt("schemaVersion", -1)
                require(schemaVersion == BACKUP_SCHEMA_VERSION) {
                    "Unsupported backup file format"
                }

                val restaurants = mutableListOf<Restaurant>()
                val ratings = mutableListOf<RestaurantRating>()
                val restaurantsArray = root.optJSONArray("restaurants") ?: JSONArray()
                for (i in 0 until restaurantsArray.length()) {
                    val obj = restaurantsArray.getJSONObject(i)
                    val restaurantId = obj.getLong("id")
                    restaurants.add(
                        Restaurant(
                            id = restaurantId,
                            title = obj.getString("title"),
                            location = obj.getString("location"),
                            latitude = if (obj.has("latitude") && !obj.isNull("latitude")) obj.getDouble("latitude") else null,
                            longitude = if (obj.has("longitude") && !obj.isNull("longitude")) obj.getDouble("longitude") else null,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                    val ratingsArray = obj.optJSONArray("ratings") ?: JSONArray()
                    for (j in 0 until ratingsArray.length()) {
                        val rObj = ratingsArray.getJSONObject(j)
                        ratings.add(
                            RestaurantRating(
                                id = rObj.optLong("id", 0L),
                                restaurantId = restaurantId,
                                pictureUri = rObj.optString("pictureUri").takeIf { it.isNotBlank() },
                                comment = rObj.optString("comment", ""),
                                rating = rObj.getDouble("rating").toFloat(),
                                date = rObj.optLong("date", System.currentTimeMillis()),
                            ),
                        )
                    }
                }

                val dishes = mutableListOf<Dish>()
                val dishesArray = root.optJSONArray("dishes") ?: JSONArray()
                for (i in 0 until dishesArray.length()) {
                    val obj = dishesArray.getJSONObject(i)
                    dishes.add(
                        Dish(
                            id = obj.optLong("id", 0L),
                            title = obj.getString("title"),
                            pictureUris = obj.optString("pictureUris", ""),
                            comment = obj.optString("comment", ""),
                            rating = obj.getDouble("rating").toFloat(),
                            date = obj.optLong("date", System.currentTimeMillis()),
                        ),
                    )
                }

                val drinks = mutableListOf<Drink>()
                val drinksArray = root.optJSONArray("drinks") ?: JSONArray()
                for (i in 0 until drinksArray.length()) {
                    val obj = drinksArray.getJSONObject(i)
                    drinks.add(
                        Drink(
                            id = obj.optLong("id", 0L),
                            title = obj.getString("title"),
                            drinkType = obj.optString("drinkType", "Beer"),
                            pictureUri = obj.optString("pictureUri").takeIf { it.isNotBlank() },
                            comment = obj.optString("comment", ""),
                            country = obj.optString("country", ""),
                            whereFrom = obj.optString("whereFrom", ""),
                            rating = obj.getDouble("rating").toFloat(),
                            date = obj.optLong("date", System.currentTimeMillis()),
                        ),
                    )
                }

                val db = AppDatabase.getDatabase(context)
                db.withTransaction {
                    db.restaurantDao().deleteAllRestaurants()
                    db.dishDao().deleteAllDishes()
                    db.drinkDao().deleteAllDrinks()

                    db.restaurantDao().insertRestaurants(restaurants)
                    db.restaurantDao().insertRatings(ratings)
                    db.dishDao().insertDishes(dishes)
                    db.drinkDao().insertDrinks(drinks)
                }

                BackupSummary(
                    restaurantCount = restaurants.size,
                    ratingCount = ratings.size,
                    dishCount = dishes.size,
                    drinkCount = drinks.size,
                )
            }
        }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < (1024L * 1024L) -> "${bytes / 1024L} KB"
            else -> String.format(Locale.US, "%.2f MB", bytes.toDouble() / (1024.0 * 1024.0))
        }
    }
}
