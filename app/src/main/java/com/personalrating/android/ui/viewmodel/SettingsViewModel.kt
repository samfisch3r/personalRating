package com.personalrating.android.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.util.BackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing backup and restore operations.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext

    private val _backupInfo = MutableStateFlow(BackupManager.BackupInfo(0, 0, 0, 0, 0, false))
    val backupInfo: StateFlow<BackupManager.BackupInfo> = _backupInfo.asStateFlow()

    private val _lastBackupTime = MutableStateFlow("Never")
    val lastBackupTime: StateFlow<String> = _lastBackupTime.asStateFlow()

    private val _backupStatus = MutableStateFlow("No backup requested yet")
    val backupStatus: StateFlow<String> = _backupStatus.asStateFlow()

    private val _isRestoring = MutableStateFlow(false)
    val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

    init {
        loadBackupInfo()
    }

    /**
     * Load current backup information.
     */
    fun loadBackupInfo() {
        viewModelScope.launch {
            _backupInfo.value = BackupManager.getBackupInfo(context)
            _lastBackupTime.value = BackupManager.getLastBackupTime(context)
            _backupStatus.value = BackupManager.getBackupStatus(context)
        }
    }

    /**
     * Request a backup to be performed.
     */
    fun requestBackup() {
        viewModelScope.launch {
            BackupManager.requestBackup(context)
            loadBackupInfo()
        }
    }

    /**
     * Trigger a manual restore from backup.
     * In a real app, this would connect to Google's backup service.
     */
    fun requestRestore() {
        viewModelScope.launch {
            _isRestoring.value = true
            try {
                // In a production app, you would:
                // 1. Check if backup is available
                // 2. Download the backup
                // 3. Restore the data to the database
                // 4. Show appropriate messages to the user

                // For now, we just show informational messages to guide the user
                _backupStatus.value = "To restore: Sign in with Google Account during device setup or use ADB"

            } finally {
                _isRestoring.value = false
            }
        }
    }
}

