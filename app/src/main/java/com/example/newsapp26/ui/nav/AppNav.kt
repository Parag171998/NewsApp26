package com.example.newsapp26.ui.nav

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.newsapp26.ui.debug.DebugScreen
import com.example.newsapp26.ui.feed.FeedScreen
import com.example.newsapp26.ui.push.WindowMatchesScreen
import com.example.newsapp26.ui.story.StoryDetailScreen
import com.example.newsapp26.ui.subs.SubscriptionDetailScreen
import com.example.newsapp26.ui.subs.SubscriptionEditorScreen
import com.example.newsapp26.ui.subs.SubscriptionsListScreen

object Routes {
    const val FEED = "feed"
    const val SUBSCRIPTIONS = "subscriptions"
    const val DEBUG = "debug"
    const val STORY = "story/{activityKey}?subscriptionId={subscriptionId}"
    const val SUB_DETAIL = "subscription/{subscriptionId}"
    const val SUB_EDIT = "subscription_edit/{subscriptionId}"
    const val WINDOW = "window/{subscriptionId}/{windowId}"

    fun story(activityKey: String, subscriptionId: String? = null): String {
        val encoded = Uri.encode(activityKey)
        return if (subscriptionId.isNullOrBlank()) {
            "story/$encoded?subscriptionId="
        } else {
            "story/$encoded?subscriptionId=$subscriptionId"
        }
    }

    fun subDetail(id: String) = "subscription/$id"
    fun subEdit(id: String) = "subscription_edit/$id"
    fun window(subscriptionId: String, windowId: String) = "window/$subscriptionId/$windowId"
}

@Composable
fun AppNav(
    pendingSubscriptionId: String?,
    pendingWindowId: String?,
    onDeepLinkConsumed: () -> Unit,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(pendingSubscriptionId, pendingWindowId) {
        if (!pendingSubscriptionId.isNullOrBlank() && !pendingWindowId.isNullOrBlank()) {
            navController.navigate(Routes.window(pendingSubscriptionId, pendingWindowId)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    val showBottomBar = currentRoute in setOf(Routes.FEED, Routes.SUBSCRIPTIONS, Routes.DEBUG)

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.FEED,
                        onClick = {
                            navController.navigate(Routes.FEED) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Newspaper, contentDescription = null) },
                        label = { Text("Feed") },
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SUBSCRIPTIONS,
                        onClick = {
                            navController.navigate(Routes.SUBSCRIPTIONS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        label = { Text("Alerts") },
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.DEBUG,
                        onClick = {
                            navController.navigate(Routes.DEBUG) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.BugReport, contentDescription = null) },
                        label = { Text("Debug") },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.FEED,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.FEED) {
                FeedScreen(onOpenStory = { key -> navController.navigate(Routes.story(key)) })
            }
            composable(Routes.SUBSCRIPTIONS) {
                SubscriptionsListScreen(
                    onOpenDetail = { id -> navController.navigate(Routes.subDetail(id)) },
                    onOpenEdit = { id -> navController.navigate(Routes.subEdit(id)) },
                    onOpenCreate = { navController.navigate(Routes.subEdit("new")) },
                )
            }
            composable(Routes.DEBUG) {
                DebugScreen()
            }
            composable(
                route = Routes.STORY,
                arguments = listOf(
                    navArgument("activityKey") { type = NavType.StringType },
                    navArgument("subscriptionId") {
                        type = NavType.StringType
                        defaultValue = ""
                        nullable = true
                    },
                ),
            ) {
                StoryDetailScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.SUB_DETAIL,
                arguments = listOf(navArgument("subscriptionId") { type = NavType.StringType }),
            ) {
                SubscriptionDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenMatch = { subId, key -> navController.navigate(Routes.story(key, subId)) },
                    onEdit = { id -> navController.navigate(Routes.subEdit(id)) },
                )
            }
            composable(
                route = Routes.SUB_EDIT,
                arguments = listOf(navArgument("subscriptionId") { type = NavType.StringType }),
            ) {
                SubscriptionEditorScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        Log.d("DebugAlerts", "onSaved → popBackStack + navigate subscriptions (launchSingleTop)")
                        navController.popBackStack()
                        navController.navigate(Routes.SUBSCRIPTIONS) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = Routes.WINDOW,
                arguments = listOf(
                    navArgument("subscriptionId") { type = NavType.StringType },
                    navArgument("windowId") { type = NavType.StringType },
                ),
            ) {
                WindowMatchesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenStory = { key -> navController.navigate(Routes.story(key)) },
                )
            }
        }
    }
}
