package com.personalrating.android.util

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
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
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Manages storage inspection and full ZIP backup/restore (JSON data + images)
 * via Storage Access Framework. Android Auto Backup handles automatic cloud backups
 * of the database and preferences via data_extraction_rules.xml.
 */
object BackupManager {
    private const val TAG = "BackupManager"
    private const val BACKUP_PREFS = "backup_prefs"
    private const val LAST_EXPORT_KEY = "last_export_time"
    private const val BACKUP_SCHEMA_VERSION = 2
    internal const val MANIFEST_ENTRY_NAME = "backup.json"
    internal const val IMAGES_ENTRY_PREFIX = "images/"

    data class BackupSummary(
        val restaurantCount: Int,
        val ratingCount: Int,
        val dishCount: Int,
        val drinkCount: Int,
        val imageCount: Int,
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
     * Validates a ZIP entry path under [IMAGES_ENTRY_PREFIX] and returns a safe flat filename,
     * or null if the entry is not a valid image entry or attempts path traversal (Zip Slip).
     */
    internal fun resolveSafeImageFileName(entryName: String): String? {
        if (!entryName.startsWith(IMAGES_ENTRY_PREFIX)) return null
        val relative = entryName.removePrefix(IMAGES_ENTRY_PREFIX)
        if (relative.isBlank() || relative.contains('/') || relative.contains('\\') || relative == "." || relative == "..") {
            return null
        }
        return relative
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
     * Exports all restaurants, visit ratings, dishes, drinks, and referenced photos
     * to a ZIP archive at [destinationUri].
     */
    suspend fun exportToZip(context: Context, destinationUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = AppDatabase.getDatabase(context)
                val restaurantsWithRatings = db.restaurantDao().getAllRestaurantsWithRatingsOnce()
                val dishes = db.dishDao().getAllDishesOnce()
                val drinks = db.drinkDao().getAllDrinksOnce()

                val imagesDirCanonical = File(context.filesDir, ImageHelper.IMAGES_DIR_NAME).canonicalPath
                // Maps original URI string -> relative ZIP entry path (e.g., "images/IMG_xxx.jpg")
                val uriToArchivePath = linkedMapOf<String, String>()
                // Maps relative ZIP entry path -> source File on disk
                val archivePathToFile = linkedMapOf<String, File>()

                fun registerImage(rawUri: String?): String? {
                    if (rawUri.isNullOrBlank()) return null
                    uriToArchivePath[rawUri]?.let { return it }

                    val file = runCatching {
                        rawUri.toUri().path?.let { File(it) }
                    }.getOrNull()

                    if (file == null || !file.exists() || !file.isFile) {
                        return null
                    }
                    // Only export images stored inside the app's images directory
                    if (!file.canonicalPath.startsWith(imagesDirCanonical)) {
                        return null
                    }

                    var candidateName = file.name
                    var entryPath = "$IMAGES_ENTRY_PREFIX$candidateName"
                    var suffix = 1
                    while (archivePathToFile.containsKey(entryPath) && archivePathToFile[entryPath]?.canonicalPath != file.canonicalPath) {
                        val base = file.nameWithoutExtension
                        val ext = file.extension.takeIf { it.isNotEmpty() }?.let { ".$it" }.orEmpty()
                        candidateName = "${base}_$suffix$ext"
                        entryPath = "$IMAGES_ENTRY_PREFIX$candidateName"
                        suffix++
                    }

                    uriToArchivePath[rawUri] = entryPath
                    archivePathToFile[entryPath] = file
                    return entryPath
                }

                var ratingCount = 0
                val restaurantsJson = JSONArray().apply {
                    restaurantsWithRatings.forEach { (restaurant, ratings) ->
                        val ratingsArray = JSONArray().apply {
                            ratings.forEach { rating ->
                                ratingCount++
                                val archiveImage = registerImage(rating.pictureUri)
                                put(
                                    JSONObject().apply {
                                        put("id", rating.id)
                                        put("comment", rating.comment)
                                        put("rating", rating.rating.toDouble())
                                        put("date", rating.date)
                                        archiveImage?.let { put("pictureUri", it) }
                                    },
                                )
                            }
                        }
                        put(
                            JSONObject().apply {
                                put("id", restaurant.id)
                                put("title", restaurant.title)
                                put("location", restaurant.location)
                                if (restaurant.latitude != null) put("latitude", restaurant.latitude)
                                if (restaurant.longitude != null) put("longitude", restaurant.longitude)
                                put("createdAt", restaurant.createdAt)
                                put("ratings", ratingsArray)
                            },
                        )
                    }
                }

                val dishesJson = JSONArray().apply {
                    dishes.forEach { dish ->
                        val archiveImages = ImageHelper.parseImageUris(dish.pictureUris)
                            .mapNotNull { registerImage(it) }
                            .joinToString(",")
                        put(
                            JSONObject().apply {
                                put("id", dish.id)
                                put("title", dish.title)
                                put("pictureUris", archiveImages)
                                put("comment", dish.comment)
                                put("rating", dish.rating.toDouble())
                                put("date", dish.date)
                            },
                        )
                    }
                }

                val drinksJson = JSONArray().apply {
                    drinks.forEach { drink ->
                        val archiveImage = registerImage(drink.pictureUri)
                        put(
                            JSONObject().apply {
                                put("id", drink.id)
                                put("title", drink.title)
                                put("drinkType", drink.drinkType)
                                archiveImage?.let { put("pictureUri", it) }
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

                ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->
                    // 1. Write backup.json
                    zipOut.putNextEntry(ZipEntry(MANIFEST_ENTRY_NAME))
                    zipOut.write(root.toString(2).toByteArray(StandardCharsets.UTF_8))
                    zipOut.closeEntry()

                    // 2. Stream each referenced image into images/<filename>
                    archivePathToFile.forEach { (entryPath, file) ->
                        zipOut.putNextEntry(ZipEntry(entryPath))
                        FileInputStream(file).use { input ->
                            input.copyTo(zipOut)
                        }
                        zipOut.closeEntry()
                    }
                }

                context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE).edit {
                    putLong(LAST_EXPORT_KEY, System.currentTimeMillis())
                }

                BackupSummary(
                    restaurantCount = restaurantsWithRatings.size,
                    ratingCount = ratingCount,
                    dishCount = dishes.size,
                    drinkCount = drinks.size,
                    imageCount = archivePathToFile.size,
                )
            }
        }

    /**
     * Imports restaurants, visit ratings, dishes, drinks, and photos from a ZIP backup
     * at [sourceUri], replacing existing database entries and images atomically.
     */
    suspend fun importFromZip(context: Context, sourceUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            val stagingImagesDir = File(context.filesDir, "images_staging_${UUID.randomUUID()}")
            runCatching {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Could not open selected backup file")

                if (!stagingImagesDir.mkdirs()) {
                    error("Could not create staging directory for restore")
                }
                val stagingCanonicalPrefix = stagingImagesDir.canonicalPath + File.separator

                var manifestJsonText: String? = null
                val extractedImageNames = mutableSetOf<String>()

                ZipInputStream(BufferedInputStream(inputStream)).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == MANIFEST_ENTRY_NAME -> {
                                    manifestJsonText = zipIn.readBytes().toString(StandardCharsets.UTF_8)
                                }
                                entry.name.startsWith(IMAGES_ENTRY_PREFIX) -> {
                                    val safeFileName = resolveSafeImageFileName(entry.name)
                                    if (safeFileName != null) {
                                        val destFile = File(stagingImagesDir, safeFileName)
                                        if (destFile.canonicalPath.startsWith(stagingCanonicalPrefix)) {
                                            FileOutputStream(destFile).use { output ->
                                                zipIn.copyTo(output)
                                            }
                                            extractedImageNames.add(safeFileName)
                                        }
                                    }
                                }
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }

                val jsonText = manifestJsonText
                    ?: error("Backup archive does not contain $MANIFEST_ENTRY_NAME")
                val root = JSONObject(jsonText)

                val schemaVersion = root.optInt("schemaVersion", -1)
                require(schemaVersion == 1 || schemaVersion == BACKUP_SCHEMA_VERSION) {
                    "Unsupported backup format version: $schemaVersion"
                }

                val liveImagesDir = File(context.filesDir, ImageHelper.IMAGES_DIR_NAME)

                fun resolveRestoredImageUri(rawRef: String?): String? {
                    if (rawRef.isNullOrBlank()) return null
                    val safeName = resolveSafeImageFileName(rawRef)
                    if (safeName != null && safeName in extractedImageNames) {
                        return Uri.fromFile(File(liveImagesDir, safeName)).toString()
                    }
                    // Fallback for legacy schemaVersion 1 backups with raw URIs
                    return rawRef.takeIf { schemaVersion == 1 }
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
                                pictureUri = resolveRestoredImageUri(
                                    rObj.optString("pictureUri").takeIf { it.isNotBlank() },
                                ),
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
                    val restoredUris = ImageHelper.parseImageUris(obj.optString("pictureUris", ""))
                        .mapNotNull { resolveRestoredImageUri(it) }
                        .joinToString(",")
                    dishes.add(
                        Dish(
                            id = obj.optLong("id", 0L),
                            title = obj.getString("title"),
                            pictureUris = restoredUris,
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
                            pictureUri = resolveRestoredImageUri(
                                obj.optString("pictureUri").takeIf { it.isNotBlank() },
                            ),
                            comment = obj.optString("comment", ""),
                            country = obj.optString("country", ""),
                            whereFrom = obj.optString("whereFrom", ""),
                            rating = obj.getDouble("rating").toFloat(),
                            date = obj.optLong("date", System.currentTimeMillis()),
                        ),
                    )
                }

                // Commit DB changes first; only swap live images directory once DB succeeds.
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

                replaceLiveImagesDir(liveImagesDir, stagingImagesDir)

                BackupSummary(
                    restaurantCount = restaurants.size,
                    ratingCount = ratings.size,
                    dishCount = dishes.size,
                    drinkCount = drinks.size,
                    imageCount = extractedImageNames.size,
                )
            }.also {
                if (stagingImagesDir.exists()) {
                    stagingImagesDir.deleteRecursively()
                }
            }
        }

    private fun replaceLiveImagesDir(liveImagesDir: File, stagingImagesDir: File) {
        val oldBackupDir = File(liveImagesDir.parentFile, "images_old_${UUID.randomUUID()}")
        val hadOldDir = liveImagesDir.exists() && liveImagesDir.renameTo(oldBackupDir)
        if (!hadOldDir && liveImagesDir.exists()) {
            liveImagesDir.deleteRecursively()
        }

        if (!stagingImagesDir.renameTo(liveImagesDir)) {
            liveImagesDir.mkdirs()
            stagingImagesDir.listFiles()?.forEach { file ->
                file.copyTo(File(liveImagesDir, file.name), overwrite = true)
            }
            stagingImagesDir.deleteRecursively()
        }

        if (oldBackupDir.exists()) {
            oldBackupDir.deleteRecursively()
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
