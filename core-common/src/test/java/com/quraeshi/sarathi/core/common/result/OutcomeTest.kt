package com.quraeshi.sarathi.core.common.result

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OutcomeTest {
    @Test
    fun successWrapsValue() {
        val outcome: Outcome<Int> = Outcome.Success(7)

        assertTrue(outcome is Outcome.Success)
        assertEquals(7, outcome.getOrNull())
    }

    @Test
    fun failureCarriesErrorAndNoValue() {
        val cause = IllegalStateException("boom")
        val error = AppError(code = ErrorCode.NETWORK, message = "offline", cause = cause)
        val outcome: Outcome<String> = Outcome.Failure(error)

        assertTrue(outcome is Outcome.Failure)
        assertEquals(error, (outcome as Outcome.Failure).error)
        assertNull(outcome.getOrNull())
    }

    @Test
    fun mapTransformsSuccessOnly() {
        val success: Outcome<Int> = Outcome.Success(2)
        val failure: Outcome<Int> = Outcome.Failure(AppError(ErrorCode.UNKNOWN, "failed"))

        assertEquals(Outcome.Success(4), success.map { it * 2 })
        assertEquals(failure, failure.map { it * 2 })
    }

    @Test
    fun boundaryValuesArePreserved() {
        val empty = Outcome.Success("")
        val zero = Outcome.Success(0)

        assertEquals("", empty.getOrNull())
        assertEquals(0, zero.getOrNull())
    }
}
