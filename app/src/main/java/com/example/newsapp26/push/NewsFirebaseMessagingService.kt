package com.example.newsapp26.push

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class NewsFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var deviceRegistrar: DeviceRegistrar
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onNewToken(token: String) {
        Log.d(TAG, "onNewToken: ${token.take(12)}… (len=${token.length})")
        deviceRegistrar.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.d(
            TAG,
            "onMessageReceived from=${message.from} messageId=${message.messageId} " +
                "hasNotification=${message.notification != null} dataKeys=${message.data.keys}",
        )
        Log.d(
            TAG,
            "notification title=${message.notification?.title} body=${message.notification?.body}",
        )
        Log.d(TAG, "data=${message.data}")

        val data = message.data
        val subscriptionId = data["subscription_id"]
        val windowId = data["window_id"]
        if (subscriptionId.isNullOrBlank() || windowId.isNullOrBlank()) {
            Log.w(
                TAG,
                "Skipping local notification: missing subscription_id and/or window_id. " +
                    "If the app was in background, the system may still show a tray notification " +
                    "without calling this method for notification-payload messages.",
            )
            return
        }

        val title = message.notification?.title ?: data["title"] ?: "News alert"
        val body = message.notification?.body
            ?: data["body"]
            ?: "New matching stories"
        Log.d(TAG, "Showing notification title=$title sub=$subscriptionId window=$windowId")
        notificationHelper.showSubscriptionNotification(
            title = title,
            body = body,
            subscriptionId = subscriptionId,
            windowId = windowId,
            notificationId = windowId.hashCode(),
        )
    }

    companion object {
        const val TAG = "NewsFCM"
    }
}
