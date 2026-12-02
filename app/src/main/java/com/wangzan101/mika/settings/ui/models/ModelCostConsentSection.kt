package com.wangzan101.mika.settings.ui.models

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.wangzan101.mika.R
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.settings.Provider
import com.wangzan101.mika.settings.ProviderStore
import com.wangzan101.mika.settings.costTarget
import com.wangzan101.mika.settings.grantModelCost
import com.wangzan101.mika.settings.modelCostAllowed
import com.wangzan101.mika.ui.components.FooterNote
import com.wangzan101.mika.ui.components.GroupCard
import com.wangzan101.mika.ui.components.GroupLabel
import com.wangzan101.mika.ui.components.ListRow
import com.wangzan101.mika.ui.components.MikaDialog
import com.wangzan101.mika.ui.components.RowValue

/** Explicit foreground consent; no automatic grants from selection, fallback or backup. */
@Composable
internal fun ModelCostConsentSection(store: ProviderStore, p: Provider) {
    val policy = store.modelCostConsent ?: return
    val configs by store.configs.collectAsState()
    val revisions by store.providerKeyRevisions.collectAsState()
    val providers by store.providers.collectAsState()
    var refresh by remember(p.id) { mutableStateOf(0) }
    var pending by remember(p.id) { mutableStateOf<ModelCostConsent.Target?>(null) }
    var failed by remember(p.id) { mutableStateOf(false) }
    val targets = remember(configs, revisions, providers, refresh, p.id) {
        configs.filter { it.providerId == p.id }.mapNotNull { store.costTarget(it.id) }.distinct()
    }
    GroupLabel(stringResource(R.string.argus_cost_title))
    GroupCard {
        targets.forEachIndexed { index, target ->
            val allowed = store.modelCostAllowed(target)
            ListRow(null, target.model, subtitle = target.endpoint, first = index == 0,
                onClick = {
                    failed = false
                    if (allowed) { policy.revoke(target); refresh++ } else pending = target
                }) {
                RowValue(stringResource(if (allowed) R.string.argus_cost_allowed else R.string.argus_cost_blocked))
            }
        }
        ListRow(null, stringResource(R.string.argus_cost_revoke), first = targets.isEmpty(),
            onClick = { policy.revokeProvider(p.id); pending = null; refresh++ })
    }
    FooterNote(stringResource(R.string.argus_cost_scope))
    if (targets.isEmpty()) FooterNote(stringResource(R.string.argus_cost_empty))
    if (failed) FooterNote(stringResource(R.string.argus_cost_changed))
    pending?.let { target ->
        MikaDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.argus_cost_confirm_title)) },
            text = { Text(stringResource(R.string.argus_cost_confirm_body, target.model, target.endpoint,
                target.serviceTier ?: stringResource(R.string.argus_cost_default_tier))) },
            confirmButton = {
                TextButton({
                    failed = !store.grantModelCost(target)
                    pending = null
                    refresh++
                }) { Text(stringResource(R.string.argus_cost_confirm)) }
            },
            dismissButton = { TextButton({ pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
