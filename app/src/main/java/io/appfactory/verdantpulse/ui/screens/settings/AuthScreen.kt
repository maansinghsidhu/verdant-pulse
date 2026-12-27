package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.HerbariumConservatoryCrest
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    uiState: SettingsUiState,
    onContinueWithGoogle: (Activity?) -> Unit,
    onSignInWithEmail: (String, String) -> Unit,
    onCreateAccountWithEmail: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onDismissMessages: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    var email by rememberSaveable { mutableStateOf("") }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text =
                        stringResource(
                            if (uiState.supportsCloudAccounts) {
                                R.string.auth_title_cloud
                            } else {
                                R.string.auth_title_offline
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onContinueOffline, modifier = Modifier.testTag("btn_auth_back")) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        AuthContentBody(
            uiState = uiState,
            email = email,
            onEmailChange = { email = it },
            onGoogleClick = { onContinueWithGoogle(activity) },
            onSignInWithEmail = onSignInWithEmail,
            onCreateAccountWithEmail = onCreateAccountWithEmail,
            onForgotPasswordClick = { showForgotDialog = true },
            onDismissMessages = onDismissMessages,
            onContinueOffline = onContinueOffline,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onSendReset = { resetEmail ->
                onSendPasswordReset(resetEmail)
                showForgotDialog = false
            },
        )
    }
}

@Composable
private fun AuthContentBody(
    uiState: SettingsUiState,
    email: String,
    onEmailChange: (String) -> Unit,
    onGoogleClick: () -> Unit,
    onSignInWithEmail: (String, String) -> Unit,
    onCreateAccountWithEmail: (String, String, String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onDismissMessages: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthHeroCard(supportsCloud = uiState.supportsCloudAccounts)
        if (!uiState.supportsCloudAccounts) {
            FossOfflinePrivacyCard(onReturn = onContinueOffline)
        } else {
            AuthFeedbackBanners(
                errorMessage = uiState.authErrorMessage,
                resetMessage = uiState.passwordResetMessage,
                onDismiss = onDismissMessages,
            )
            GoogleAndEmailCard(
                email = email,
                onEmailChange = onEmailChange,
                authBusy = uiState.authBusy,
                onGoogleClick = onGoogleClick,
                onSignInWithEmail = onSignInWithEmail,
                onCreateAccountWithEmail = onCreateAccountWithEmail,
                onForgotPasswordClick = onForgotPasswordClick,
                onDismissMessages = onDismissMessages,
            )
            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_continue_offline"),
            ) {
                Icon(Icons.Outlined.CloudOff, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.auth_continue_offline),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AuthHeroCard(supportsCloud: Boolean) {
    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        HerbariumConservatoryCrest()
        Text(
            text =
            stringResource(
                if (supportsCloud) R.string.auth_hero_cloud_title else R.string.auth_hero_offline_title,
            ),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text =
            stringResource(
                if (supportsCloud) R.string.auth_hero_cloud_body else R.string.auth_hero_offline_body,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AuthFeedbackBanners(errorMessage: String?, resetMessage: String?, onDismiss: () -> Unit) {
    errorMessage?.let { err ->
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.action_dismiss)) }
            }
        }
    }
    resetMessage?.let { msg ->
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun GoogleAndEmailCard(
    email: String,
    onEmailChange: (String) -> Unit,
    authBusy: Boolean,
    onGoogleClick: () -> Unit,
    onSignInWithEmail: (String, String) -> Unit,
    onCreateAccountWithEmail: (String, String, String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onDismissMessages: () -> Unit,
) {
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    HerbariumCard {
        Button(
            onClick = onGoogleClick,
            enabled = !authBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_google_signin"),
        ) {
            if (authBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                stringResource(R.string.auth_continue_google),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AuthDividerRow()
        AuthModeToggleRow(
            isCreateAccount = isCreateAccount,
            onToggleMode = {
                isCreateAccount = it
                onDismissMessages()
            },
        )
        EmailPasswordFormFields(
            isCreateAccount = isCreateAccount,
            displayName = displayName,
            onDisplayNameChange = { displayName = it },
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = { password = it },
            authBusy = authBusy,
            onForgotPasswordClick = onForgotPasswordClick,
            onSubmit = {
                if (isCreateAccount) {
                    onCreateAccountWithEmail(displayName, email, password)
                } else {
                    onSignInWithEmail(email, password)
                }
            },
        )
    }
}

@Composable
private fun AuthDividerRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_with_email),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthModeToggleRow(isCreateAccount: Boolean, onToggleMode: (Boolean) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = !isCreateAccount,
            onClick = { onToggleMode(false) },
            label = {
                Text(stringResource(R.string.auth_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.testTag("chip_auth_signin"),
        )
        FilterChip(
            selected = isCreateAccount,
            onClick = { onToggleMode(true) },
            label = {
                Text(stringResource(R.string.auth_create_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.testTag("chip_auth_signup"),
        )
    }
}

@Composable
private fun EmailPasswordFormFields(
    isCreateAccount: Boolean,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    authBusy: Boolean,
    onForgotPasswordClick: () -> Unit,
    onSubmit: () -> Unit,
) {
    val emailTrimmed = email.trim()
    val emailValid = emailTrimmed.isEmpty() || AUTH_EMAIL_REGEX.matches(emailTrimmed)
    val passwordTooShort = isCreateAccount && password.isNotEmpty() && password.length < 6
    val canSubmit =
        !authBusy &&
            AUTH_EMAIL_REGEX.matches(emailTrimmed) &&
            password.isNotBlank() &&
            (!isCreateAccount || password.length >= 6)

    if (isCreateAccount) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_display_name_label)) },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
        )
    }
    AuthEmailField(email = email, onEmailChange = onEmailChange, emailValid = emailValid)
    AuthPasswordField(
        password = password,
        onPasswordChange = onPasswordChange,
        passwordTooShort = passwordTooShort,
    )
    if (!isCreateAccount) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPasswordClick, modifier = Modifier.testTag("btn_forgot_password")) {
                Text(stringResource(R.string.auth_forgot_password))
            }
        }
    }
    Button(
        onClick = onSubmit,
        enabled = canSubmit,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_email_auth_submit"),
    ) {
        Text(
            text =
            stringResource(
                if (isCreateAccount) R.string.auth_create_account else R.string.auth_sign_in_with_email,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthEmailField(email: String, onEmailChange: (String) -> Unit, emailValid: Boolean) {
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_email_label)) },
        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
        isError = !emailValid,
        supportingText = if (!emailValid) {
            { Text(stringResource(R.string.auth_email_error)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
    )
}

@Composable
private fun AuthPasswordField(password: String, onPasswordChange: (String) -> Unit, passwordTooShort: Boolean) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (passwordVisible) R.string.auth_password_hide else R.string.auth_password_show,
                    ),
                )
            }
        },
        isError = passwordTooShort,
        supportingText = if (passwordTooShort) {
            { Text(stringResource(R.string.auth_password_error)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
}

@Composable
private fun FossOfflinePrivacyCard(onReturn: () -> Unit) {
    HerbariumCard {
        Text(stringResource(R.string.auth_foss_no_account), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.auth_foss_export_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onReturn, modifier = Modifier.fillMaxWidth().testTag("btn_foss_return")) {
            Text(stringResource(R.string.auth_foss_return))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSendReset: (String) -> Unit) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    val valid = AUTH_EMAIL_REGEX.matches(resetEmail.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_forgot_password"),
        title = { Text(stringResource(R.string.auth_reset_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSendReset(resetEmail) }, enabled = valid) {
                Text(stringResource(R.string.auth_reset_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private val AUTH_EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
