package com.wangzan101.mika.settings

import com.wangzan101.mika.core.model.Capabilities
import com.wangzan101.mika.core.model.ChatModel
import com.wangzan101.mika.core.model.ImageCapabilities
import com.wangzan101.mika.core.model.ImageRequest
import com.wangzan101.mika.core.model.ModelError
import com.wangzan101.mika.core.model.ModelRole
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.core.model.usage.ModelCostConsent.Purpose
import com.wangzan101.mika.core.model.usage.CostConsentIOException
import com.wangzan101.mika.core.model.chatgpt.ChatGptAuth
import com.wangzan101.mika.core.model.chatgpt.ChatGptSession
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import javax.crypto.KeyGenerator

class ModelCostConsentIntegrationTest {
    @get:Rule val tmp = TemporaryFolder()
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private fun store() = ProviderStore(tmp.root, AesGcmKeyCipher { key }, modelCostConsent = ModelCostConsent())
    private fun config(id: String, url: String) = ProviderConfig(id, ProviderConfig.Kind.OpenAiCompat, url, "test-model",
        Capabilities(toolCalls = true, vision = false, contextTokens = 64_000, reasoning = false), name = id)
    private fun ProviderStore.saveAsMain(config: ProviderConfig, apiKey: String?) {
        save(config, apiKey)
        assertTrue(choose(ModelRole.Main, RoleChoice.Model(config.id)))
    }

    private fun success() = MockResponse().setHeader("Content-Type", "application/json")
        .setBody("""{"choices":[{"message":{"content":"hi"},"finish_reason":"stop"}]}""")

    private suspend fun denied(model: ChatModel) {
        try {
            model.complete("test", emptyList(), emptyList())
            fail("Expected the model consent gate to block before sending")
        } catch (_: ModelError.CostConsentRequired) {
            // Expected explicit rejection, not a network timeout.
        }
    }

    @Test fun liveModelAndFallbackFactoryRequireConsentAndRecheckRevocation() = runTest {
        MockWebServer().use { server ->
            server.start()
            val s = store()
            val cfg = config("cost-main", server.url("/v1").toString())
            s.saveAsMain(cfg, "synthetic-key")
            val target = s.costTarget(cfg.id)!!
            val main = s.modelFor(ModelRole.Main)!!
            val fallback = s.modelForConfig(cfg.id)!!
            denied(main); denied(fallback)
            assertEquals(0, server.requestCount)
            assertTrue(s.grantModelCost(target))
            server.enqueue(success())
            main.complete("test", emptyList(), emptyList())
            assertEquals(1, server.requestCount)
            s.modelCostConsent!!.revoke(target)
            denied(main); denied(fallback)
            assertEquals(1, server.requestCount)
            assertTrue(s.grantModelCost(target))
            s.updateProviderKey(target.providerId, "changed-synthetic-key")
            denied(main)
            val fresh = s.costTarget(cfg.id)!!
            assertNotEquals(target, fresh)
            assertFalse(s.grantModelCost(target))
            assertTrue(s.grantModelCost(fresh))
            denied(main) // An old model must not inherit the new account's grant.
            server.enqueue(success())
            s.modelFor(ModelRole.Main)!!.complete("test", emptyList(), emptyList())
            assertEquals(2, server.requestCount)
            denied(store().modelFor(ModelRole.Main)!!) // No persistent grant.
            assertEquals(2, server.requestCount)
        }
    }

    @Test fun approvedModelDoesNotFollowRedirectToAnotherOrigin() = runTest {
        MockWebServer().use { server ->
            MockWebServer().use { other ->
                server.start(); other.start()
                val s = store()
                val cfg = config("cost-redirect", server.url("/v1").toString())
                s.saveAsMain(cfg, "synthetic-key")
                assertTrue(s.grantModelCost(s.costTarget(cfg.id)!!))
                server.enqueue(MockResponse().setResponseCode(307).setHeader("Location", other.url("/v1/chat/completions")))
                other.enqueue(success())
                assertTrue(runCatching { s.modelFor(ModelRole.Main)!!.complete("test", emptyList(), emptyList()) }.isFailure)
                assertEquals(1, server.requestCount)
                assertEquals(0, other.requestCount)
            }
        }
    }

    @Test fun functionGrantsAreIndependentAndTransportDoesNotRepeat503() {
        MockWebServer().use { server ->
            val s = store()
            val cfg = config("cost-scope", server.url("/v1").toString())
            s.saveAsMain(cfg, "synthetic-key")
            val chat = requireNotNull(s.costTarget(cfg.id))
            val provider = requireNotNull(s.provider(chat.providerId))
            val image = requireNotNull(s.serviceCostTarget(provider, cfg.model, "OpenAiImages", Purpose.Image))
            val req = Request.Builder().url(server.url("/v1/images/generations")).build()
            val http = s.costGuardedHttp(OkHttpClient(), image)

            assertTrue(s.grantModelCost(chat))
            assertThrows(CostConsentIOException::class.java) { http.newCall(req).execute().close() }
            assertEquals(0, server.requestCount)
            assertTrue(s.grantModelCost(image))
            server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "0"))
            server.enqueue(MockResponse().setResponseCode(200))
            http.newCall(req).execute().use { assertEquals(503, it.code) }
            assertEquals(1, server.requestCount)
            assertTrue(s.modelCostAllowed(chat))

