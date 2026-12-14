package io.github.alissonjr98.mklist.domain.model

data class AuthUser(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String? = null
) {
    val shortName: String
        get() = displayName.trim()
            .substringBefore(" ")
            .ifBlank { email?.substringBefore("@") ?: "Usuário" }
            .take(20)
}

enum class AuthErrorKind {
    INVALID_EMAIL,
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    NETWORK_ERROR,
    GOOGLE_NOT_CONFIGURED,
    CANCELLED,
    UNKNOWN
}

sealed interface AuthActionResult {
    data class Success(val user: AuthUser?) : AuthActionResult
    data class Failure(val kind: AuthErrorKind, val detail: String? = null) : AuthActionResult
}
