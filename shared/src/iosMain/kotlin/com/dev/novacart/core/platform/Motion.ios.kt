package com.dev.novacart.core.platform

import androidx.compose.runtime.Composable
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/** Reads iOS Settings → Accessibility → Motion → Reduce Motion. */
@Composable
actual fun platformReducedMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
