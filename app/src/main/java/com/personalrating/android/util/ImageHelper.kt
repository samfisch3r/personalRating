package com.personalrating.android.util

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageHelper {
    private const val TAG = "ImageHelper"
    const val IMAGES_DIR_NAME = "images"

    /**
     * Parses a comma-separated list of image URIs into non-blank trimmed strings.
     */
    fun parseImageUris(pictureUris: String?): List<String> {
        if (pictureUris.isNullOrBlank()) return emptyList()
        return pictureUris.splitToSequence(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    /**
     * Copies an image from a URI to the app's internal storage on an IO dispatcher.
     * Returns the file URI of the copied image, or null if copy fails.
     */
    suspend fun copyImageToInternalStorage(context: Context, sourceUri: Uri): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null

                val imagesDir = File(context.filesDir, IMAGES_DIR_NAME)
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }

                val fileName = "IMG_${UUID.randomUUID()}.jpg"
                val destinationFile = File(imagesDir, fileName)

                inputStream.use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        input.copyTo(output)
                    }
                }

                Uri.fromFile(destinationFile)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to copy image to internal storage", e)
                null
            }
        }

    /**
     * Deletes a single image file from internal storage on an IO dispatcher.
     */
    suspend fun deleteImageFromInternalStorage(context: Context, imageUri: String?) {
        if (imageUri.isNullOrBlank()) return
        withContext(Dispatchers.IO) {
            try {
                val uri = imageUri.toUri()
                val path = uri.path ?: return@withContext
                val file = File(path)
                val imagesDirPath = File(context.filesDir, IMAGES_DIR_NAME).canonicalPath
                if (file.exists() && file.canonicalPath.startsWith(imagesDirPath)) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete image from internal storage", e)
            }
        }
    }

    /**
     * Deletes multiple images from internal storage (comma-separated URIs).
     */
    suspend fun deleteImagesFromInternalStorage(context: Context, imageUris: String?) {
        parseImageUris(imageUris).forEach { uri ->
            deleteImageFromInternalStorage(context, uri)
        }
    }

    /**
     * Deletes a collection of image URIs from internal storage.
     */
    suspend fun deleteImageUrisFromInternalStorage(context: Context, imageUris: Collection<String>) {
        imageUris.forEach { uri ->
            deleteImageFromInternalStorage(context, uri)
        }
    }
}
