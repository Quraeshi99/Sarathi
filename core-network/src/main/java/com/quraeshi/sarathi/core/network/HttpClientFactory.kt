package com.quraeshi.sarathi.core.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Shared network timeouts. Values are intentionally conservative for mobile networks. */
object NetworkTimeouts {
    const val CONNECT_SECONDS: Long = 15L
    const val READ_SECONDS: Long = 30L
    const val WRITE_SECONDS: Long = 30L
    const val CALL_TIMEOUT_SECONDS: Long = 60L
}

/** Creates the shared HTTP client used by provider adapters. */
class HttpClientFactory {
    fun create(): OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(NetworkTimeouts.CONNECT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkTimeouts.READ_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkTimeouts.WRITE_SECONDS, TimeUnit.SECONDS)
            .callTimeout(NetworkTimeouts.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
}
