package com.quraeshi.sarathi.core.model.provider

/** Stable failure categories for a provider connection check. */
enum class ConnectionFailure {
    MISSING_KEY,
    INVALID_ENDPOINT,
    UNAUTHORIZED,
    RATE_LIMITED,
    SERVER_ERROR,
    NETWORK,
    TIMEOUT,
    UNKNOWN,
}

/** Outcome of one provider connection test; never contains key material. */
data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long,
    val failure: ConnectionFailure? = null,
) {
    companion object {
        // HTTP categories are separated so the UI can explain the fix, not just "failed".
        const val HTTP_UNAUTHORIZED: Int = 401
        const val HTTP_FORBIDDEN: Int = 403
        const val HTTP_RATE_LIMITED: Int = 429
        const val HTTP_SERVER_ERROR: Int = 500

        fun failure(
            category: ConnectionFailure,
            latencyMs: Long = 0L,
        ): ConnectionTestResult = ConnectionTestResult(success = false, latencyMs = latencyMs, failure = category)

        fun success(latencyMs: Long): ConnectionTestResult =
            ConnectionTestResult(success = true, latencyMs = latencyMs, failure = null)
    }
}

/** Last connection test persisted for one provider. */
data class ProviderTestRecord(
    val providerId: String,
    val result: ConnectionTestResult,
    val testedAt: Long,
)

/** Safely reports whether a provider responded and how long it took. */
interface ProviderConnectionTester {
    suspend fun test(providerId: String): ConnectionTestResult
}
