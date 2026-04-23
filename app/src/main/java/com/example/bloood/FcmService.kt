package com.example.bloood

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.example.bloood.R
import com.example.bloood.Repo.UserRepository
import com.example.bloood.MainActivity
import com.example.bloood.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class FcmService : FirebaseMessagingService() {

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var auth: com.google.firebase.auth.FirebaseAuth

    companion object {
        const val CHANNEL_URGENT = "channel_urgent_requests"
        const val CHANNEL_GENERAL = "channel_general"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.d("FCM token refreshed")
        val uid = auth.currentUser?.uid ?: return
        CoroutineScope(Dispatchers.IO).launch {
            userRepository.updateFcmToken(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Timber.d("FCM message: ${message.data}")

        val type = message.data[Constants.EXTRA_NOTIFICATION_TYPE]
        val title = message.notification?.title ?: message.data["title"] ?: "RaktaSetu"
        val body = message.notification?.body  ?: message.data["body"]  ?: ""
        val requestId = message.data["requestId"]

        when (type) {
            Constants.NOTIF_TYPE_URGENT_REQUEST ->
                showUrgentNotification(title, body, requestId)
            else ->
                showGeneralNotification(title, body)
        }
    }

    private fun showUrgentNotification(title: String, body: String, requestId: String?) {
        // Deep-link intent: opens MainActivity and navigates to the request detail
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            requestId?.let { putExtra(Constants.ARG_REQUEST_ID, it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_URGENT)
            .setSmallIcon(R.drawable.ic_splash_drop)
            .setContentTitle("🩸 $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun showGeneralNotification(title: String, body: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_splash_drop)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Urgent channel — high importance, shows heads-up
            NotificationChannel(
                CHANNEL_URGENT,
                "Urgent Blood Requests",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical blood donation requests in your area"
                enableLights(true)
                enableVibration(true)
            }.also { manager.createNotificationChannel(it) }

            // General channel
            NotificationChannel(
                CHANNEL_GENERAL,
                "General Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "General updates from RaktaSetu"
            }.also { manager.createNotificationChannel(it) }
        }
    }
}