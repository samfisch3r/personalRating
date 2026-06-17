package com.personalrating.android.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageHelper {
    /**
     * Copies an image from a URI to the app's internal storage
     * Returns the file URI of the copied image, or null if copy fails
     */
    fun copyImageToInternalStorage(context: Context, sourceUri: Uri): Uri? {
        return try {
            val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null

            // Create images directory if it doesn't exist
            val imagesDir = File(context.filesDir, "images")
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }

            // Generate unique filename
            val fileName = "IMG_${UUID.randomUUID()}.jpg"
            val destinationFile = File(imagesDir, fileName)

            // Copy the image
            FileOutputStream(destinationFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()

            Uri.fromFile(destinationFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Deletes an image file from internal storage
     */
    fun deleteImageFromInternalStorage(context: Context, imageUri: String?) {
        if (imageUri == null) return

        try {
            val uri = Uri.parse(imageUri)
            val file = File(uri.path ?: return)
            if (file.exists() && file.absolutePath.contains(context.filesDir.absolutePath)) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Deletes multiple images from internal storage (comma-separated URIs)
     */
    fun deleteImagesFromInternalStorage(context: Context, imageUris: String?) {
        if (imageUris == null) return

        imageUris.split(",").forEach { uri ->
            deleteImageFromInternalStorage(context, uri.trim())
        }
    }
}
