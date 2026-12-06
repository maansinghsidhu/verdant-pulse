package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.platform.AuthProviderKind
import io.appfactory.verdantpulse.platform.DeleteAccountResult
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_logout_confirm"),
        title = {
            Text(stringResource(R.string.account_logout_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                text = stringResource(R.string.account_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                modifier = Modifier.testTag("btn_confirm_logout"),
            ) {
                Text(stringResource(R.string.settings_log_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_keep_signed_in)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountTwoStepDialog(
    email: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
    onShowStatus: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_delete_account"),
        title = {
            Text(
                text =
                stringResource(
                    if (step == 1) R.string.account_delete_title_step1 else R.string.account_delete_title_step2,
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step == 1) {
                    Text(
                        text = stringResource(R.string.account_delete_body_step1, email),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.account_delete_body_step2),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(
                    onClick = {
                        if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.STUDIO_DELETE_ACCOUNT_URL)) {
                            onShowStatus(context.getString(R.string.settings_error_no_browser))
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_dialog_delete_account_web"),
                ) {
                    Text(stringResource(R.string.account_delete_web_link))
                }
            }
        },
        confirmButton = {
            DeleteAccountConfirmButton(
                step = step,
                isBusy = isBusy,
                onAdvanceStep = { step = 2 },
                onConfirmPermanentDelete = onConfirmPermanentDelete,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun DeleteAccountConfirmButton(
    step: Int,
    isBusy: Boolean,
    onAdvanceStep: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
) {
    val errorColors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        )
    if (step == 1) {
        Button(
            onClick = onAdvanceStep,
            colors = errorColors,
            modifier = Modifier.testTag("btn_delete_account_step1"),
        ) {
            Text(stringResource(R.string.action_continue))
        }
    } else {
        Button(
            onClick = onConfirmPermanentDelete,
            enabled = !isBusy,
            colors = errorColors,
            modifier = Modifier.testTag("btn_delete_account_confirm"),
        ) {
            Text(
                stringResource(
                    if (isBusy) R.string.account_deleting else R.string.account_permanently_delete,
                ),
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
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
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_reauth_delete"),
        title = {
            Text(stringResource(R.string.account_reauth_title), style = MaterialTheme.typography.headlineSmall)
        },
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
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel)) }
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
                label = { Text(stringResource(R.string.account_reauth_current_password)) },
                visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleVisible) {
                        Icon(
                            imageVector =
                            if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription =
                            stringResource(
                                if (passwordVisible) R.string.auth_password_hide else R.string.auth_password_show,
                            ),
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
            Text(
                stringResource(
                    if (isBusy) R.string.account_reauth_verifying else R.string.account_reauth_google_delete,
                ),
            )
        }
    } else {
        Button(
            onClick = onConfirmPassword,
            enabled = !isBusy && password.isNotBlank(),
            colors = colors,
            modifier = Modifier.testTag("btn_reauth_password_confirm"),
        ) {
            Text(
                stringResource(
                    if (isBusy) R.string.account_reauth_verifying else R.string.account_reauth_verify_delete,
                ),
            )
        }
    }
}
