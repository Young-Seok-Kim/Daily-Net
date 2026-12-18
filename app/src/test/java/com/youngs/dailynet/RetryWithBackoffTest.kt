package com.youngs.dailynet

import com.youngs.dailynet.util.retryWithBackoff
import org.junit.Assert.assertEquals
import org.junit.Test

class RetryWithBackoffTest {
    private var attempts = 0
    private var successes = 0
    private val delays = mutableListOf<Long>()

    private fun run(succeedOn: Int) = retryWithBackoff(
        retries = 3,
        baseDelayMs = 2_000,
        schedule = { delayMs, action -> delays += delayMs; action() },
        attempt = { onResult -> attempts++; onResult(attempts == succeedOn) },
        onSuccess = { successes++ }
    )

    @Test
    fun successDoesNotRetry() {
        run(succeedOn = 1)
        assertEquals(1, attempts)
        assertEquals(1, successes)
        assertEquals(emptyList<Long>(), delays)
    }

    @Test
    fun retriesUntilSuccess() {
        run(succeedOn = 3)
        assertEquals(3, attempts)
        assertEquals(1, successes)
        assertEquals(listOf(2_000L, 4_000L), delays)
    }

    @Test
    fun givesUpAfterAllRetries() {
        run(succeedOn = -1)
        assertEquals(4, attempts)
        assertEquals(0, successes)
        assertEquals(listOf(2_000L, 4_000L, 8_000L), delays)
    }
}