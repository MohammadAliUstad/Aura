package com.aura.fx.auth.repository

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

data class AuthUser(val uid: String, val name: String?, val email: String?)

/**
 * Signing in is optional: every effect works offline without an account. An account adds
 * backup, presets that follow you to a new phone, and sharing looks to the store.
 */
interface AuthRepository {
    /** False until app/google-services.json is added (Firebase isn't configured). */
    val available: Boolean
    val user: StateFlow<AuthUser?>

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser>
    suspend fun signInWithEmail(email: String, password: String, create: Boolean): Result<AuthUser>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    fun signOut()
}
