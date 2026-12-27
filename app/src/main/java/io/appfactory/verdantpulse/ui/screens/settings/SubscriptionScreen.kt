package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.engine.ProFeature
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.BillingCatalogState
import io.appfactory.verdantpulse.platform.BillingPlanOption
import io.appfactory.verdantpulse.platform.BillingProductOffer
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onUpgradeSelected: (BillingPlanOption) -> Unit = {},
    onRestorePurchases: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSelectPlan: (BillingPlanOption) -> Unit = {},
    onUpgradePlan: ((BillingPlanOption, Activity?) -> Unit)? = null,
) {
    var selectedPlan by rememberSaveable { mutableStateOf(uiState.selectedBillingPlan) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<LegalDialogKind?>(null) }
    val activity = LocalContext.current as? Activity

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.sub_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_sub_back")) {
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
        SubscriptionContentList(
            uiState = uiState,
            selectedPlan = selectedPlan,
            onSelectPlan = { plan ->
                selectedPlan = plan
                onSelectPlan(plan)
            },
            onUpgradeSelected = { plan ->
                if (onUpgradePlan != null) {
                    onUpgradePlan(plan, activity)
                } else {
                    onUpgradeSelected(plan)
                }
            },
            onRestorePurchases = onRestorePurchases,
            onShowMessage = onShowMessage,
            onOpenLegal = { activeLegalDialog = it },
            modifier = Modifier.padding(innerPadding),
        )
    }

    activeLegalDialog?.let { kind ->
        LegalDocumentDialog(
            kind = kind,
            onDismiss = { activeLegalDialog = null },
            onShowStatus = onShowMessage,
        )
    }
}

@Composable
private fun SubscriptionContentList(
    uiState: SettingsUiState,
    selectedPlan: BillingPlanOption,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onUpgradeSelected: (BillingPlanOption) -> Unit,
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
        item(key = "pricing_cards") {
            PricingOptionsSection(
                selectedPlan = selectedPlan,
                billingCatalog = uiState.billingCatalog,
                onSelect = onSelectPlan,
            )
        }
        item(key = "actions") {
            SubscriptionActionsCard(
                tier = uiState.tier,
                isBillingLive = uiState.isBillingLive,
                selectedPlan = selectedPlan,
                billingCatalog = uiState.billingCatalog,
                onUpgrade = {
                    if (uiState.isBillingLive) {
                        onUpgradeSelected(selectedPlan)
                    } else {
                        onShowMessage(context.getString(R.string.sub_billing_preview_msg))
                    }
                },
                onRestorePurchases = onRestorePurchases,
                onManageSubscriptions = {
                    if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.PLAY_SUBSCRIPTIONS_URL)) {
                        onShowMessage(context.getString(R.string.sub_manage_store_msg))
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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(stringResource(R.string.sub_current_plan), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = stringResource(if (isPro) R.string.sub_plan_pro else R.string.sub_plan_free),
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
                    text =
                    stringResource(
                        if (isPro) R.string.studio_badge_pro_active else R.string.settings_badge_free,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                    Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("subscription_plan_badge"),
                )
            }
        }
        Text(
            text = stringResource(R.string.sub_hero_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FeatureComparisonCard() {
    HerbariumCard {
        Text(stringResource(R.string.sub_comparison_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(R.string.sub_included_free),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        val freeFeatures =
            listOf(
                stringResource(R.string.sub_free_item_1),
                stringResource(R.string.sub_free_item_2),
                stringResource(R.string.sub_free_item_3),
                stringResource(R.string.sub_free_item_4),
            )
        freeFeatures.forEach { line ->
            FeatureCheckRow(title = line, subtitle = null, isPro = false)
        }

        Text(
            text = stringResource(R.string.sub_pro_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 6.dp),
        )
        ProFeature.entries.forEach { feature ->
            FeatureCheckRow(
                title = stringResource(feature.titleRes),
                subtitle = stringResource(feature.summaryRes),
                isPro = true,
            )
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
private fun PricingOptionsSection(
    selectedPlan: BillingPlanOption,
    billingCatalog: BillingCatalogState,
    onSelect: (BillingPlanOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleLarge)
        BillingPlanOption.entries.forEach { plan ->
            BillingPlanCard(
                plan = plan,
                offer = billingCatalog.offers[plan],
                selected = plan == selectedPlan,
                onSelect = { onSelect(plan) },
            )
        }
    }
}

@Composable
private fun BillingPlanCard(
    plan: BillingPlanOption,
    offer: BillingProductOffer?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val priceText = offer?.formattedPrice ?: stringResource(plan.priceRes)
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .testTag(plan.tag),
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PlanTitleAndBadgeRow(
                    title = stringResource(plan.titleRes),
                    badge = plan.badgeRes?.let { stringResource(it) },
                )
                Text(
                    text = stringResource(plan.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = priceText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
            maxLines = 2,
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
    selectedPlan: BillingPlanOption,
    billingCatalog: BillingCatalogState,
    onUpgrade: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscriptions: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val selectedTitle = stringResource(selectedPlan.titleRes)
    val selectedPrice = billingCatalog.offers[selectedPlan]?.formattedPrice ?: stringResource(selectedPlan.priceRes)
    HerbariumCard {
        if (!DistributionInfo.IS_FOSS) {
            Button(
                onClick = onUpgrade,
                enabled = tier != AppTier.PRO,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_upgrade_plan"),
            ) {
                Text(
                    text =
                    when {
                        tier == AppTier.PRO -> stringResource(R.string.sub_cta_pro_active)
                        isBillingLive ->
                            stringResource(R.string.sub_cta_continue_format, selectedTitle, selectedPrice)
                        else ->
                            stringResource(R.string.sub_cta_preview_format, selectedTitle, selectedPrice)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (billingCatalog.hasPendingPurchase && tier != AppTier.PRO) {
                Text(
                    text = stringResource(R.string.settings_status_billing_inactive),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_restore_purchases"),
            ) {
                Text(
                    stringResource(R.string.sub_restore_purchases),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!DistributionInfo.IS_FOSS) {
                TextButton(
                    onClick = onManageSubscriptions,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sub_manage"),
                ) {
                    Text(stringResource(R.string.sub_manage_subscription))
                }
            }
            TextButton(
                onClick = onOpenTerms,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sub_terms"),
            ) {
                Text(stringResource(R.string.sub_terms))
            }
            TextButton(
                onClick = onOpenPrivacy,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sub_privacy"),
            ) {
                Text(stringResource(R.string.sub_privacy))
            }
        }
    }
}
