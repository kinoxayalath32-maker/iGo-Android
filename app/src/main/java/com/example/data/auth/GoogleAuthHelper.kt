package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.i18n.AppErrorCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Failure(val errorCodeOrMessage: String) : GoogleSignInOutcome
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    suspend fun attemptAutoSignIn(activity: Activity): FirebaseUser? {
        val current = FirebaseAuth.getInstance().currentUser
        if (current != null) return current

        return try {
            val serverClientId = activity.getString(R.string.default_web_client_id)
            if (serverClientId.isBlank()) return null

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdCredential.idToken, null)
                val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                authResult.user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (_: GetCredentialCancellationException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogle(activity: Activity): GoogleSignInOutcome {
        val serverClientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            Log.e(TAG, "Missing default_web_client_id", e)
            ""
        }
        if (serverClientId.isBlank()) {
            return GoogleSignInOutcome.Failure(AppErrorCodes.GOOGLE_SIGN_IN_FAILED)
        }

        val credentialManager = CredentialManager.create(activity)

        return try {
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            authenticateWithRequest(activity, credentialManager, primaryRequest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: Exception) {
            val shouldTryAccountSheetFallback = e is NoCredentialException ||
                e is GetCredentialUnsupportedException ||
                e is GetCredentialProviderConfigurationException
            if (!shouldTryAccountSheetFallback) {
                Log.e(TAG, "Google Sign-In failed: ${e.message}", e)
                val msg = (e as? GetCredentialException)?.localizedMessage ?: e.localizedMessage
                return GoogleSignInOutcome.Failure(
                    msg?.takeIf { it.isNotBlank() } ?: AppErrorCodes.GOOGLE_SIGN_IN_FAILED
                )
            }

            Log.w(TAG, "Primary SignInWithGoogleOption unavailable (${e.javaClass.simpleName}), trying GetGoogleIdOption", e)
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(serverClientId)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                authenticateWithRequest(activity, credentialManager, fallbackRequest)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ce: GetCredentialCancellationException) {
                Log.w(TAG, "Fallback Google Sign-In cancelled or dismissed: ${ce.message}", ce)
                GoogleSignInOutcome.Cancelled
            } catch (ne: NoCredentialException) {
                Log.w(TAG, "No Google accounts available on device", ne)
                GoogleSignInOutcome.Failure(AppErrorCodes.NO_GOOGLE_ACCOUNT_ON_DEVICE)
            } catch (fe: Exception) {
                Log.e(TAG, "Fallback Google Sign-In failed: ${fe.message}", fe)
                val msg = (fe as? GetCredentialException)?.localizedMessage ?: fe.localizedMessage
                GoogleSignInOutcome.Failure(
                    msg?.takeIf { it.isNotBlank() } ?: AppErrorCodes.GOOGLE_SIGN_IN_FAILED
                )
            }
        }
    }

    private suspend fun authenticateWithRequest(
        activity: Activity,
        credentialManager: CredentialManager,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
        val result = credentialManager.getCredential(
            request = request,
            context = activity
        )
        val credential = result.credential
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdCredential.idToken, null)
            val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
            val user = authResult.user
            if (user != null) {
                GoogleSignInOutcome.Success(user)
            } else {
                GoogleSignInOutcome.Failure(AppErrorCodes.GOOGLE_SIGN_IN_FAILED)
            }
        } else {
            GoogleSignInOutcome.Failure(AppErrorCodes.GOOGLE_SIGN_IN_FAILED)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {
                // Ignore if no active credential state exists
            }
            FirebaseAuth.getInstance().signOut()
        }
    }
}
