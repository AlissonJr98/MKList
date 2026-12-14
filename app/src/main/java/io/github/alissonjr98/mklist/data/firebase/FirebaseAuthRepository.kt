package io.github.alissonjr98.mklist.data.firebase

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthErrorKind
import io.github.alissonjr98.mklist.domain.model.AuthUser
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val currentUser: StateFlow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toDomain())
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser?.toDomain())
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = firebaseAuth.currentUser?.toDomain()
    )

    override suspend fun signInWithEmail(email: String, password: String): AuthActionResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return AuthActionResult.Failure(AuthErrorKind.INVALID_EMAIL)
        }
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val domainUser = result.user?.toDomain()
            if (domainUser != null) upsertUserProfile(domainUser)
            AuthActionResult.Success(domainUser)
        } catch (t: Throwable) {
            mapAuthException(t)
        }
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String
    ): AuthActionResult {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(60)
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return AuthActionResult.Failure(AuthErrorKind.INVALID_EMAIL)
        }
        if (password.length < 6) {
            return AuthActionResult.Failure(AuthErrorKind.WEAK_PASSWORD)
        }
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val firebaseUser = result.user
            if (firebaseUser != null && cleanName.isNotEmpty()) {
                val profile = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                runCatching { firebaseUser.updateProfile(profile).await() }
            }
            val domainUser = firebaseUser?.toDomain()?.let {
                if (cleanName.isNotEmpty()) it.copy(displayName = cleanName) else it
            }
            if (domainUser != null) upsertUserProfile(domainUser)
            AuthActionResult.Success(domainUser)
        } catch (t: Throwable) {
            mapAuthException(t)
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthActionResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return AuthActionResult.Failure(AuthErrorKind.INVALID_EMAIL)
        }
        return try {
            firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
            AuthActionResult.Success(null)
        } catch (t: Throwable) {
            mapAuthException(t)
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthActionResult {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val domainUser = result.user?.toDomain()
            if (domainUser != null) upsertUserProfile(domainUser)
            AuthActionResult.Success(domainUser)
        } catch (t: Throwable) {
            mapAuthException(t)
        }
    }

    override fun signOut() {
        firebaseAuth.signOut()
    }

    private suspend fun upsertUserProfile(user: AuthUser) {
        runCatching {
            val data = mapOf(
                "displayName" to user.displayName.take(80),
                "email" to (user.email ?: "").take(160),
                "updatedAtEpochMs" to System.currentTimeMillis()
            )
            firestore.collection("users").document(user.uid).set(data).await()
        }
    }

    private fun mapAuthException(t: Throwable): AuthActionResult.Failure {
        val kind = when (t) {
            is FirebaseAuthWeakPasswordException -> AuthErrorKind.WEAK_PASSWORD
            is FirebaseAuthUserCollisionException -> AuthErrorKind.EMAIL_ALREADY_IN_USE
            is FirebaseAuthInvalidCredentialsException,
            is FirebaseAuthInvalidUserException -> AuthErrorKind.INVALID_CREDENTIALS
            is FirebaseNetworkException -> AuthErrorKind.NETWORK_ERROR
            else -> AuthErrorKind.UNKNOWN
        }
        return AuthActionResult.Failure(kind, t.localizedMessage)
    }

    private fun FirebaseUser.toDomain(): AuthUser = AuthUser(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")
            ?: "Usuário",
        email = email,
        photoUrl = photoUrl?.toString()
    )
}
