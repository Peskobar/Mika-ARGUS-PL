package com.wangzan101.mika.plugin

import com.wangzan101.mika.core.tool.ScriptRunner
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 提示词钩子:把拼好的系统提示词依次过每个启用了 `promptTransform` 的插件脚本(stdin 进原提示词、stdout 出改写后)。
 * 单个脚本 3 秒超时或非零退出就用原提示词继续;`MIKA_MODEL` 进脚本环境,按模型作用域。结果按(内容 + 模型)缓存。
 */
class PluginPromptHook(
    private val registry: PluginRegistry,
    private val runner: ScriptRunner,
    private val modelName: () -> String,
    private val env: () -> Map<String, String> = { emptyMap() },
    private val timeoutMs: Long = 3000,
    private val enabled: Boolean = true,
) {
    private data class CacheKey(val prompt: String, val model: String, val scripts: List<Pair<File, Long>>)
    private val lock = Mutex()
    private var cached: Pair<CacheKey, String>? = null

    suspend fun transform(prompt: String): String = lock.withLock {
        if (!enabled) return@withLock prompt
        val scripts = selectedScripts()
        val model = modelName()
        val environment = env() + ("MIKA_MODEL" to model)
        val key = CacheKey(prompt, model, scripts)
        if (environment.size == 1) cached?.takeIf { it.first == key }?.let { return@withLock it.second }
        var result = prompt
        var cacheable = environment.size == 1
        for ((file, _) in scripts) {
            if (selectedScripts() != scripts) return@withLock prompt
            val transformed = runner.runStdin(file, result, environment, timeoutMs)
            if (!transformed.timedOut && transformed.exitCode == 0 && transformed.stdout.isNotBlank()) result = transformed.stdout
            else cacheable = false
        }
        if (selectedScripts() != scripts) return@withLock prompt
        cached = if (cacheable) key to result else null
        result
    }

    private fun selectedScripts(): List<Pair<File, Long>> = registry.enabledPlugins().mapNotNull { record ->
        val path = registry.manifest(record.id)?.promptTransform ?: return@mapNotNull null
        val directory = registry.pluginDir(record.id) ?: return@mapNotNull null
        File(directory, path).let { it to it.lastModified() }
    }
}
