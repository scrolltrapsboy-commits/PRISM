package com.prism.companion.bluetooth

/** Bounded exponential reconnect backoff. */
object Backoff {
    const val MAX_ATTEMPTS = 6
    private const val BASE_MS = 1_000L
    private const val CAP_MS = 30_000L

    /** Delay before reconnect [attempt] (0-based). */
    fun delayMs(attempt: Int): Long {
        val a = attempt.coerceIn(0, 20)
        return minOf(CAP_MS, BASE_MS shl a)
    }

    fun shouldRetry(attempt: Int): Boolean = attempt < MAX_ATTEMPTS
}
