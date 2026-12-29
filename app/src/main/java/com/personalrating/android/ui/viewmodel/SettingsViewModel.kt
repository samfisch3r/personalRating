package com.personalrating.android.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalrating.android.util.BackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing storage stats and full ZIP backup export/import (data + photos).
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val _storageInfo = MutableStateFlow(BackupManager.StorageInfo(0L, 0, 0L, 0L))
    val storageInfo: StateFlow<BackupManager.StorageInfo> = _storageInfo.asStateFlow()

    private val _lastExportTime = MutableStateFlow("Never")
    val lastExportTime: StateFlow<String> = _lastExportTime.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        refreshStorageInfo()
    }

    fun refreshStorageInfo() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _storageInfo.value = BackupManager.getStorageInfo(app)
            _lastExportTime.value = BackupManager.getLastExportTime(app)
        }
    }

    fun exportBackup(destinationUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            try {
                val result = BackupManager.exportToZip(getApplication(), destinationUri)
                result.onSuccess { (restaurantCount, ratingCount, dishCount, drinkCount, imageCount) ->
                    _statusMessage.value =
                        "Exported $restaurantCount restaurants ($ratingCount visits), " +
                            "$dishCount dishes, $drinkCount drinks, and $imageCount photos."
                    refreshStorageInfo()
                }.onFailure { error ->
                    _statusMessage.value = "Export failed: ${error.localizedMessage ?: "Unknown error"}"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importBackup(sourceUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            try {
                val result = BackupManager.importFromZip(getApplication(), sourceUri)
                result.onSuccess { (restaurantCount, ratingCount, dishCount, drinkCount, imageCount) ->
                    _statusMessage.value =
                        "Imported $restaurantCount restaurants ($ratingCount visits), " +
                            "$dishCount dishes, $drinkCount drinks, and $imageCount photos."
                    refreshStorageInfo()
                }.onFailure { error ->
                    _statusMessage.value = "Import failed: ${error.localizedMessage ?: "Invalid backup archive"}"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }
}
