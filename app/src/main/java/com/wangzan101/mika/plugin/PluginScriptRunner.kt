package com.wangzan101.mika.plugin

import com.wangzan101.mika.core.tool.ScriptResult
import com.wangzan101.mika.core.tool.ScriptRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Runs a user-enabled plugin in the app UID. The child process does not isolate files or network. */
class PluginScriptRunner(
    private val shell: String = "/system/bin/sh",
    private val envProvider: () -> Map<String, String> = { emptyMap() },
) : ScriptRunner {
    override suspend fun run(script: File, argsFile: File, env: Map<String, String>, timeoutMs: Long): ScriptResult =
        execute(listOf(shell, script.absolutePath, argsFile.absolutePath), envProvider() + env +
            ("MIKA_ARGS_FILE" to argsFile.absolutePath), null, timeoutMs)

    override suspend fun runStdin(script: File, stdin: String, env: Map<String, String>, timeoutMs: Long): ScriptResult =
        execute(listOf(shell, script.absolutePath), env, stdin, timeoutMs)

    private suspend fun execute(command: List<String>, env: Map<String, String>, stdin: String?, timeoutMs: Long): ScriptResult =
        runInterruptible(Dispatchers.IO) {
            val builder = ProcessBuilder(command)
            builder.environment().apply {
                keys.retainAll(RUNTIME_ENV)
                putAll(env)
            }
            val process = builder.start()
            try {
                val stdout = CompletableFuture.supplyAsync { readCapped(process.inputStream, MAX_OUTPUT_BYTES) }
                val stderr = CompletableFuture.supplyAsync { readCapped(process.errorStream, MAX_OUTPUT_BYTES) }
                if (stdin == null) process.outputStream.close()
                else CompletableFuture.runAsync {
                    runCatching { process.outputStream.use { it.write(stdin.toByteArray(Charsets.UTF_8)) } }
                }
                val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    process.waitFor(2, TimeUnit.SECONDS)
                }
                fun read(future: CompletableFuture<String>): String =
                    runCatching { future.get(2, TimeUnit.SECONDS) }.getOrDefault("")
                ScriptResult(if (finished) process.exitValue() else -1, read(stdout), read(stderr), !finished)
            } finally {
                if (process.isAlive) process.destroyForcibly()
            }
        }

    private companion object {
        val RUNTIME_ENV = setOf("PATH", "HOME", "TMPDIR", "LANG", "LC_ALL", "ANDROID_ROOT", "ANDROID_DATA")
    }
}

/** 插件脚本输出最多进内存这么多;再多的丢弃(免得一个脚本把内存写爆)。 */
private const val MAX_OUTPUT_BYTES = 1_000_000

/** 读 [input] 最多 [maxBytes] 字节,其余读完丢弃后返回。 */
internal fun readCapped(input: java.io.InputStream, maxBytes: Int): String {
    val out = java.io.ByteArrayOutputStream()
    val chunk = ByteArray(8192)
    var total = 0
    while (total < maxBytes) {
        val n = input.read(chunk, 0, minOf(chunk.size, maxBytes - total))
        if (n < 0) break
        out.write(chunk, 0, n)
        total += n
    }
    while (input.read(chunk) >= 0) { /* drain the rest so the process isn't blocked on a full pipe */ }
    return String(out.toByteArray(), Charsets.UTF_8)
}
