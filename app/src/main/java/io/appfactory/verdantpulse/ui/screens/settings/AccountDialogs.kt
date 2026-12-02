package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.platform.AuthProviderKind
import io.appfactory.verdantpulse.platform.DeleteAccountResult

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out of Cloud Sync?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text =
                "Your local plants, rooms, and care logs stay safe on this device. " +
                    "Cloud backup sync will pause until you sign in again.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                modifier = Modifier.testTag("btn_confirm_logout"),
            ) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Signed In") }
        },
    )
}

@Composable
fun DeleteAccountTwoStepDialog(
    email: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (step == 1) "Delete Cloud Account?" else "Final Confirmation",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step == 1) {
                    Text(
                        text =
                        "This permanently deletes your VerdantPulse cloud account ($email) and all synced " +
                            "cloud backups and preferences. Your local on-device plants remain safe.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text =
                        "Your cloud account and synced backups cannot be recovered after deletion. " +
                            "Tap Permanently Delete to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("btn_delete_account_step1"),
                ) {
                    Text("Continue")
                }
            } else {
                Button(
                    onClick = onConfirmPermanentDelete,
                    enabled = !isBusy,
                    colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("btn_delete_account_confirm"),
                ) {
                    Text(if (isBusy) "Deleting..." else "Permanently Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ReauthForDeleteDialog(
    pending: DeleteAccountResult.RequiresRecentLogin,
    activity: Activity?,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onReauthGoogle: (Activity?) -> Unit,
    onReauthPassword: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Verify Your Sign-In", style = MaterialTheme.typography.headlineSmall) },
        text = {
            ReauthDialogBody(
                pending = pending,
                password = password,
                passwordVisible = passwordVisible,
                errorMessage = errorMessage,
                onPasswordChange = { password = it },
                onToggleVisible = { passwordVisible = !passwordVisible },
            )
        },
        confirmButton = {
            ReauthConfirmButton(
                pending = pending,
                password = password,
                isBusy = isBusy,
                onConfirmGoogle = { onReauthGoogle(activity) },
                onConfirmPassword = { onReauthPassword(password) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        },
    )
}

@Composable
private fun ReauthDialogBody(
    pending: DeleteAccountResult.RequiresRecentLogin,
    password: String,
    passwordVisible: Boolean,
    errorMessage: String?,
    onPasswordChange: (String) -> Unit,
    onToggleVisible: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(pending.message, style = MaterialTheme.typography.bodyMedium)
        if (pending.providerKind != AuthProviderKind.GOOGLE) {
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text("Current password") },
                visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleVisible) {
                        Icon(
                            imageVector =
                            if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_reauth_password"),
            )
        }
        errorMessage?.let { err ->
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun ReauthConfirmButton(
    pending: DeleteAccountResult.RequiresRecentLogin,
    password: String,
    isBusy: Boolean,
    onConfirmGoogle: () -> Unit,
    onConfirmPassword: () -> Unit,
) {
    val colors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        )
    if (pending.providerKind == AuthProviderKind.GOOGLE) {
        Button(onClick = onConfirmGoogle, enabled = !isBusy, colors = colors) {
            Text(if (isBusy) "Verifying..." else "Verify with Google & Delete")
        }
    } else {
        Button(
            onClick = onConfirmPassword,
            enabled = !isBusy && password.isNotBlank(),
            colors = colors,
            modifier = Modifier.testTag("btn_reauth_password_confirm"),
        ) {
            Text(if (isBusy) "Verifying..." else "Verify & Delete")
        }
    }
}
