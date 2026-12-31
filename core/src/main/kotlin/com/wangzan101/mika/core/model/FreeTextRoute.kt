package com.wangzan101.mika.core.model

/** No router aliases, proxy endpoints, or model variants with potentially paid features. */
object FreeTextRoute {
    const val BASE = "https://openrouter.ai/api/v1"
    private val modelId = Regex("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+:free")

    fun allows(base: String, model: String): Boolean =
        base.trimEnd('/') == BASE && modelId.matches(model)
}
