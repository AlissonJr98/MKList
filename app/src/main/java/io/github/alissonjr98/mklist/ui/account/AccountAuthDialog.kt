package io.github.alissonjr98.mklist.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.data.firebase.GoogleSignInHelper
import io.github.alissonjr98.mklist.data.firebase.GoogleTokenResult
import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthErrorKind
import io.github.alissonjr98.mklist.domain.model.AuthUser
import kotlinx.coroutines.launch

@Composable
fun AccountAuthDialog(
    currentUser: AuthUser?,
    isSyncing: Boolean,
    onSignInEmail: suspend (String, String) -> AuthActionResult,
    onSignUpEmail: suspend (String, String, String) -> AuthActionResult,
    onResetPassword: suspend (String) -> AuthActionResult,
    onSignInGoogleToken: suspend (String) -> AuthActionResult,
    onSyncAllNow: suspend () -> Int,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    var isSignUp by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var isBusy by rememberSaveable { mutableStateOf(false) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isError by rememberSaveable { mutableStateOf(false) }

    fun mapError(kind: AuthErrorKind, detail: String?): String = when (kind) {
        AuthErrorKind.INVALID_EMAIL -> resources.getString(R.string.auth_error_invalid_email)
        AuthErrorKind.INVALID_CREDENTIALS -> resources.getString(R.string.auth_error_invalid_credentials)
        AuthErrorKind.EMAIL_ALREADY_IN_USE -> resources.getString(R.string.auth_error_email_in_use)
        AuthErrorKind.WEAK_PASSWORD -> resources.getString(R.string.auth_error_weak_password)
        AuthErrorKind.NETWORK_ERROR -> resources.getString(R.string.auth_error_network)
        AuthErrorKind.GOOGLE_NOT_CONFIGURED -> resources.getString(R.string.auth_error_google_not_configured)
        AuthErrorKind.CANCELLED -> resources.getString(R.string.auth_error_cancelled)
        AuthErrorKind.UNKNOWN -> detail?.takeIf { it.isNotBlank() }
            ?: resources.getString(R.string.auth_error_unknown)
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(
                    if (currentUser != null) R.string.account_signed_in_title else R.string.account_sign_in_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentUser != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = currentUser.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            currentUser.email?.let { userEmail ->
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                feedbackMessage = null
                                val count = onSyncAllNow()
                                isError = false
                                feedbackMessage = resources.getString(R.string.account_sync_done, count)
                                isBusy = false
                            }
                        },
                        enabled = !isBusy && !isSyncing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy || isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.account_sync_now_button))
                    }

                    OutlinedButton(
                        onClick = {
                            onSignOut()
                            onDismiss()
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.account_sign_out_button))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.account_optional_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                feedbackMessage = null
                                when (val tokenResult = GoogleSignInHelper.requestGoogleIdToken(context)) {
                                    is GoogleTokenResult.Token -> {
                                        when (val authRes = onSignInGoogleToken(tokenResult.idToken)) {
                                            is AuthActionResult.Success -> onDismiss()
                                            is AuthActionResult.Failure -> {
                                                isError = true
                                                feedbackMessage = mapError(authRes.kind, authRes.detail)
                                            }
                                        }
                                    }
                                    is GoogleTokenResult.Error -> {
                                        isError = true
                                        feedbackMessage = mapError(tokenResult.kind, tokenResult.detail)
                                    }
                                }
                                isBusy = false
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.account_google_button))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.account_or_email),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isSignUp,
                            onClick = {
                                isSignUp = false
                                feedbackMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text(stringResource(R.string.account_tab_login))
                        }
                        SegmentedButton(
                            selected = isSignUp,
                            onClick = {
                                isSignUp = true
                                feedbackMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text(stringResource(R.string.account_tab_signup))
                        }
                    }

                    if (isSignUp) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60) },
                            label = { Text(stringResource(R.string.account_name_label)) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(120) },
                        label = { Text(stringResource(R.string.account_email_label)) },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(64) },
                        label = { Text(stringResource(R.string.account_password_label)) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                feedbackMessage = null
                                val res = if (isSignUp) {
                                    onSignUpEmail(displayName, email, password)
                                } else {
                                    onSignInEmail(email, password)
                                }
                                when (res) {
                                    is AuthActionResult.Success -> onDismiss()
                                    is AuthActionResult.Failure -> {
                                        isError = true
                                        feedbackMessage = mapError(res.kind, res.detail)
                                    }
                                }
                                isBusy = false
                            }
                        },
                        enabled = !isBusy && email.isNotBlank() && password.length >= 6,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            stringResource(
                                if (isSignUp) R.string.account_create_button else R.string.account_login_button
                            )
                        )
                    }

                    if (!isSignUp) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    when (val res = onResetPassword(email)) {
                                        is AuthActionResult.Success -> {
                                            isError = false
                                            feedbackMessage = resources.getString(R.string.account_reset_sent)
                                        }
                                        is AuthActionResult.Failure -> {
                                            isError = true
                                            feedbackMessage = mapError(res.kind, res.detail)
                                        }
                                    }
                                    isBusy = false
                                }
                            },
                            enabled = !isBusy && email.contains("@"),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(stringResource(R.string.account_forgot_password))
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
