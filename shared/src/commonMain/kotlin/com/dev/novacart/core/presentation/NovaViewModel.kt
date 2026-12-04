package com.dev.novacart.core.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A one-off message for the snackbar, optionally with an action such as "Undo". */
data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * Base class for every ViewModel in the app (MVVM).
 *
 * - Screen state is exposed as an immutable [StateFlow] built with [stateInVm].
 * - One-off events (toasts, undo prompts) go through [messages], a channel that
 *   delivers each event exactly once, so rotation never replays a snackbar.
 */
abstract class NovaViewModel : ViewModel() {
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)

    /** One-off messages for the screen to show. */
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()

    /** Queues a plain snackbar message. */
    protected fun showMessage(text: String) {
        _messages.trySend(UiMessage(text))
    }

    /** Queues a snackbar message with an action button. */
    protected fun showMessage(text: String, actionLabel: String, onAction: () -> Unit) {
        _messages.trySend(UiMessage(text, actionLabel, onAction))
    }

    /** Converts a cold flow into screen state that survives brief configuration changes. */
    protected fun <T> Flow<T>.stateInVm(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)
}

/** App-wide snackbar host, provided once at the root so any screen can show messages. */
val LocalSnackbarHost = staticCompositionLocalOf { SnackbarHostState() }

/** Collects [viewModel]'s one-off messages and shows them in the shared snackbar. */
@Composable
fun CollectMessages(viewModel: NovaViewModel) {
    val host = LocalSnackbarHost.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            launch {
                host.currentSnackbarData?.dismiss()
                val result = host.showSnackbar(
                    message = message.text,
                    actionLabel = message.actionLabel,
                    duration = if (message.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
            }
        }
    }
}
