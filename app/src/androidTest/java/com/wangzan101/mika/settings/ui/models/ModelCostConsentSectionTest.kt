package com.wangzan101.mika.settings.ui.models

import android.app.KeyguardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wangzan101.mika.R
import com.wangzan101.mika.core.model.Capabilities
import com.wangzan101.mika.core.model.ModelRole
import com.wangzan101.mika.core.model.usage.ModelCostConsent
import com.wangzan101.mika.settings.AesGcmKeyCipher
import com.wangzan101.mika.settings.ProviderConfig
import com.wangzan101.mika.settings.ProviderStore
import com.wangzan101.mika.settings.RoleChoice
import com.wangzan101.mika.settings.choose
import com.wangzan101.mika.settings.costTarget
import com.wangzan101.mika.settings.save
import com.wangzan101.mika.ui.theme.MikaTheme
import javax.crypto.KeyGenerator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelCostConsentSectionTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val tmp = TemporaryFolder()

    @Test fun ordinaryConfirmationWithoutDeviceLockCannotGrantConsent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeFalse(context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true)
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val policy = ModelCostConsent()
        val store = ProviderStore(tmp.root, AesGcmKeyCipher { key }, modelCostConsent = policy)
        val config = ProviderConfig(
            "cost-android", ProviderConfig.Kind.OpenAiCompat, "http://127.0.0.1:9/v1", "fixture-model",
            Capabilities(toolCalls = true, vision = false, contextTokens = 64_000, reasoning = false),
            name = "Fixture",
        )
        store.save(config, "synthetic-key")
        assertTrue(store.choose(ModelRole.Main, RoleChoice.Model(config.id)))
        val target = requireNotNull(store.costTarget(config.id))
        val provider = requireNotNull(store.provider(target.providerId))
        compose.setContent { MikaTheme { Column { ModelCostConsentSection(store, provider) } } }

        compose.onNodeWithText(context.getString(R.string.argus_cost_target_label, config.model,
            context.getString(R.string.argus_cost_chat))).performClick()
        compose.onNodeWithText(context.getString(R.string.argus_cost_confirm_title)).assertIsDisplayed()
        assertFalse(policy.allows(target))
        compose.onNodeWithText(context.getString(R.string.argus_cost_confirm)).performClick()
        compose.onNodeWithText(context.getString(R.string.argus_cost_device_lock)).assertIsDisplayed()
        assertFalse(policy.allows(target))
    }
}
