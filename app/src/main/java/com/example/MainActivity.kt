package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhub.shopping.data.remote.configureAppCheck
import com.dealhub.shopping.navigation.ClikDealzApp
import com.dealhub.shopping.notifications.ClikDealzMessagingService
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingNotificationRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase App Check BEFORE rendering UI or instantiating ViewModels / Firebase.ai
        configureAppCheck(this, intent)
        extractNotificationRoute(intent)
        enableEdgeToEdge()
        setContent {
            val targetRoute by pendingNotificationRoute.collectAsStateWithLifecycle()
            ClikDealzApp(
                pendingNotificationRoute = targetRoute,
                onConsumeNotificationRoute = { pendingNotificationRoute.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationRoute(intent)
    }

    private fun extractNotificationRoute(intent: Intent?) {
        val route = intent?.getStringExtra(ClikDealzMessagingService.EXTRA_TARGET_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingNotificationRoute.value = route
        }
    }
}
