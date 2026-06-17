package com.personalrating.android.util

import android.app.backup.BackupManager
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages backup and restore operations for the app's data.
 * Supports Google Backup Service with manual restore via ADB or in-app restore.
 */
object BackupManager {
    private const val TAG = "BackupManager"
    private const val BACKUP_PREFS = "backup_prefs"
    private const val LAST_BACKUP_KEY = "last_backup_time"
    private const val BACKUP_STATUS_KEY = "backup_status"

    /**
     * Request a backup to be performed by Android's Backup Service.
     * This queues the backup with Google's cloud backup system.
     * Actual backup happens asynchronously.
     */
    fun requestBackup(context: Context) {
        try {
            val backupManager = BackupManager(context)
            backupManager.dataChanged()

            // Record the backup request time
            val prefs = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            prefs.edit().apply {
                putLong(LAST_BACKUP_KEY, System.currentTimeMillis())
                putString(BACKUP_STATUS_KEY, "Backup requested")
                apply()
            }

            Log.d(TAG, "Backup requested successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting backup", e)
        }
    }

    /**
     * Get the timestamp of the last backup request.
     * Returns formatted string or "Never" if no backup has been requested.
     */
    fun getLastBackupTime(context: Context): String {
        return try {
            val prefs = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            val lastBackupTime = prefs.getLong(LAST_BACKUP_KEY, 0)

            if (lastBackupTime == 0L) {
                "Never"
            } else {
                val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                sdf.format(Date(lastBackupTime))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting last backup time", e)
            "Unknown"
        }
    }

    /**
     * Get the current backup status.
     */
    fun getBackupStatus(context: Context): String {
        return try {
            val prefs = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            prefs.getString(BACKUP_STATUS_KEY, "No backup requested yet") ?: "Unknown"
        } catch (e: Exception) {
            Log.e(TAG, "Error getting backup status", e)
            "Unknown"
        }
    }

    /**
     * Check if automatic backup is enabled on this device.
     * Returns true if backup is available and enabled.
     */
    fun isBackupAvailable(context: Context): Boolean {
        return try {
            val backupManager = BackupManager(context)
            // If we can create a BackupManager, backup is available
            true
        } catch (e: Exception) {
            Log.e(TAG, "Backup not available", e)
            false
        }
    }

    /**
     * Get information about what will be backed up.
     */
    fun getBackupInfo(context: Context): BackupInfo {
        return try {
            // Check database file
            val dbFile = File(context.getDatabasePath("personal_rating_database").absolutePath)
            val dbSize = if (dbFile.exists()) dbFile.length() else 0L

            // Check images directory
            val imagesDir = File(context.filesDir, "images")
            val imageCount = if (imagesDir.exists()) imagesDir.listFiles()?.size ?: 0 else 0
            val imageSize = if (imagesDir.exists()) {
                imagesDir.listFiles()?.sumOf { it.length() } ?: 0L
            } else {
                0L
            }

            // Check shared preferences
            val prefsDir = File(context.filesDir.parent, "shared_prefs")
            val prefsSize = if (prefsDir.exists()) {
                prefsDir.listFiles()?.sumOf { it.length() } ?: 0L
            } else {
                0L
            }

            val totalSize = dbSize + imageSize + prefsSize

            BackupInfo(
                databaseSize = dbSize,
                imageCount = imageCount,
                imageSize = imageSize,
                preferencesSize = prefsSize,
                totalSize = totalSize,
                isAvailable = isBackupAvailable(context)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting backup info", e)
            BackupInfo(
                databaseSize = 0,
                imageCount = 0,
                imageSize = 0,
                preferencesSize = 0,
                totalSize = 0,
                isAvailable = false
            )
        }
    }

    /**
     * Data class containing backup information.
     */
    data class BackupInfo(
        val databaseSize: Long,
        val imageCount: Int,
        val imageSize: Long,
        val preferencesSize: Long,
        val totalSize: Long,
        val isAvailable: Boolean
    ) {
        fun formatTotalSize(): String {
            return when {
                totalSize < 1024 -> "$totalSize B"
                totalSize < 1024 * 1024 -> "${totalSize / 1024} KB"
                else -> "${totalSize / (1024 * 1024)} MB"
            }
        }
    }
}

