package com.dev.novacart.core.platform

import androidx.compose.runtime.Composable

/** True when the user asked the OS to reduce motion; every animation in the app checks this. */
@Composable
expect fun platformReducedMotion(): Boolean
