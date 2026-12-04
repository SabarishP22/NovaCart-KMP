package com.dev.novacart.feature.entry

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.SessionState
import com.dev.novacart.domain.usecase.ObserveSessionUseCase
import com.dev.novacart.domain.usecase.ResetPasswordUseCase
import com.dev.novacart.domain.usecase.SignInUseCase
import com.dev.novacart.domain.usecase.SignUpUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Decides which top-level flow is visible: splash, onboarding, auth or the shop. */
class SessionViewModel(private val session: ObserveSessionUseCase) : NovaViewModel() {
    val state: StateFlow<SessionState> = session().stateInVm(SessionState())

    /** Marks onboarding as seen. */
    fun completeOnboarding() {
        viewModelScope.launch { session.completeOnboarding() }
    }
}

/** Sign-in form state. */
data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

/** Handles email, demo and guest sign-in. */
class SignInViewModel(private val signIn: SignInUseCase) : NovaViewModel() {
    private val _state = MutableStateFlow(SignInUiState())
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    /** Updates the email field and clears any error. */
    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }

    /** Updates the password field and clears any error. */
    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }

    /** Signs in with the typed credentials. */
    fun submit() = authenticate(_state.value.email, _state.value.password)

    /** Fills and submits the demo credentials. */
    fun demo() {
        _state.update { it.copy(email = CommercePolicy.DEMO_EMAIL, password = CommercePolicy.DEMO_PASSWORD, error = null) }
        authenticate(CommercePolicy.DEMO_EMAIL, CommercePolicy.DEMO_PASSWORD)
    }

    /** Continues without an account. */
    fun guest() {
        viewModelScope.launch { signIn.asGuest() }
    }

    /** Runs the sign-in use case and maps the result into UI state. */
    private fun authenticate(email: String, password: String) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val result = signIn(email, password)) {
                AuthResult.Success -> _state.update { it.copy(loading = false) }
                is AuthResult.Failure -> _state.update { it.copy(loading = false, error = result.message) }
            }
        }
    }
}

/** Sign-up form state, including a live password strength score (0–4). */
data class SignUpUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val strength: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
)

/** Creates a local account. */
class SignUpViewModel(private val signUp: SignUpUseCase) : NovaViewModel() {
    private val _state = MutableStateFlow(SignUpUiState())
    val state: StateFlow<SignUpUiState> = _state.asStateFlow()

    /** Updates the name field. */
    fun onName(value: String) = _state.update { it.copy(name = value, error = null) }

    /** Updates the email field. */
    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }

    /** Updates the password field and recomputes its strength. */
    fun onPassword(value: String) = _state.update { it.copy(password = value, strength = signUp.strength(value), error = null) }

    /** Submits the form. */
    fun submit() {
        val current = _state.value
        if (current.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val result = signUp(current.name, current.email, current.password)) {
                AuthResult.Success -> _state.update { it.copy(loading = false) }
                is AuthResult.Failure -> _state.update { it.copy(loading = false, error = result.message) }
            }
        }
    }
}

/** Password reset form state. */
data class ForgotUiState(val email: String = "", val loading: Boolean = false, val message: String? = null)

/** Simulated password reset. */
class ForgotPasswordViewModel(private val reset: ResetPasswordUseCase) : NovaViewModel() {
    private val _state = MutableStateFlow(ForgotUiState())
    val state: StateFlow<ForgotUiState> = _state.asStateFlow()

    /** Updates the email field. */
    fun onEmail(value: String) = _state.update { it.copy(email = value, message = null) }

    /** Requests the reset and shows the outcome. */
    fun submit() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val message = when (val result = reset(_state.value.email)) {
                AuthResult.Success -> "If this were a live service, a reset link would be on its way."
                is AuthResult.Failure -> result.message
            }
            _state.update { it.copy(loading = false, message = message) }
        }
    }
}
