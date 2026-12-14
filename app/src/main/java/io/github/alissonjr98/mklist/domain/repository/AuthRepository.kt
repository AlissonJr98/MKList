package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthUser
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<AuthUser?>
    suspend fun signInWithEmail(email: String, password: String): AuthActionResult
    suspend fun signUpWithEmail(displayName: String, email: String, password: String): AuthActionResult
    suspend fun sendPasswordReset(email: String): AuthActionResult
    suspend fun signInWithGoogleIdToken(idToken: String): AuthActionResult
    fun signOut()
}
