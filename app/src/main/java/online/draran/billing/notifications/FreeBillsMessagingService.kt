package online.draran.billing.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import online.draran.billing.MainActivity
import online.draran.billing.R
import java.security.MessageDigest

/**
 * Receives transactional FreeBills notifications.
 *
 * Server-side Cloud Functions must send messages only after checking the user's
 * account, trial and Google Play subscription state.
 */
class FreeBillsMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(TOKEN_KEY, token)
            .apply()
        syncTokenIfSignedIn(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        // Push senders must use data-only messages and include the owning Firebase UID.
        // Never display a notification addressed to a previous account on a shared device.
        val recipientUid = message.data["recipientUid"] ?: return
        if (recipientUid != uid) return
        val title = message.data["title"] ?: getString(R.string.app_name)
        val body = message.data["body"] ?: return
        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        // Android 13+ notification permission is runtime-granted. A denied permission must
        // silently suppress the push notification instead of crashing the messaging service.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return

        createNotificationChannel()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "FreeBills updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Account, trial and subscription updates"
                },
            )
        }
    }

    companion object {
        private const val PREFERENCES = "freebills_push"
        private const val TOKEN_KEY = "fcm_token"
        private const val CHANNEL_ID = "freebills_updates"

        fun removeTokenForCurrentUser(context: Context, onComplete: () -> Unit) {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            val token = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(TOKEN_KEY, null)
            if (uid.isNullOrBlank() || token.isNullOrBlank()) {
                onComplete()
                return
            }
            val tokenId = MessageDigest.getInstance("SHA-256")
                .digest(token.toByteArray())
                .joinToString("") { "%02x".format(it) }
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .collection("devices")
                .document(tokenId)
                .delete()
                .addOnCompleteListener { onComplete() }
        }

        fun syncTokenIfSignedIn(context: Context) {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
            val token = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(TOKEN_KEY, null) ?: return
            val tokenId = MessageDigest.getInstance("SHA-256")
                .digest(token.toByteArray())
                .joinToString("") { "%02x".format(it) }
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .collection("devices")
                .document(tokenId)
                .set(
                    mapOf(
                        "token" to token,
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
        }
    }
}
