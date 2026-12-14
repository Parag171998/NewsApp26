package com.example.newsapp26

import android.app.Application
import android.util.Log
import com.example.newsapp26.BuildConfig
import com.example.newsapp26.push.DeviceRegistrar
import com.example.newsapp26.push.NewsFirebaseMessagingService
import com.example.newsapp26.push.NotificationHelper
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class NewsApplication : Application() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var deviceRegistrar: DeviceRegistrar

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannel()
        FirebaseCrashlytics.getInstance().setCustomKey(
            "backend",
            if (BuildConfig.USE_FAKE_BACKEND) "fake" else "real",
        )
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                Log.d(
                    NewsFirebaseMessagingService.TAG,
                    "Fetched FCM token: ${token.take(12)}… (len=${token.length})",
                )
                deviceRegistrar.onNewToken(token)
            }
            .addOnFailureListener {
                Log.e(NewsFirebaseMessagingService.TAG, "Failed to fetch FCM token", it)
                FirebaseCrashlytics.getInstance().recordException(it)
            }
    }
}
