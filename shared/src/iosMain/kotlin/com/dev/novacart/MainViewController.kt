package com.dev.novacart

import androidx.compose.ui.window.ComposeUIViewController
import com.dev.novacart.data.local.iosPlatformModule
import com.dev.novacart.di.initNovaCart
import platform.UIKit.UIViewController

/** iOS entry point called from SwiftUI: starts Koin and hosts the shared Compose UI. */
fun MainViewController(): UIViewController {
    initNovaCart(iosPlatformModule())
    return ComposeUIViewController { App() }
}
