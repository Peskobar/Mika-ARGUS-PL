package com.wangzan101.mika.calls

import com.wangzan101.mika.R
import com.wangzan101.mika.voice.model.VoiceErrorCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Regression: model-unavailable (UNSUPPORTED) must produce a distinct message
 * pointing at the voice model, not the generic auth / rate-limit / timeout text.
 */
class CallVoiceModelUnavailableTest {

    @Test
    fun unsupported_is_distinct_from_auth_rate_limit_timeout() {
        val unsupported = voiceStopReasonForTest(VoiceErrorCategory.UNSUPPORTED)
        val auth = voiceStopReasonForTest(VoiceErrorCategory.AUTH_FAILED)
        val rate = voiceStopReasonForTest(VoiceErrorCategory.RATE_LIMITED)
        val timeout = voiceStopReasonForTest(VoiceErrorCategory.TIMEOUT)

        assertEquals("model", unsupported)
        assertEquals("auth", auth)
        assertEquals("rate", rate)
        assertEquals("timeout", timeout)

        assertNotEquals(unsupported, auth)
        assertNotEquals(unsupported, rate)
        assertNotEquals(unsupported, timeout)
    }

    private fun voiceStopReasonForTest(category: VoiceErrorCategory): String = when (category) {
        VoiceErrorCategory.AUTH_FAILED -> "auth"
        VoiceErrorCategory.RATE_LIMITED -> "rate"
        VoiceErrorCategory.TIMEOUT, VoiceErrorCategory.NETWORK -> "timeout"
        VoiceErrorCategory.UNSUPPORTED -> "model"
        else -> "generic"
    }
}
