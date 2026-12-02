package io.appfactory.verdantpulse.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.platform.DistributionInfo

enum class LegalDialogKind(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
}

@Composable
fun LegalDocumentDialog(kind: LegalDialogKind, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kind.title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (kind) {
                    LegalDialogKind.PRIVACY_POLICY -> PrivacyPolicyBody()
                    LegalDialogKind.TERMS_OF_SERVICE -> TermsOfServiceBody()
                    LegalDialogKind.OPEN_SOURCE_LICENSES -> OpenSourceLicensesBody()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun PrivacyPolicyBody() {
    Text(
        text = "100% Offline-First Plant Care",
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text =
        "VerdantPulse stores your plant inventory, rooms, watering logs, and propagation milestones " +
            "locally on your device using Android Room and DataStore. Ambient light readings use your " +
            "device's TYPE_LIGHT sensor locally and are never recorded or transmitted.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        text = if (DistributionInfo.IS_FOSS) "FOSS Zero-Network Guarantee" else "Optional Cloud Sync",
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text =
        if (DistributionInfo.IS_FOSS) {
            "This FOSS distribution includes zero analytics, zero advertising SDKs, and requests zero " +
                "INTERNET permission. Backups are exported strictly as local JSON files you control."
        } else {
            "Sign-in and Cloud Sync are completely optional. If you choose to sign in with Google or " +
                "Email, your encrypted session and conservatory backup are stored strictly in VerdantPulse's " +
                "isolated cloud database and can be permanently deleted anytime from Settings -> Delete Account."
        },
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun TermsOfServiceBody() {
    Text(
        text = "Personal Conservatory Use",
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text =
        "VerdantPulse is provided for personal botanical care tracking and light estimation. " +
            "Watering intervals and pet-toxicity notes are informational guides—always verify plant " +
            "toxicity with a veterinarian if pets ingest foliage.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        text = "Subscriptions & Local Ownership",
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text =
        "Core watering tracking, lux measurement, 207+ species cards, and JSON export are free forever. " +
            "Optional Pro Conservatory tools can be managed or cancelled anytime through Google Play Subscriptions.",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun OpenSourceLicensesBody() {
    Text(
        text =
        "VerdantPulse is open-source software licensed under the Apache License 2.0.\n\n" +
            "Built with:\n" +
            "• Kotlin & Kotlinx Coroutines / Serialization (Apache 2.0)\n" +
            "• Jetpack Compose, Material 3, Room, DataStore & Glance (Apache 2.0)\n" +
            "• AndroidX Lifecycle & Navigation (Apache 2.0)",
        style = MaterialTheme.typography.bodySmall,
    )
}
