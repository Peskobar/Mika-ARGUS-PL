package com.wangzan101.mika.calls

import android.content.Context
import com.wangzan101.mika.R
import com.wangzan101.mika.voice.model.VoiceErrorCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.mockito.Mockito

/**
 * Regression: model-unavailable (UNSUPPORTED) must produce a distinct message
 * pointing at the voice model, not the generic auth / rate-limit / timeout text.
 * Calls the production mapper.
 */
class CallVoiceModelUnavailableTest {

    @Test
    fun unsupported_is_distinct_from_auth_rate_limit_timeout() {
        val app = Mockito.mock(Context::class.java)
        Mockito.`when`(app.getString(R.string.calls_voice_model_unavailable))
            .thenReturn("Selected voice model is unavailable. Choose another model.")

        val unsupported = voiceStopReason(app, VoiceErrorCategory.UNSUPPORTED)
        val auth = voiceStopReason(app, VoiceErrorCategory.AUTH_FAILED)
        val rate = voiceStopReason(app, VoiceErrorCategory.RATE_LIMITED)
        val timeout = voiceStopReason(app, VoiceErrorCategory.TIMEOUT)

        assertEquals("Selected voice model is unavailable. Choose another model.", unsupported)
        assertNotEquals(unsupported, auth)
        assertNotEquals(unsupported, rate)
        assertNotEquals(unsupported, timeout)
    }
}
