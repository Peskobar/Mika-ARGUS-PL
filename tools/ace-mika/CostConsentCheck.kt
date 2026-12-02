package com.wangzan101.mika.core.model.usage

fun main() {
    val policy = ModelCostConsent()
    val t = ModelCostConsent.Target("p", "cfg", 1, "ChatGpt", "https://example.test/v1", "m", "Responses", "https://example.test/v1", null)
    check(!policy.allows(t)); check(!policy.allows(null)); check(policy.grant(t)); check(policy.allows(t))
    println("PASS deny by default and explicit grant")
    for (other in listOf(t.copy(providerId="p2"), t.copy(configId="cfg2"), t.copy(credentialRevision=2), t.copy(connectionKind="API"), t.copy(providerBase="https://other.test/v1"), t.copy(model="m2"), t.copy(protocol="ChatCompletions"), t.copy(endpoint="https://other.test/v1"), t.copy(serviceTier="priority"))) check(!policy.allows(other))
    println("PASS all nine scope changes invalidate consent")
    check(t.coversRequest("https://example.test/v1/responses?test=1")); check(t.coversRequest("https://example.test:443/v1"))
    for (url in listOf("https://example.test.evil.test/v1/responses", "http://example.test/v1/responses", "https://example.test:444/v1/responses", "https://example.test/v10/responses", "https://example.test/v1/../admin", "https://example.test/v1/%2e%2e/admin", "https://x@example.test/v1", "https://example.test/v1#x")) check(!t.coversRequest(url))
    check(!policy.grant(t.copy(endpoint="https://example.test/v1?key=secret")))
    println("PASS endpoint checks and unsafe base rejection")
    check(!ModelCostConsent().allows(t)); policy.revoke(t); check(!policy.allows(t)); check(policy.grant(t)); policy.revokeProvider("p"); check(!policy.allows(t)); check(policy.grant(t)); policy.clear(); check(!policy.allows(t))
    println("PASS restart, individual/provider revocation and clear")
}
