package com.maxrave.simpmusic.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.maxrave.common.DB_NAME
import com.maxrave.common.DOWNLOAD_EXOPLAYER_FOLDER
import com.maxrave.common.EXOPLAYER_DB_NAME
import com.maxrave.common.SETTINGS_FILENAME
import com.maxrave.domain.backup.BackupFormat
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Validated, reversible cross-package restore. Nothing is overwritten until the backup has been
 * fully read, checked and copied to a previous-state safety backup in shared Downloads.
 */
object RestoreGuard {
    private const val TAG = "BackupRestore"
    private const val SETTINGS_ENTRY = "$SETTINGS_FILENAME.preferences_pb"

    private data class Validation(
        val databaseVersion: Int,
        val hasSettings: Boolean,
        val hasExoPlayer: Boolean,
        val downloadFiles: Int,
    )

    suspend fun restore(
        context: Context,
        commonRepository: CommonRepository,
        uri: Uri,
    ) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val validation = validate(app, commonRepository, uri)
        val safetyName = createSafetyBackup(app, commonRepository)
        Logger.i(TAG, "Previous state saved as $safetyName before restore")

        val temp = File(app.filesDir, "restore_tmp")
        clearFolder(temp)
        temp.mkdirs()

        app.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == SETTINGS_ENTRY -> copyEntry(zip, File(temp, SETTINGS_ENTRY))
                        entry.name == DB_NAME -> copyEntry(zip, File(temp, DB_NAME))
                        entry.name == EXOPLAYER_DB_NAME -> copyEntry(zip, File(temp, EXOPLAYER_DB_NAME))
                        BackupFormat.safeDownloadRelativePath(entry.name) != null -> {
                            val relative = checkNotNull(BackupFormat.safeDownloadRelativePath(entry.name))
                            copyEntry(zip, File(File(temp, DOWNLOAD_EXOPLAYER_FOLDER), relative))
                        }
                        else -> Logger.w(TAG, "Ignoring unexpected backup entry: ${entry.name}")
                    }
                    entry = zip.nextEntry
                }
            }
        } ?: error("Cannot open backup")

        val restoredSettings = File(temp, SETTINGS_ENTRY)
        val restoredDatabase = File(temp, DB_NAME)
        if (restoredSettings.exists() && restoredSettings.length() == 0L) {
            error("Backup contains an empty settings file")
        }
        if (!restoredDatabase.exists()) error("Backup has no $DB_NAME entry")
        val header = restoredDatabase.inputStream().use { it.readNBytes(64) }
        if (!BackupFormat.isSqliteHeader(header)) error("Backup database is not a SQLite database")
        if (BackupFormat.userVersion(header) != validation.databaseVersion) {
            error("Backup database changed while being read")
        }

        // All validation passed. Only now touch live data.
        commonRepository.databaseDaoCheckpoint()
        commonRepository.closeDatabase()

        replace(File(temp, DB_NAME), File(commonRepository.getDatabasePath()))
        deleteSidecars(File(commonRepository.getDatabasePath()))

        if (restoredSettings.exists()) {
            val settingsTarget = File(app.filesDir, "datastore/$SETTINGS_ENTRY")
            settingsTarget.parentFile?.mkdirs()
            replace(restoredSettings, settingsTarget)
        }

        val restoredExo = File(temp, EXOPLAYER_DB_NAME)
        if (restoredExo.exists()) {
            val exoTarget = app.getDatabasePath(EXOPLAYER_DB_NAME)
            replace(restoredExo, exoTarget)
            deleteSidecars(exoTarget)
        }

        val restoredDownloads = File(temp, DOWNLOAD_EXOPLAYER_FOLDER)
        if (restoredDownloads.exists()) {
            val target = File(app.filesDir, DOWNLOAD_EXOPLAYER_FOLDER)
            clearFolder(target)
            copyFolder(restoredDownloads, target)
        }

        clearFolder(temp)
        Logger.i(TAG, "Restore complete: ${validation.downloadFiles} download files")
    }

    private suspend fun validate(
        app: Context,
        commonRepository: CommonRepository,
        uri: Uri,
    ): Validation {
        commonRepository.databaseDaoCheckpoint()
        val currentDatabase = File(commonRepository.getDatabasePath())
        val currentVersion =
            if (currentDatabase.exists()) {
                BackupFormat.userVersion(currentDatabase.inputStream().use { it.readNBytes(64) })
            } else {
                null
            }

        var dbVersion: Int? = null
        var hasSettings = false
        var hasExo = false
        var downloads = 0
        app.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        SETTINGS_ENTRY -> hasSettings = true
                        DB_NAME -> {
                            val header = zip.readNBytes(64)
                            if (!BackupFormat.isSqliteHeader(header)) error("Backup database is not a SQLite database")
                            dbVersion = BackupFormat.userVersion(header)
                        }
                        EXOPLAYER_DB_NAME -> {
                            val header = zip.readNBytes(64)
                            if (header.isNotEmpty() && !BackupFormat.isSqliteHeader(header)) {
                                error("Backup ExoPlayer database is not a SQLite database")
                            }
                            hasExo = true
                        }
                        else -> {
                            if (BackupFormat.safeDownloadRelativePath(entry.name) != null) downloads++
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        } ?: error("Cannot open backup")

        if (dbVersion == null) error("Backup has no $DB_NAME entry")
        if (!hasSettings) error("Backup has no $SETTINGS_ENTRY entry")
        if (currentVersion != null && dbVersion != currentVersion) {
            error("Backup database schema $dbVersion does not match this app's schema $currentVersion")
        }
        return Validation(dbVersion, hasSettings, hasExo, downloads)
    }

    /** Writes a copy of the current installation to shared Downloads before anything is replaced. */
    private suspend fun createSafetyBackup(
        app: Context,
        commonRepository: CommonRepository,
    ): String {
        commonRepository.databaseDaoCheckpoint()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "melora_safety_backup_$timestamp.backup"
        val values =
            ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Downloads.RELATIVE_PATH, "Download/Melora")
                }
            }
        val output =
            app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Cannot create safety backup in Downloads")
        app.contentResolver.openOutputStream(output)?.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                val settings = File(app.filesDir, "datastore/$SETTINGS_ENTRY")
                if (settings.exists()) addFile(zip, settings, SETTINGS_ENTRY)
                val database = File(commonRepository.getDatabasePath())
                if (database.exists()) addFile(zip, database, DB_NAME)
                val exo = app.getDatabasePath(EXOPLAYER_DB_NAME)
                if (exo.exists()) addFile(zip, exo, EXOPLAYER_DB_NAME)
                val downloads = File(app.filesDir, DOWNLOAD_EXOPLAYER_FOLDER)
                if (downloads.exists()) addFolder(zip, downloads, DOWNLOAD_EXOPLAYER_FOLDER)
            }
        } ?: error("Cannot open safety backup for writing")
        return name
    }

    private fun addFile(
        zip: ZipOutputStream,
        file: File,
        entryName: String,
    ) {
        zip.putNextEntry(ZipEntry(entryName))
        file.inputStream().buffered().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun addFolder(
        zip: ZipOutputStream,
        folder: File,
        base: String,
    ) {
        folder.listFiles()?.forEach { file ->
            if (file.isFile) addFile(zip, file, "$base/${file.name}")
            else if (file.isDirectory) addFolder(zip, file, "$base/${file.name}")
        }
    }

    private fun copyEntry(
        zip: ZipInputStream,
        target: File,
    ) {
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { zip.copyTo(it) }
    }

    private fun replace(
        from: File,
        to: File,
    ) {
        to.parentFile?.mkdirs()
        if (to.exists() && !to.delete()) error("Cannot remove existing ${to.name}")
        if (!from.renameTo(to)) {
            from.inputStream().use { input -> FileOutputStream(to).use { output -> input.copyTo(output) } }
            if (!from.delete()) Logger.w(TAG, "Could not remove temp ${from.name}")
        }
        if (!to.exists()) error("Failed to install ${to.name}")
    }

    private fun deleteSidecars(database: File) {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(database.absolutePath + suffix)
            if (sidecar.exists() && !sidecar.delete()) Logger.w(TAG, "Could not delete ${sidecar.name}")
        }
    }

    private fun clearFolder(folder: File) {
        if (!folder.exists()) return
        folder.listFiles()?.forEach { file ->
            if (file.isDirectory) clearFolder(file)
            file.delete()
        }
    }

    private fun copyFolder(
        source: File,
        target: File,
    ) {
        target.mkdirs()
        source.listFiles()?.forEach { file ->
            val destination = File(target, file.name)
            if (file.isDirectory) copyFolder(file, destination)
            else file.inputStream().use { input -> FileOutputStream(destination).use { output -> input.copyTo(output) } }
        }
    }
}
