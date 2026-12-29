package com.wangzan101.mika.calls

import com.wangzan101.mika.R
import com.wangzan101.mika.voice.model.VoiceErrorCategory

/**
 * Maps a voice error category to the user-facing stop / test-failure reason.
 * UNSUPPORTED is the model-unavailable case and uses the localized string via [resolve].
 */
internal fun voiceStopReason(category: VoiceErrorCategory, resolve: (Int) -> String): String = when (category) {
    VoiceErrorCategory.AUTH_FAILED -> "实时语音服务拒绝认证，请检查电话语音凭据和服务开通状态"
    VoiceErrorCategory.RATE_LIMITED -> "实时语音达到服务限额，电话由系统处理"
    VoiceErrorCategory.TIMEOUT, VoiceErrorCategory.NETWORK -> "实时语音连接不可用，电话由系统处理"
    VoiceErrorCategory.UNSUPPORTED -> resolve(R.string.calls_voice_model_unavailable)
    else -> "实时语音服务未能继续，请检查通话配置"
}
