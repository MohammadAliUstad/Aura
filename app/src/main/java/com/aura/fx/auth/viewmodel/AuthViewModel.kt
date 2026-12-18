package com.aura.fx.auth.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.fx.auth.repository.AuthRepository
import com.aura.fx.auth.repository.AuthUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    val available: Boolean = repository.available
    val user: StateFlow<AuthUser?> = repository.user

    private val _ui = MutableStateFlow(AuthUiState())
    val ui: StateFlow<AuthUiState> = _ui.asStateFlow()

    fun signInWithGoogle(activityContext: Context) = launchAuth { repository.signInWithGoogle(activityContext) }

    fun signInWithEmail(email: String, password: String, create: Boolean) {
        if (email.isBlank() || password.length < 6) {
            _ui.update { it.copy(error = "Enter an email and a password of at least 6 characters.") }
            return
        }
        launchAuth { repository.signInWithEmail(email, password, create) }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            repository.sendPasswordReset(email)
                .onSuccess { _ui.update { it.copy(isLoading = false, message = "Reset link sent to $email") } }
                .onFailure { e -> _ui.update { it.copy(isLoading = false, error = e.message) } }
        }
    }

    fun signOut() = repository.signOut()

    fun clearMessages() = _ui.update { it.copy(error = null, message = null) }

    private fun launchAuth(block: suspend () -> Result<AuthUser>) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            block()
                .onSuccess { _ui.update { it.copy(isLoading = false) } }
                .onFailure { e -> _ui.update { it.copy(isLoading = false, error = e.message ?: "Sign-in failed") } }
        }
    }
}
