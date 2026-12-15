package com.quraeshi.sarathi.core.common.result

/** Machine-readable failure category used across Sarathi. */
enum class ErrorCode {
    NETWORK,
    PERMISSION,
    PROVIDER,
    VALIDATION,
    STORAGE,
    UNKNOWN,
}

/**
 * Error payload carried by [Outcome.Failure].
 *
 * [message] must never contain API keys, secrets, or raw user content.
 */
data class AppError(
    val code: ErrorCode,
    val message: String,
    val cause: Throwable? = null,
)

/**
 * Result type used at module boundaries instead of throwing exceptions for expected failures.
 */
sealed interface Outcome<out T> {
    data class Success<out T>(
        val value: T,
    ) : Outcome<T>

    data class Failure(
        val error: AppError,
    ) : Outcome<Nothing>
}

/** Returns the value on success or null on failure. */
fun <T> Outcome<T>.getOrNull(): T? =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> null
    }

/** Maps a successful value while preserving a failure unchanged. */
inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(value))
        is Outcome.Failure -> this
    }
