package com.example.newsapp26

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.newsapp26.push.NotificationHelper
import com.example.newsapp26.ui.nav.AppNav
import com.example.newsapp26.ui.theme.NewsApp26Theme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val deepLinkSubscriptionId = mutableStateOf<String?>(null)
    private val deepLinkWindowId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeDeepLink(intent)
        setContent {
            NewsApp26Theme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        NotificationPermissionBanner()
                        AppNav(
                            pendingSubscriptionId = deepLinkSubscriptionId.value,
                            pendingWindowId = deepLinkWindowId.value,
                            onDeepLinkConsumed = {
                                deepLinkSubscriptionId.value = null
                                deepLinkWindowId.value = null
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeDeepLink(intent)
    }

    private fun consumeDeepLink(intent: Intent?) {
        val subId = intent?.getStringExtra(NotificationHelper.EXTRA_SUBSCRIPTION_ID)
            ?: intent?.getStringExtra("subscription_id")
        val windowId = intent?.getStringExtra(NotificationHelper.EXTRA_WINDOW_ID)
            ?: intent?.getStringExtra("window_id")
        Log.d(
            "NewsFCM",
            "consumeDeepLink action=${intent?.action} extras=${intent?.extras?.keySet()} " +
                "sub=$subId window=$windowId",
        )
        if (!subId.isNullOrBlank() && !windowId.isNullOrBlank()) {
            deepLinkSubscriptionId.value = subId
            deepLinkWindowId.value = windowId
            Log.d("NewsFCM", "Deep link accepted → window matches screen")
        } else {
            Log.d("NewsFCM", "No deep-link IDs on intent (open feed as usual)")
        }
    }
}

@Composable
private fun NotificationPermissionBanner() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        granted = isGranted
        denied = !isGranted
    }

    LaunchedEffect(Unit) {
        if (!granted && !denied) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (!granted) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                if (denied) {
                    "Notifications are off. You can enable them in system settings to receive subscription alerts."
                } else {
                    "This app needs notification permission for subscription alerts."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (denied) {
                Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("Try again")
                }
            }
        }
    }
}
