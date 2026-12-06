package io.appfactory.verdantpulse.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(kind: LegalDialogKind, onDismiss: () -> Unit, onShowStatus: (String) -> Unit = {}) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_legal_document"),
        title = { Text(stringResource(kind.titleRes), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (kind) {
                    LegalDialogKind.PRIVACY_POLICY -> PrivacyPolicyBody(onShowStatus = onShowStatus)
                    LegalDialogKind.TERMS_OF_SERVICE -> TermsOfServiceBody()
                    LegalDialogKind.OPEN_SOURCE_LICENSES -> OpenSourceLicensesBody()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_legal_close")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun PrivacyPolicyBody(onShowStatus: (String) -> Unit) {
    val context = LocalContext.current
    Text(
        text = stringResource(R.string.legal_privacy_h1),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.legal_privacy_b1),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        text =
        stringResource(
            if (DistributionInfo.IS_FOSS) R.string.legal_privacy_h2_foss else R.string.legal_privacy_h2_play,
        ),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text =
        stringResource(
            if (DistributionInfo.IS_FOSS) R.string.legal_privacy_b2_foss else R.string.legal_privacy_b2_play,
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    TextButton(
        onClick = {
            if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.STUDIO_PRIVACY_POLICY_URL)) {
                onShowStatus(context.getString(R.string.settings_error_no_browser))
            }
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_dialog_online_privacy"),
    ) {
        Text(stringResource(R.string.legal_privacy_online_link))
    }
}

@Composable
private fun TermsOfServiceBody() {
    Text(
        text = stringResource(R.string.legal_terms_h1),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.legal_terms_b1),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        text = stringResource(R.string.legal_terms_h2),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.legal_terms_b2),
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun OpenSourceLicensesBody() {
    Text(
        text = stringResource(R.string.legal_licenses_body),
        style = MaterialTheme.typography.bodySmall,
    )
}
