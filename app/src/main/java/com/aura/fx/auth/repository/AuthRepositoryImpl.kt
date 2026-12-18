package com.aura.fx.auth.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.aura.fx.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber

class AuthRepositoryImpl(
    private val context: Context
) : AuthRepository {

    override val available: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private val auth: FirebaseAuth? = if (available) FirebaseAuth.getInstance() else null

    private val _user = MutableStateFlow(auth?.currentUser?.toAuthUser())
    override val user: StateFlow<AuthUser?> = _user.asStateFlow()

    init {
        auth?.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> = runCatching {
        val a = requireAuth()
        val clientId = context.getString(R.string.web_client_id)
        check(clientId.isNotBlank()) { "Add WEB_CLIENT_ID to local.properties to use Google sign-in." }
        val option = GetSignInWithGoogleOption.Builder(clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
        check(cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unexpected credential type"
        }
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        a.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await().user!!.toAuthUser()
    }.onFailure { Timber.w(it, "Google sign-in failed") }

    override suspend fun signInWithEmail(email: String, password: String, create: Boolean): Result<AuthUser> = runCatching {
        val a = requireAuth()
        val task = if (create) a.createUserWithEmailAndPassword(email.trim(), password)
        else a.signInWithEmailAndPassword(email.trim(), password)
        task.await().user!!.toAuthUser()
    }.onFailure { Timber.w(it, "Email sign-in failed") }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        requireAuth().sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    override fun signOut() {
        auth?.signOut()
    }

    private fun requireAuth(): FirebaseAuth =
        auth ?: error("Accounts aren't set up in this build yet (google-services.json is missing).")

    private fun FirebaseUser.toAuthUser() = AuthUser(uid, displayName, email)
}
