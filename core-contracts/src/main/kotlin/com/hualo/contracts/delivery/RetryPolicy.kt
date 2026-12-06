package com.hualo.contracts.delivery

class RetryPolicy(
    val maxAttempts: Int = 5,
    val baseDelayMillis: Long = 1_000L,
    val maxDelayMillis: Long = 64_000L,
    val jitterRatio: Double = 0.2
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be >= 1" }
        require(baseDelayMillis > 0) { "baseDelayMillis must be > 0" }
        require(maxDelayMillis >= baseDelayMillis) { "maxDelayMillis must be >= baseDelayMillis" }
        require(jitterRatio >= 0.0 && jitterRatio <= 1.0) { "jitterRatio must be between 0 and 1" }
    }

    fun shouldRetry(attempt: Int): Boolean {
        require(attempt >= 0) { "attempt must be >= 0" }
        return attempt + 1 < maxAttempts
    }

    fun nextDelayMillis(attempt: Int, random: () -> Double = { Math.random() }): Long {
        require(attempt >= 0) { "attempt must be >= 0" }
        if (!shouldRetry(attempt)) return 0L

        val exponential = baseDelayMillis.toDouble() * Math.pow(2.0, attempt.toDouble())
        val capped = exponential.coerceAtMost(maxDelayMillis.toDouble())
        val jitter = 1.0 + ((random().coerceIn(0.0, 1.0) * 2.0 - 1.0) * jitterRatio)
        return (capped * jitter).toLong().coerceIn(0L, maxDelayMillis)
    }
}
