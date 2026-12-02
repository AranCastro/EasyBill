package online.draran.billing.core.data

import android.content.Context
import android.content.Intent
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import online.draran.billing.core.database.BillingDatabase
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

internal enum class CloudSyncAction { RESTORE_ACCOUNT, UPLOAD_LOCAL, RESTORE_REMOTE, REFRESH_DAILY }

/** Account ownership always outranks file timestamps; never upload the previous user's local DB. */
internal fun cloudSyncAction(
    accountChanged: Boolean,
    restorePending: Boolean,
    localIsNewer: Boolean,
    onboarded: Boolean,
    remoteIsNewer: Boolean,
): CloudSyncAction = when {
    accountChanged -> CloudSyncAction.RESTORE_ACCOUNT
    restorePending -> CloudSyncAction.RESTORE_REMOTE
    localIsNewer && onboarded -> CloudSyncAction.UPLOAD_LOCAL
    remoteIsNewer -> CloudSyncAction.RESTORE_REMOTE
    else -> CloudSyncAction.REFRESH_DAILY
}

/** Account-scoped Supabase Storage backup using Firebase Third-Party Auth. */
@Singleton
class CloudBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: BackupManager,
    private val businessRepository: BusinessRepository,
) {
    private val mutex = Mutex()
    private val prefs = context.getSharedPreferences("freebills_cloud_backup", Context.MODE_PRIVATE)

    /** True only when this install previously completed account-scoped restore/backup for this UID. */
    fun hasVerifiedOwner(uid: String): Boolean =
        prefs.getString("owner_uid", null) == uid &&
            prefs.getString("pending_restore_uid", null) == null &&
            !prefs.getBoolean("pending_account_switch", false)

    suspend fun sync(): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val user = FirebaseAuth.getInstance().currentUser ?: return@withContext false
            val token = runCatching { Tasks.await(user.getIdToken(false)).token }.getOrNull()
                ?: return@withContext false
            val uid = user.uid
            val previousUid = prefs.getString("owner_uid", null)
            val pendingRestoreUid = prefs.getString("pending_restore_uid", null)
            val pendingAccountSwitch = prefs.getBoolean("pending_account_switch", false)
            // A pending restore blocks local uploads until the selected account's archive is verified.
            val accountChanged = (previousUid != null && previousUid != uid) ||
                pendingAccountSwitch || (pendingRestoreUid != null && pendingRestoreUid != uid)
            val restorePending = pendingRestoreUid == uid && !pendingAccountSwitch
            if (accountChanged && !pendingAccountSwitch && previousUid != null &&
                runCatching { businessRepository.get().onboarded }.getOrDefault(false)
            ) {
                val oldArchive = File(context.filesDir, "account-backups/$previousUid.zip")
                backupManager.exportToFile(oldArchive, ownerUid = previousUid)
            }
            if (accountChanged) {
                val editor = prefs.edit().putString("pending_restore_uid", uid)
                if (!pendingAccountSwitch) editor.putBoolean("pending_account_switch", true)
                if (!editor.commit()) return@withContext false
            }
            val latestUrl = objectUrl(URLEncoder.encode(uid, Charsets.UTF_8.name()) + "/latest.zip")
            val db = context.getDatabasePath(BillingDatabase.NAME)
            val localStamp = maxOf(db.lastModified(), File(db.path + "-wal").lastModified())
            val head = request("HEAD", latestUrl, token)
            try {
                when (head.code) {
                    // Only a confirmed missing object is a new-account/empty-backup case.
                    // Treating HTTP 400 as missing can erase local data when Supabase rejects a token.
                    404 -> {
                        if (accountChanged) {
                            val cached = File(context.filesDir, "account-backups/$uid.zip")
                            backupManager.clearLocalBackups()
                            if (cached.exists()) {
                                try {
                                    backupManager.restoreFromFile(cached, expectedOwnerUid = uid, keepBeforeRestore = false)
                                } catch (error: Exception) {
                                    if ((error as? RestoreFailedException)?.needsRestart == true) restartAfterRestore()
                                    throw error
                                }
                            } else {
                                backupManager.clearLocalData()
                            }
                            val committed = prefs.edit()
                                .putString("owner_uid", uid)
                                .remove("pending_restore_uid")
                                .putBoolean("pending_account_switch", false)
                                .commit()
                            restartAfterRestore()
                            committed
                        } else if (restorePending) {
                            // A restore already started for this account. Never upload the partially
                            // restored local database if the remote object temporarily disappears.
                            false
                        } else if (!runCatching { businessRepository.get().onboarded }.getOrDefault(false)) {
                            // Recover this account's private local archive before allowing onboarding.
                            val cached = File(context.filesDir, "account-backups/$uid.zip")
                            if (cached.exists()) {
                                if (!prefs.edit().putString("pending_restore_uid", uid).putBoolean("pending_account_switch", false).commit()) {
                                    return@withContext false
                                }
                                backupManager.clearLocalBackups()
                                try {
                                    backupManager.restoreFromFile(cached, expectedOwnerUid = uid, keepBeforeRestore = false)
                                } catch (error: Exception) {
                                    if ((error as? RestoreFailedException)?.needsRestart == true) restartAfterRestore()
                                    throw error
                                }
                                val committed = prefs.edit()
                                    .putString("owner_uid", uid)
                                    .remove("pending_restore_uid")
                                    .putBoolean("pending_account_switch", false)
                                    .commit()
                                restartAfterRestore()
                                if (!committed) return@withContext false
                            } else {
                                prefs.edit()
                                    .putString("owner_uid", uid)
                                    .remove("pending_restore_uid")
                                    .putBoolean("pending_account_switch", false)
                                    .apply()
                            }
                            true
                        } else {
                            val backup = makeBackup(uid)
                            val uploaded = upload(latestUrl, backup, token)
                            if (uploaded) {
                                uploadDailyIfMissing(uid, backup, token)
                                prefs.edit().putString("owner_uid", uid).apply()
                            }
                            backup.delete()
                            uploaded
                        }
                    }
                    in 200..299 -> {
                        val remoteStamp = head.connection.getHeaderFieldDate("Last-Modified", 0L)
                        val onboarded = runCatching { businessRepository.get().onboarded }.getOrDefault(false)
                        val localIsNewer = localStamp > 0L && localStamp > remoteStamp + 2_000L
                        val remoteIsNewer = !onboarded || (remoteStamp > 0L && remoteStamp > localStamp + 2_000L)
                        when (cloudSyncAction(accountChanged, restorePending, localIsNewer, onboarded, remoteIsNewer)) {
                            CloudSyncAction.RESTORE_ACCOUNT -> {
                                val downloaded = download(latestUrl, token) ?: return@withContext false
                                try {
                                    // The previous account's local auto-backups must not remain
                                    // visible to the newly selected account.
                                    backupManager.clearLocalBackups()
                                    backupManager.restoreFromFile(downloaded, expectedOwnerUid = uid, keepBeforeRestore = false)
                                    val committed = prefs.edit()
                                        .putString("owner_uid", uid)
                                        .remove("pending_restore_uid")
                                        .putBoolean("pending_account_switch", false)
                                        .commit()
                                    restartAfterRestore()
                                    committed
                                } catch (error: Exception) {
                                    if ((error as? RestoreFailedException)?.needsRestart == true) restartAfterRestore()
                                    false
                                } finally {
                                    downloaded.delete()
                                }
                            }
                            CloudSyncAction.UPLOAD_LOCAL -> {
                                val backup = makeBackup(uid)
                                val uploaded = upload(latestUrl, backup, token)
                                if (uploaded) {
                                    uploadDailyIfMissing(uid, backup, token)
                                    prefs.edit().putString("owner_uid", uid).apply()
                                }
                                backup.delete()
                                uploaded
                            }
                            CloudSyncAction.RESTORE_REMOTE -> {
                                if (!restorePending && !prefs.edit()
                                        .putString("pending_restore_uid", uid)
                                        .putBoolean("pending_account_switch", false)
                                        .commit()
                                ) return@withContext false
                                val downloaded = download(latestUrl, token) ?: return@withContext false
                                try {
                                    backupManager.restoreFromFile(downloaded, expectedOwnerUid = uid)
                                    uploadDailyIfMissing(uid, downloaded, token)
                                    val committed = prefs.edit()
                                        .putString("owner_uid", uid)
                                        .remove("pending_restore_uid")
                                        .putBoolean("pending_account_switch", false)
                                        .commit()
                                    restartAfterRestore()
                                    committed
                                } catch (error: Exception) {
                                    if ((error as? RestoreFailedException)?.needsRestart == true) restartAfterRestore()
                                    false
                                } finally {
                                    downloaded.delete()
                                }
                            }
                            CloudSyncAction.REFRESH_DAILY -> {
                                val backup = makeBackup(uid)
                                val dailyUploaded = try {
                                    uploadDailyIfMissing(uid, backup, token)
                                } finally {
                                    backup.delete()
                                }
                                prefs.edit().putString("owner_uid", uid).apply()
                                dailyUploaded
                            }
                        }
                    }
                    else -> false
                }
            } finally {
                head.connection.disconnect()
            }
        }
    }

    private suspend fun makeBackup(uid: String): File {
        val file = File(context.cacheDir, "freebills-cloud-" + System.currentTimeMillis() + ".zip")
        backupManager.exportToFile(file, ownerUid = uid)
        return file
    }

    private fun uploadDailyIfMissing(uid: String, source: File, token: String): Boolean {
        val day = LocalDate.now().toString()
        val path = URLEncoder.encode(uid, Charsets.UTF_8.name()) + "/daily-" + day + ".zip"
        // Refresh today's archive on every successful sync. Keeping only the first upload
        // would make the daily restore point stale after later invoices or edits.
        return upload(objectUrl(path), source, token)
    }

    private fun upload(url: String, file: File, token: String): Boolean = try {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doOutput = true
            setFixedLengthStreamingMode(file.length())
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/zip")
            setRequestProperty("x-upsert", "true")
        }
        try {
            file.inputStream().use { input -> connection.outputStream.use { output -> input.copyTo(output) } }
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        false
    }

    private fun download(url: String, token: String): File? {
        val file = File(context.cacheDir, "freebills-cloud-restore.zip")
        return try {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("apikey", PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $token")
            }
            try {
                if (connection.responseCode !in 200..299) return null
                connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                file.takeIf { it.length() > 0L }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    /** Room is deliberately closed during an atomic restore; restart so every singleton reopens the restored database. */
    private fun restartAfterRestore() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launch)
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    private data class HeadResponse(val code: Int, val connection: HttpURLConnection)

    private fun request(method: String, url: String, token: String): HeadResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
        }
        val status = connection.responseCode
        // Supabase Storage returns HTTP 400 for a missing object on HEAD, with the
        // structured NoSuchKey/not_found body. Do not treat other 400 responses
        // (for example an invalid JWT) as an empty backup.
        val normalizedStatus = if (status == 400) {
            val errorBody = runCatching {
                connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (errorBody.contains("\"NoSuchKey\"") && errorBody.contains("\"not_found\"")) 404 else status
        } else {
            status
        }
        return HeadResponse(normalizedStatus, connection)
    }

    private fun objectUrl(path: String) = "$SUPABASE_URL/storage/v1/object/$BUCKET/$path"

    private companion object {
        const val SUPABASE_URL = "https://vhdrncmysdezqjgieiii.supabase.co"
        const val PUBLISHABLE_KEY = "sb_publishable_ac0XGUzj5lrnCmqj5IWTOw_DHCE1HHV"
        const val BUCKET = "freebills-files"
        const val TIMEOUT_MS = 45_000
    }
}
