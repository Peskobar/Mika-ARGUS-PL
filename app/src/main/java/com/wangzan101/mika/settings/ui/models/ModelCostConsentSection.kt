package com.wangzan101.mika.settings.ui.models

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.wangzan101.mika.R
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.core.model.usage.ModelCostConsent.Purpose
import com.wangzan101.mika.settings.ImageModelSettings
import com.wangzan101.mika.settings.VideoSettings
import com.wangzan101.mika.settings.VoiceSettings
import com.wangzan101.mika.settings.TtsProtocol
import com.wangzan101.mika.settings.imageCostOptions
import com.wangzan101.mika.settings.serviceCostTarget
import com.wangzan101.mika.settings.speechCostOptions
import com.wangzan101.mika.settings.videoCostOptions
import com.wangzan101.mika.settings.Provider
import com.wangzan101.mika.settings.ProviderStore
import com.wangzan101.mika.settings.costTarget
import com.wangzan101.mika.settings.isChatGptPlanTarget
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
    val context = LocalContext.current
    var failure by remember(p.id) { mutableStateOf<Int?>(null) }
    var authentication by remember(p.id) { mutableStateOf<ModelCostConsent.Target?>(null) }
    val appAccess = (context.applicationContext as? com.wangzan101.mika.MikaApp)?.appAccess
    DisposableEffect(appAccess) {
        val protection = appAccess?.protectUi()
        onDispose { protection?.close() }
    }
    val confirmDevice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val target = authentication
        authentication = null
        if (result.resultCode == Activity.RESULT_OK && target != null) {
            failure = if (store.grantModelCost(target)) null else R.string.argus_cost_changed
            refresh++
        }
    }
    val voice = remember(context) { VoiceSettings.get(context) }
    val image = remember(context) { ImageModelSettings.get(context) }
    val video = remember(context) { VideoSettings.get(context) }
    val voiceState by voice.state.collectAsState()
    val imageState by image.state.collectAsState()
    val videoState by video.state.collectAsState()
    val targets = remember(configs, revisions, providers, voiceState, imageState, videoState, refresh, p.id) {
        buildList {
            configs.filter { it.providerId == p.id }.forEach { config ->
                Purpose.entries.forEach { purpose ->
                    if (purpose == Purpose.Chat || purpose == Purpose.Grounding || purpose == Purpose.Probe) {
                        store.costTarget(config.id, purpose)?.takeUnless(store::isChatGptPlanTarget)?.let(::add)
                    }
                }
            }
            voiceState.choice?.takeIf { it.providerId == p.id && it.protocol != TtsProtocol.AndroidSystem }?.let {
                store.serviceCostTarget(p, it.model.trim(), it.protocol.name, Purpose.Speech,
                    speechCostOptions(voice.capabilities(it.protocol)))?.let(::add)
            }
            imageState.choice?.takeIf { it.providerId == p.id }?.let {
                image.capabilities()?.let { caps ->
                    store.serviceCostTarget(p, it.model, it.protocol.name, Purpose.Image, imageCostOptions(caps))?.let(::add)
                }
            }
            videoState.choice?.takeIf { it.providerId == p.id }?.let {
                store.serviceCostTarget(p, it.model, it.backendId, Purpose.Video, videoCostOptions(videoState))?.let(::add)
            }
        }.distinct()
    }
    GroupLabel(stringResource(R.string.argus_cost_title))
    GroupCard {
        targets.forEachIndexed { index, target ->
            val allowed = store.modelCostAllowed(target)
            ListRow(null, stringResource(R.string.argus_cost_target_label, target.model, purposeLabel(target.purpose)),
                subtitle = target.endpoint, first = index == 0,
                onClick = {
                    failure = null
                    if (allowed) { policy.revoke(target); refresh++ } else if (authentication == null) pending = target
                }) {
                RowValue(stringResource(if (allowed) R.string.argus_cost_allowed else R.string.argus_cost_blocked))
            }
        }
        ListRow(null, stringResource(R.string.argus_cost_revoke), first = targets.isEmpty(),
            onClick = { policy.revokeProvider(p.id); pending = null; authentication = null; refresh++ })
    }
    FooterNote(stringResource(R.string.argus_cost_scope))
    if (targets.isEmpty()) FooterNote(stringResource(R.string.argus_cost_empty))
    failure?.let { FooterNote(stringResource(it)) }
    pending?.let { target ->
        MikaDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.argus_cost_confirm_title)) },
            text = {
                Text(stringResource(R.string.argus_cost_confirm_body_scoped, target.model, target.endpoint,
                    purposeLabel(target.purpose),
                    target.options.ifBlank { target.serviceTier ?: stringResource(R.string.argus_cost_default_tier) }))
            },
            confirmButton = {
                TextButton({
                    pending = null
                    @Suppress("DEPRECATION")
                    val intent = context.getSystemService(KeyguardManager::class.java)
                        ?.takeIf { it.isDeviceSecure }
                        ?.createConfirmDeviceCredentialIntent(context.getString(R.string.argus_cost_confirm_title), target.model)
                    if (intent == null) {
                        failure = R.string.argus_cost_device_lock
                    } else {
                        authentication = target
                        if (runCatching { confirmDevice.launch(intent) }.isFailure) {
                            authentication = null
                            failure = R.string.argus_cost_device_lock
                        }
                    }
                }) { Text(stringResource(R.string.argus_cost_confirm)) }
            },
            dismissButton = { TextButton({ pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}


@Composable
private fun purposeLabel(purpose: Purpose): String = stringResource(when (purpose) {
    Purpose.Chat -> R.string.argus_cost_chat
    Purpose.Probe -> R.string.argus_cost_probe
    Purpose.Grounding -> R.string.argus_cost_grounding
    Purpose.Speech -> R.string.argus_cost_speech
    Purpose.Image -> R.string.argus_cost_image
    Purpose.Video -> R.string.argus_cost_video
})
