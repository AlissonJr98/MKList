package io.github.alissonjr98.mklist.data.firebase

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.github.alissonjr98.mklist.domain.model.AuthErrorKind

sealed interface GoogleTokenResult {
    data class Token(val idToken: String) : GoogleTokenResult
    data class Error(val kind: AuthErrorKind, val detail: String? = null) : GoogleTokenResult
}

/**
 * Helper moderno de login com Google via AndroidX Credential Manager.
 * Le `default_web_client_id` gerado automaticamente pelo plugin google-services quando
 * o provedor Google esta ativado no Firebase Console.
 */
object GoogleSignInHelper {

    suspend fun requestGoogleIdToken(activityContext: Context): GoogleTokenResult {
        val webClientId = resolveDefaultWebClientId(activityContext)
        if (webClientId.isNullOrBlank()) {
            return GoogleTokenResult.Error(AuthErrorKind.GOOGLE_NOT_CONFIGURED)
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleTokenResult.Token(googleCred.idToken)
            } else {
                GoogleTokenResult.Error(AuthErrorKind.UNKNOWN, "Unsupported credential type")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleTokenResult.Error(AuthErrorKind.CANCELLED)
        } catch (t: Throwable) {
            GoogleTokenResult.Error(AuthErrorKind.UNKNOWN, t.localizedMessage)
        }
    }

    private fun resolveDefaultWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
