package com.dev.novacart

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dev.novacart.navigation.handleDeepLink

/** Single-activity host for the shared Compose UI. Forwards `novacart://` links to the shared router. */
class MainActivity : ComponentActivity() {
    /** Enables edge-to-edge drawing, sets the Compose content and handles a launch deep link. */
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) forwardDeepLink(intent)
        addOnNewIntentListener { newIntent -> forwardDeepLink(newIntent) }
        setContent {
            App()
        }
    }

    /** Passes the intent's data URI (if any) to the shared deep-link bus. */
    private fun forwardDeepLink(intent: Intent?) {
        intent?.dataString?.let(::handleDeepLink)
    }
}
