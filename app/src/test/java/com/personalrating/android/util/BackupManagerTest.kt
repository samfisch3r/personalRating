package com.personalrating.android.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupManagerTest {

    @Test
    fun formatBytes_formatsUnitsProperly() {
        assertEquals("0 B", BackupManager.formatBytes(0L))
        assertEquals("512 B", BackupManager.formatBytes(512L))
        assertEquals("1 KB", BackupManager.formatBytes(1024L))
        assertEquals("512 KB", BackupManager.formatBytes(512L * 1024L))
        assertEquals("1.50 MB", BackupManager.formatBytes((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun storageInfo_autoBackupSizeExcludesImages() {
        val info = BackupManager.StorageInfo(
            databaseSize = 4096L,
            imageCount = 3,
            imageSize = 6_000_000L,
            preferencesSize = 512L,
        )
        assertEquals(4608L, info.autoBackupSize)
    }

    @Test
    fun resolveSafeImageFileName_acceptsValidFlatImageEntries() {
        assertEquals("IMG_123.jpg", BackupManager.resolveSafeImageFileName("images/IMG_123.jpg"))
        assertEquals("photo.png", BackupManager.resolveSafeImageFileName("images/photo.png"))
    }

    @Test
    fun resolveSafeImageFileName_rejectsTraversalAndInvalidPaths() {
        assertNull(BackupManager.resolveSafeImageFileName("backup.json"))
        assertNull(BackupManager.resolveSafeImageFileName("images/"))
        assertNull(BackupManager.resolveSafeImageFileName("images/.."))
        assertNull(BackupManager.resolveSafeImageFileName("images/."))
        assertNull(BackupManager.resolveSafeImageFileName("images/../evil.jpg"))
        assertNull(BackupManager.resolveSafeImageFileName("images/sub/nested.jpg"))
        assertNull(BackupManager.resolveSafeImageFileName("images/..\\evil.jpg"))
        assertNull(BackupManager.resolveSafeImageFileName("../images/IMG_1.jpg"))
    }
}
