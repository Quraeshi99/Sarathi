package com.quraeshi.sarathi.core.common.logging

/**
 * Project logging boundary. Implementations must never log API keys, credentials,
 * screen content, transcripts, or other user data.
 */
interface AppLogger {
    fun debug(
        tag: String,
        message: String,
    )

    fun info(
        tag: String,
        message: String,
    )

    fun warn(
        tag: String,
        message: String,
        throwable: Throwable? = null,
    )

    fun error(
        tag: String,
        message: String,
        throwable: Throwable? = null,
    )
}
