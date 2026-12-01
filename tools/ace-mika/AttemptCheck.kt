package com.wangzan101.mika.core.model.usage

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

fun main() {
    var allowed = false
    val seen = mutableListOf<Int>()
    val retries = mutableListOf<Int>()
    val attempts = ModelHttpAttempts(beforeEveryAttempt = {
        seen += it
        check(allowed)
    }, beforeRetry = { retries += it })
    check(runCatching { attempts.start() }.isFailure && attempts.started == 0)
    allowed = true
    attempts.start()
    attempts.start()
    check(attempts.started == 2 && retries == listOf(1))
    allowed = false
    check(runCatching { attempts.start() }.isFailure && attempts.started == 2)
    check(seen == listOf(0, 0, 1, 2))
    println("PASS initial denial, retry, and revocation without incrementing denied attempts")

    val retryDenied = ModelHttpAttempts(beforeRetry = { error("retry denied") })
    retryDenied.start()
    check(runCatching { retryDenied.start() }.isFailure && retryDenied.started == 1)
    println("PASS existing retry-only guard")

    repeat(25) {
        val start = CountDownLatch(1)
        val passed = AtomicInteger()
        val blocked = AtomicInteger()
        val shared = ModelHttpAttempts(beforeEveryAttempt = { n -> check(n < 4) })
        val pool = Executors.newFixedThreadPool(16)
        try {
            repeat(16) {
                pool.submit {
                    start.await()
                    if (runCatching { shared.start() }.isSuccess) passed.incrementAndGet()
                    else blocked.incrementAndGet()
                }
            }
            start.countDown()
            pool.shutdown()
            check(pool.awaitTermination(10, TimeUnit.SECONDS))
            check(shared.started == 4 && passed.get() == 4 && blocked.get() == 12)
        } finally {
            pool.shutdownNow()
        }
    }
    println("PASS 25 concurrent admission rounds: exactly four allowed in each")
}
