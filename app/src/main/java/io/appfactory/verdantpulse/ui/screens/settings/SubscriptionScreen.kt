package io.appfactory.verdantpulse.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.domain.engine.ProFeature
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState

enum class PlanOption(
    val title: String,
    val price: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$2.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Yearly", "$19.99 / yr", "Best value for year-round growers", "Save 44%"),
    LIFETIME("Lifetime", "$39.99 once", "Pay once, keep Pro tools forever", "One-time"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onUpgradeSelected: (PlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPlan by rememberSaveable { mutableStateOf(PlanOption.YEARLY) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<LegalDialogKind?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("VerdantPulse Plans", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        SubscriptionContentList(
            uiState = uiState,
            selectedPlan = selectedPlan,
            onSelectPlan = { selectedPlan = it },
            onUpgradeSelected = onUpgradeSelected,
            onRestorePurchases = onRestorePurchases,
            onShowMessage = onShowMessage,
            onOpenLegal = { activeLegalDialog = it },
            modifier = Modifier.padding(innerPadding),
        )
    }

    activeLegalDialog?.let { kind ->
        LegalDocumentDialog(kind = kind, onDismiss = { activeLegalDialog = null })
    }
}

@Composable
private fun SubscriptionContentList(
    uiState: SettingsUiState,
    selectedPlan: PlanOption,
    onSelectPlan: (PlanOption) -> Unit,
    onUpgradeSelected: (PlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenLegal: (LegalDialogKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "status_banner") {
            uiState.statusMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
        item(key = "hero") { CurrentPlanHeroCard(tier = uiState.tier) }
        item(key = "comparison") { FeatureComparisonCard() }
        item(key = "pricing_cards") { PricingOptionsSection(selectedPlan = selectedPlan, onSelect = onSelectPlan) }
        item(key = "actions") {
            SubscriptionActionsCard(
                tier = uiState.tier,
                isBillingLive = uiState.isBillingLive,
                selectedPlan = selectedPlan,
                onUpgrade = {
                    if (uiState.isBillingLive) {
                        onUpgradeSelected(selectedPlan)
                    } else {
                        onShowMessage(
                            "Google Play Billing opens at store launch. Free tier stays unlimited forever, " +
                                "or explore Pro under Settings -> Developer & Preview.",
                        )
                    }
                },
                onRestorePurchases = onRestorePurchases,
                onManageSubscriptions = {
                    if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.PLAY_SUBSCRIPTIONS_URL)) {
                        onShowMessage("Open Google Play Store -> Subscriptions to manage your plan.")
                    }
                },
                onOpenTerms = { onOpenLegal(LegalDialogKind.TERMS_OF_SERVICE) },
                onOpenPrivacy = { onOpenLegal(LegalDialogKind.PRIVACY_POLICY) },
            )
        }
    }
}

@Composable
private fun CurrentPlanHeroCard(tier: AppTier) {
    val isPro = tier == AppTier.PRO
    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Current Plan", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = if (isPro) "Pro Conservatory" else "Free Forever",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Surface(
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = if (isPro) "PRO ACTIVE" else "FREE",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    modifier =
                    Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("subscription_plan_badge"),
                )
            }
        }
        Text(
            text =
            "Core plant tracking, live lux light metering, 207+ species cards, and JSON backups are " +
                "free with zero ads. Pro adds propagation labs, NPK planning, microclimate mapping, and " +
                "printable plant-sitter guides.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FeatureComparisonCard() {
    HerbariumCard {
        Text("Free vs Pro Conservatory", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Included Free Forever",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        val freeFeatures =
            listOf(
                "Unlimited houseplants, rooms & care reminders",
                "Live Ambient Lux & Foot-Candle light meter",
                "207+ offline species care & pet-safety cards",
                "Glance Home Widget, Quick Lux Tile & JSON backup",
            )
        freeFeatures.forEach { line ->
            FeatureCheckRow(title = line, subtitle = null, isPro = false)
        }

        Text(
            text = "Pro Conservatory Studio",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 6.dp),
        )
        ProFeature.entries.forEach { feature ->
            FeatureCheckRow(title = feature.title, subtitle = feature.summary, isPro = true)
        }
    }
}

@Composable
private fun FeatureCheckRow(title: String, subtitle: String?, isPro: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = if (isPro) Icons.Outlined.AutoAwesome else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = if (isPro) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PricingOptionsSection(selectedPlan: PlanOption, onSelect: (PlanOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose a Plan", style = MaterialTheme.typography.titleLarge)
        PlanOption.entries.forEach { plan ->
            val selected = plan == selectedPlan
            Surface(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(plan) }
                    .testTag("plan_card_${plan.name.lowercase()}"),
                shape = MaterialTheme.shapes.medium,
                color =
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border =
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PlanTitleAndBadgeRow(title = plan.title, badge = plan.badge)
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = plan.price,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanTitleAndBadgeRow(title: String, badge: String?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        badge?.let { badgeText ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionActionsCard(
    tier: AppTier,
    isBillingLive: Boolean,
    selectedPlan: PlanOption,
    onUpgrade: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscriptions: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    HerbariumCard {
        if (!DistributionInfo.IS_FOSS) {
            Button(
                onClick = onUpgrade,
                enabled = tier != AppTier.PRO,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("btn_upgrade_plan"),
            ) {
                Text(
                    text =
                    when {
                        tier == AppTier.PRO -> "Pro Conservatory Active"
                        isBillingLive -> "Continue with ${selectedPlan.title} (${selectedPlan.price})"
                        else -> "Preview ${selectedPlan.title} Plan (${selectedPlan.price})"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("btn_restore_purchases"),
            ) {
                Text("Restore Purchases")
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!DistributionInfo.IS_FOSS) {
                TextButton(onClick = onManageSubscriptions) {
                    Text("Manage Subscription")
                }
            }
            TextButton(onClick = onOpenTerms) {
                Text("Terms")
            }
            TextButton(onClick = onOpenPrivacy) {
                Text("Privacy")
            }
        }
    }
}