            s.modelCostConsent!!.suspendForImport()
            assertFalse(s.grantModelCost(chat))
            assertFalse(s.grantModelCost(image))
            assertThrows(CostConsentIOException::class.java) { http.newCall(req).execute().close() }
            assertEquals(1, server.requestCount)
        }
    }

    @Test fun zeroPaddedRetryAfterDoesNotReplayChatPost() {
        MockWebServer().use { server ->
            val s = store()
            val cfg = config("cost-retry", server.url("/v1").toString())
            s.saveAsMain(cfg, "synthetic-key")
            val target = requireNotNull(s.costTarget(cfg.id))
            assertTrue(s.grantModelCost(target))
            val req = Request.Builder().url(server.url("/v1/chat/completions"))
                .post("{}".toRequestBody()).build()
            server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "00"))
            server.enqueue(success())
            s.costGuardedHttp(OkHttpClient(), target).newCall(req).execute().use {
                assertEquals(1, server.requestCount)
                assertEquals(503, it.code)
            }
        }
    }

    @Test fun configuredFallbackDoesNotInheritMainConsent() = runTest {
        MockWebServer().use { main ->
            MockWebServer().use { standby ->
                val s = store()
                val primary = config("primary", main.url("/v1").toString())
                val fallback = config("fallback", standby.url("/v1").toString())
                s.saveAsMain(primary, "synthetic-main")
                s.save(fallback, "synthetic-fallback")
                assertTrue(s.setMainFallback(0, fallback.id))
                assertTrue(s.grantModelCost(requireNotNull(s.costTarget(primary.id))))
                val adapter = s.mainFallbackChain().first.single()
                denied(adapter)
                assertEquals(0, standby.requestCount)
                assertTrue(s.grantModelCost(requireNotNull(s.costTarget(fallback.id))))
                standby.enqueue(success())
                adapter.complete("fixture", emptyList(), emptyList())
                assertEquals(1, standby.requestCount)
                assertEquals(0, main.requestCount)
            }
        }
    }

    @Test fun imageAdapterSendsOnlyWithMatchingImageScope() = runTest {
        MockWebServer().use { server ->
            val s = store()
            val cfg = config("image-adapter", server.url("/v1").toString())
            s.saveAsMain(cfg, "synthetic-key")
            val chat = requireNotNull(s.costTarget(cfg.id))
            assertTrue(s.grantModelCost(chat))
            val provider = requireNotNull(s.provider(chat.providerId))
            val choice = ImageChoice(provider.id, cfg.model, ImageProtocol.OpenAiImages)
            val caps = ImageCapabilities(supportsEdit = false)
            val model = requireNotNull(s.imageModel(choice, caps))
            val request = ImageRequest("fixture")
            assertTrue(runCatching { model.generate(request) }.exceptionOrNull() is ModelError.CostConsentRequired)
            assertEquals(0, server.requestCount)

            val scope = requireNotNull(s.serviceCostTarget(
                provider, choice.model, choice.protocol.name, Purpose.Image, imageCostOptions(caps),
            ))
            assertTrue(s.grantModelCost(scope))
            server.enqueue(MockResponse().setBody(
                """{"data":[{"b64_json":"iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAACklEQVR4nGNgAAAAAgABSK+kcQAAAABJRU5ErkJggg=="}]}""",
            ))
            assertEquals(1, model.generate(request).images.size)
            assertEquals(1, server.requestCount)
        }
    }

    @Test fun connectionProbeNeedsItsOwnScopeAndStoredKey() = runTest {
        MockWebServer().use { server ->
            val s = store()
            val cfg = config("cost-probe", server.url("/v1").toString())
            val key = "synthetic-key"
            s.saveAsMain(cfg, key)
            val chat = requireNotNull(s.costTarget(cfg.id))
            val probe = requireNotNull(s.costTarget(cfg.id, Purpose.Probe))
            suspend fun test(keyUnderTest: String) = s.probe(
                cfg.kind, cfg.baseUrl, keyUnderTest, null, cfg.model, null, cfg.capabilities, probe.providerId,
            )

            assertTrue(s.grantModelCost(chat))
            assertTrue((test(key) as ProbeResult.Failed).error is ModelError.CostConsentRequired)
            assertEquals(0, server.requestCount)
            assertTrue(s.grantModelCost(probe))
            assertTrue((test("other-key") as ProbeResult.Failed).error is ModelError.CostConsentRequired)
            assertEquals(0, server.requestCount)
            server.enqueue(success())
            assertEquals(ProbeResult.NoToolCall, test(key))
            assertEquals(1, server.requestCount)
        }
    }

    @Test fun unchangedChatGptRefreshChainKeepsConsentAndStaleRefreshCannotOverwriteSignOut() {
        val s = store()
        val account = ChatGptSession("client", "verified-subject", accessToken = "old-access",
            refreshToken = "old-refresh", idToken = "original-id", scopes = listOf(ChatGptAuth.PLAN_SCOPE))
        val provider = s.connectChatGpt(account, emptyList())
        val cfg = config("cost-oauth", provider.baseUrl).copy(kind = provider.kind, providerId = provider.id)
        s.saveAsMain(cfg, null)
        val chat = requireNotNull(s.costTarget(cfg.id))
        assertTrue(s.grantModelCost(chat))

        val rotated = account.copy(accessToken = "new-access", refreshToken = "new-refresh")
        assertTrue(s.replaceChatGptSession(provider.id, account, rotated))
        assertTrue(s.modelCostAllowed(chat))
        val uncertain = rotated.copy(idToken = "different-id")
        assertTrue(s.replaceChatGptSession(provider.id, rotated, uncertain))
        assertFalse(s.modelCostAllowed(chat))

        s.saveChatGptSession(provider.id, uncertain.signedOut())
        assertFalse(s.replaceChatGptSession(provider.id, uncertain, rotated))
        assertFalse(requireNotNull(s.chatGptSession(provider.id)).signedIn)
    }
}
