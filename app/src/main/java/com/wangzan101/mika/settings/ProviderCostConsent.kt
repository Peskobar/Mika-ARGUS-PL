package com.wangzan101.mika.settings

import com.wangzan101.mika.core.model.ChatModel
import com.wangzan101.mika.core.model.chatgpt.ChatGptAuth
import com.wangzan101.mika.core.model.ModelEndpoint
import com.wangzan101.mika.core.model.ModelError
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.core.model.usage.ModelCostConsent.Purpose
import com.wangzan101.mika.core.model.usage.CostConsentIOException
import com.wangzan101.mika.core.model.ImageCapabilities
import com.wangzan101.mika.core.model.TtsCapabilities
import com.wangzan101.mika.settings.ProviderStore.Companion.adapterFor
import okhttp3.OkHttpClient
import okhttp3.Interceptor

/** Scope is captured with model construction; stale models cannot borrow a new consent. */
internal fun ProviderStore.costTarget(configId: String, purpose: Purpose = Purpose.Chat): ModelCostConsent.Target? = synchronized(this) {
    val cfg = configById(configId) ?: return@synchronized null
    val p = provider(cfg.providerId) ?: return@synchronized null
    val endpoint = listedOf(cfg)?.endpoint
    val (kind, adapterBase) = adapterFor(cfg, endpoint)
    if (purpose == Purpose.Grounding && kind != ProviderConfig.Kind.Gemini) return@synchronized null
    val base = if (cfg.kind == ProviderConfig.Kind.Xai) p.baseUrl.takeIf { it.isNotBlank() } ?: adapterBase else adapterBase
    costScope(p, cfg.id, cfg.model, kind.name, base, purpose,
        serviceTier = if (purpose == Purpose.Chat) p.requestedServiceTier(cfg.model, endpoint)?.requestValue else null)
}

internal fun ProviderStore.serviceCostTarget(
    p: Provider, model: String, protocol: String, purpose: Purpose, options: String = "",
): ModelCostConsent.Target? = synchronized(this) {
    if (provider(p.id) != p) return@synchronized null
    costScope(p, model, model, protocol, p.baseUrl.trim(), purpose, options)
}

private fun ProviderStore.costScope(
    p: Provider, configId: String, model: String, protocol: String, base: String, purpose: Purpose,
    options: String = "", serviceTier: String? = null,
): ModelCostConsent.Target? {
    // The automatic key pool can switch accounts. A single key or a single OAuth
    // session is required until the UI can authorize an individual key identity.
    if (p.kind != ProviderConfig.Kind.ChatGpt && p.kind != ProviderConfig.Kind.Xai && providerKeys(p.id).size > 1)
        return null
    return ModelCostConsent.Target(p.id, configId, costCredentialRevisions[p.id] ?: 0L,
        p.kind.name + ":" + p.signIn.orEmpty() + ":" + p.sessionHeader.orEmpty(),
        p.baseUrl, model, protocol, base, serviceTier, purpose, options).takeIf { it.valid() }
}

internal fun speechCostOptions(caps: TtsCapabilities) = caps.maxChars.toString()

internal fun imageCostOptions(caps: ImageCapabilities) =
    "${caps.maxCount} / ${caps.maxReferences} / ${caps.aspects.map { it.name }.sorted().joinToString(", ")}"

private fun ProviderStore.currentCostTarget(target: ModelCostConsent.Target): ModelCostConsent.Target? =
    when (target.purpose) {
        Purpose.Chat, Purpose.Probe, Purpose.Grounding -> costTarget(target.configId, target.purpose)
        Purpose.Speech, Purpose.Image, Purpose.Video -> provider(target.providerId)?.let {
            serviceCostTarget(it, target.model, target.protocol, target.purpose, target.options)
        }
    }

internal fun ProviderStore.grantModelCost(target: ModelCostConsent.Target): Boolean = synchronized(this) {
    currentCostTarget(target) == target && modelCostConsent?.grant(target) == true
}

internal fun Provider.isChatGptPlanRoute() =
    kind == ProviderConfig.Kind.ChatGpt && baseUrl == ChatGptAuth.API_BASE

/** Exempt only authenticated ChatGPT plan traffic, never an API key or a catalog override. */
internal fun ProviderStore.isChatGptPlanTarget(target: ModelCostConsent.Target): Boolean =
    (target.purpose == Purpose.Chat || target.purpose == Purpose.Probe) &&
        target.protocol == ProviderConfig.Kind.ChatGpt.name && target.endpoint == ChatGptAuth.API_BASE &&
        provider(target.providerId)?.isChatGptPlanRoute() == true &&
        chatGptSession(target.providerId)?.let { it.signedIn && it.planUsage } == true

internal fun ProviderStore.modelCostAllowed(target: ModelCostConsent.Target?): Boolean =
    if (modelCostConsent == null) true
    else synchronized(this) {
        target != null && currentCostTarget(target) == target && modelCostConsent.allows(target, isChatGptPlanTarget(target))
    }

internal fun ProviderStore.checkModelCost(target: ModelCostConsent.Target?) {
    if (target != null && target.protocol == ProviderConfig.Kind.ChatGpt.name &&
        provider(target.providerId)?.isChatGptPlanRoute() == true) {
        val session = chatGptSession(target.providerId)
        if (session?.signedIn != true) throw ModelError.SignInExpired()
        if (!session.planUsage) throw ModelError.ChatGptNotEligible()
    }
    if (!modelCostAllowed(target)) throw ModelError.CostConsentRequired()
}

/** Keep account/key changes and construction under the same store lock. */
internal fun ProviderStore.prepareCostModel(
    cfg: ProviderConfig, endpoint: ModelEndpoint?, setup: ClientSetup,
): Pair<ChatModel, ModelCostConsent.Target?> = synchronized(this) {
    val target = (if (modelCostConsent == null) null else costTarget(cfg.id))?.takeIf {
        val (kind, adapterBase) = adapterFor(cfg, endpoint)
        val actualBase = if (cfg.kind == ProviderConfig.Kind.Xai)
            provider(cfg.providerId)?.baseUrl?.takeIf { url -> url.isNotBlank() } ?: adapterBase else adapterBase
        it.providerId == cfg.providerId && it.model == cfg.model && it.protocol == kind.name &&
            it.endpoint == actualBase && it.serviceTier == setup.serviceTier?.requestValue
    }
    modelFactory(cfg, apiKey(cfg.id), endpoint, setup.copy(costTarget = target)) to target
}

/** Limit this client to its approved endpoint. Recheck at actual exchange, disable automatic redirects. */
internal fun ProviderStore.costGuardedHttp(http: OkHttpClient, target: ModelCostConsent.Target?): OkHttpClient {
    if (modelCostConsent == null) return http
    val guard = Interceptor { chain ->
        val request = chain.request()
        if (!modelCostAllowed(target) || target?.coversRequest(request.url.toString()) != true)
            throw CostConsentIOException()
        chain.proceed(request)
    }
    return http.newBuilder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).addInterceptor(guard).addNetworkInterceptor(guard)
        .addNetworkInterceptor { chain ->
            val response = chain.proceed(chain.request())
            // OkHttp otherwise retransmits a 503/Retry-After: 0 inside a single
            // call, even when retryOnConnectionFailure is false.
            if (response.code == 503 && response.header("Retry-After") == "0")
                response.newBuilder().removeHeader("Retry-After").build()
            else response
        }.build()
}
