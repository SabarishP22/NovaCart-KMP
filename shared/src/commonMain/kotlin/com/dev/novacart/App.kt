package com.dev.novacart

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.platform.platformReducedMotion
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.usecase.PreferencesUseCase
import com.dev.novacart.navigation.NovaRoot
import org.koin.compose.koinInject

/**
 * Shared entry point for Android and iOS. Configures Coil (Ktor network fetcher,
 * cross-fade on load), resolves the theme from preferences and hosts [NovaRoot].
 */
@Composable
fun App() {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
    }
    val preferences by koinInject<PreferencesUseCase>().invoke().collectAsState()
    val dark = when (preferences.theme) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    NovaTheme(dark = dark, reducedMotion = platformReducedMotion()) {
        Surface(Modifier.fillMaxSize(), color = NovaTheme.colors.background) {
            NovaRoot()
        }
    }
}
