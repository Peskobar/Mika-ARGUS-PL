package com.wangzan101.mika.settings

import com.wangzan101.mika.core.model.Capabilities
import com.wangzan101.mika.core.model.ChatModel
import com.wangzan101.mika.core.model.ModelError
import com.wangzan101.mika.core.model.ModelRole
import com.wangzan101.mika.core.model.usage.ModelCostConsent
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
    private fun success() = MockResponse().setHeader("Content-Type", "application/json")
        .setBody("""{"choices":[{"message":{"content":"hi"},"finish_reason":"stop"}]}""")

    private suspend fun denied(model: ChatModel) {
        try {
            model.complete("test", emptyList(), emptyList())
            fail("Expected the model consent gate to block before sending")
        } catch (_: ModelError.BadResponse) {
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
}
