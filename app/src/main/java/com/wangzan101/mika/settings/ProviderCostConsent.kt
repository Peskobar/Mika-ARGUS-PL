package com.wangzan101.mika.settings

import com.wangzan101.mika.core.model.ChatModel
import com.wangzan101.mika.core.model.ModelEndpoint
import com.wangzan101.mika.core.model.ModelError
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.settings.ProviderStore.Companion.adapterFor
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import java.io.IOException

/** Scope is captured with model construction; stale models cannot borrow a new consent. */
internal fun ProviderStore.costTarget(configId: String): ModelCostConsent.Target? = synchronized(this) {
    val cfg = configById(configId) ?: return@synchronized null
    val p = provider(cfg.providerId) ?: return@synchronized null
    val endpoint = listedOf(cfg)?.endpoint
    val (kind, adapterBase) = adapterFor(cfg, endpoint)
    val base = if (cfg.kind == ProviderConfig.Kind.Xai) p.baseUrl.takeIf { it.isNotBlank() } ?: adapterBase else adapterBase
    ModelCostConsent.Target(p.id, cfg.id, _providerKeyRevisions.value[p.id] ?: 0L,
        p.kind.name + ":" + p.signIn.orEmpty(), p.baseUrl, cfg.model, kind.name, base,
        p.requestedServiceTier(cfg.model, endpoint)?.requestValue).takeIf { it.valid() }
}

internal fun ProviderStore.grantModelCost(target: ModelCostConsent.Target): Boolean = synchronized(this) {
    costTarget(target.configId) == target && modelCostConsent?.grant(target) == true
}

internal fun ProviderStore.modelCostAllowed(target: ModelCostConsent.Target?): Boolean =
    if (modelCostConsent == null) true
    else synchronized(this) {
        target != null && costTarget(target.configId) == target && modelCostConsent.allows(target)
    }

internal fun ProviderStore.checkModelCost(target: ModelCostConsent.Target?) {
    if (!modelCostAllowed(target)) throw ModelError.BadResponse(
        "ARGUS: model call blocked; approve this model in Settings > Models > provider. Cost is not verified."
    )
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
            throw IOException("ARGUS: model request blocked by cost consent")
        chain.proceed(request)
    }
    return http.newBuilder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).addInterceptor(guard).addNetworkInterceptor(guard).build()
}
