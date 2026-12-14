package com.wangzan101.mika.core.model.usage

import java.net.URI
import java.io.IOException

class CostConsentIOException : IOException()

/** Session-only consent. Unknown pricing is never classified as free by this class. */
class ModelCostConsent {
    enum class Purpose { Chat, Probe, Grounding, Speech, Image, Video }

    data class Target(
        val providerId: String,
        val configId: String,
        val credentialRevision: Long,
        val connectionKind: String,
        val providerBase: String,
        val model: String,
        val protocol: String,
        val endpoint: String,
        val serviceTier: String?,
        val purpose: Purpose = Purpose.Chat,
        val options: String = "",
    ) {
        fun valid(): Boolean = providerId.isNotBlank() && configId.isNotBlank() && model.isNotBlank() &&
            parse(endpoint, base = true) != null && parse(providerBase, base = true) != null

        /** Require the same scheme, host, port and base-path boundary, not a string-prefix host match. */
        fun coversRequest(url: String): Boolean {
            val base = parse(endpoint, base = true) ?: return false
            val request = parse(url, base = false) ?: return false
            val prefix = base.rawPath.orEmpty().trimEnd('/')
            val path = request.rawPath.orEmpty()
            return base.scheme.equals(request.scheme, true) && base.host.equals(request.host, true) &&
                port(base) == port(request) && (prefix.isEmpty() || path == prefix || path.startsWith("$prefix/"))
        }
    }

    private val grants = mutableSetOf<Target>()

    private var suspendedForImport = false

    @Synchronized fun suspendForImport() {
        suspendedForImport = true
        grants.clear()
    }

    @Synchronized fun grant(target: Target): Boolean {
        if (suspendedForImport || !target.valid()) return false
        grants.removeAll { it.providerId == target.providerId && it.configId == target.configId && it.purpose == target.purpose }
        grants.add(target)
        return true
    }

    @Synchronized fun allows(target: Target?, planAlreadyAuthorized: Boolean = false): Boolean =
        !suspendedForImport && target != null && (planAlreadyAuthorized || target in grants)

    @Synchronized fun revoke(target: Target) { grants.remove(target) }

    @Synchronized fun revokeProvider(providerId: String) { grants.removeAll { it.providerId == providerId } }

    @Synchronized fun clear() { grants.clear() }

    private companion object {
        fun port(uri: URI): Int = if (uri.port != -1) uri.port else if (uri.scheme.equals("https", true)) 443 else 80

        fun parse(value: String, base: Boolean): URI? = runCatching { URI(value) }.getOrNull()?.takeIf {
            (it.scheme.equals("http", true) || it.scheme.equals("https", true)) &&
                (it.port == -1 || it.port in 1..65535) && !it.host.isNullOrBlank() && it.rawUserInfo == null && it.rawFragment == null &&
                (!base || it.rawQuery == null) && it.normalize().rawPath == it.rawPath &&
                !Regex("%2e|%2f|%5c", RegexOption.IGNORE_CASE).containsMatchIn(it.rawPath.orEmpty())
        }
    }
}
