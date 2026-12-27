package com.wangzan101.mika.calls

import com.wangzan101.mika.R
import com.wangzan101.mika.voice.model.VoiceErrorCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Regression: model-unavailable (UNSUPPORTED) must produce a distinct message
 * pointing at the voice model, not the generic auth / rate-limit / timeout text.
 * Injects a plain resolver lambda; no Mockito.
 */
class CallVoiceModelUnavailableTest {

    @Test
    fun unsupported_is_distinct_from_auth_rate_limit_timeout() {
        val resolve: (Int) -> String = { id ->
            if (id == R.string.calls_voice_model_unavailable) "Selected voice model is unavailable. Choose another model."
            else "other"
        }

        val unsupported = voiceStopReason(VoiceErrorCategory.UNSUPPORTED, resolve)
        val auth = voiceStopReason(VoiceErrorCategory.AUTH_FAILED, resolve)
        val rate = voiceStopReason(VoiceErrorCategory.RATE_LIMITED, resolve)
        val timeout = voiceStopReason(VoiceErrorCategory.TIMEOUT, resolve)

        assertEquals("Selected voice model is unavailable. Choose another model.", unsupported)
        assertNotEquals(unsupported, auth)
        assertNotEquals(unsupported, rate)
        assertNotEquals(unsupported, timeout)
    }
}
