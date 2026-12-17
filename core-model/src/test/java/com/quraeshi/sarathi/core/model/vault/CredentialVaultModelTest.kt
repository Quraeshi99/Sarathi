package com.quraeshi.sarathi.core.model.vault

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CredentialVaultModelTest {
    private fun entry(
        id: String = "bank",
        targetType: CredentialTargetType = CredentialTargetType.APP,
        target: String = "com.example.bank",
    ) = CredentialEntry(id = id, label = "Bank", targetType = targetType, target = target)

    @Test
    fun `entry validation checks id label and target shape`() {
        assertNull(CredentialPolicy.validateEntry(entry()))
        assertNull(
            CredentialPolicy.validateEntry(
                entry(targetType = CredentialTargetType.WEBSITE, target = "example.com"),
            ),
        )
        assertEquals(CredentialError.INVALID_ID, CredentialPolicy.validateEntry(entry(id = "has space")))
        assertEquals(CredentialError.INVALID_ID, CredentialPolicy.validateEntry(entry(id = "")))
        assertEquals(CredentialError.BLANK_LABEL, CredentialPolicy.validateEntry(entry().copy(label = "   ")))
        assertEquals(
            CredentialError.LABEL_TOO_LONG,
            CredentialPolicy.validateEntry(entry().copy(label = "x".repeat(61))),
        )
        assertEquals(CredentialError.INVALID_TARGET, CredentialPolicy.validateEntry(entry(target = "bank")))
        assertEquals(
            CredentialError.INVALID_TARGET,
            CredentialPolicy.validateEntry(
                entry(targetType = CredentialTargetType.WEBSITE, target = "https://example.com/login"),
            ),
        )
        assertEquals(
            CredentialError.INVALID_TARGET,
            CredentialPolicy.validateEntry(
                entry(targetType = CredentialTargetType.WEBSITE, target = "localhost"),
            ),
        )
    }

    @Test
    fun `secret validation rejects blanks and oversized values`() {
        assertNull(CredentialPolicy.validateSecret(CredentialSecret("user", "pass")))
        assertNull(CredentialPolicy.validateSecret(CredentialSecret("", "pass")))
        assertEquals(CredentialError.EMPTY_SECRET, CredentialPolicy.validateSecret(CredentialSecret("", "")))
        assertEquals(
            CredentialError.EMPTY_SECRET,
            CredentialPolicy.validateSecret(CredentialSecret("u", "p".repeat(513))),
        )
    }

    @Test
    fun `domains match exactly and reject subdomains suffixes and cross-domain tricks`() {
        assertTrue(CredentialPolicy.matchesWebsite("example.com", "example.com"))
        assertTrue(CredentialPolicy.matchesWebsite("example.com", "EXAMPLE.COM"))
        assertTrue(CredentialPolicy.matchesWebsite("example.com", "www.example.com"))
        assertTrue(CredentialPolicy.matchesWebsite("www.example.com", "example.com"))
        assertFalse(CredentialPolicy.matchesWebsite("example.com", "evil.example.com"))
        assertFalse(CredentialPolicy.matchesWebsite("example.com", "example.com.evil.com"))
        assertFalse(CredentialPolicy.matchesWebsite("example.com", "example.co"))
        assertFalse(CredentialPolicy.matchesWebsite("example.com", "example.com/login"))
        assertFalse(CredentialPolicy.matchesWebsite("example.com", "user@example.com"))
        assertNull(CredentialPolicy.normalizedDomain("-bad.example.com"))
        assertNull(CredentialPolicy.normalizedDomain("singlelabel"))
    }

    @Test
    fun `app target matching is package exact and website target uses domain rules`() {
        val app = entry()
        assertTrue(CredentialPolicy.matchesTarget(app, CredentialTargetType.APP, "com.example.bank"))
        assertFalse(CredentialPolicy.matchesTarget(app, CredentialTargetType.APP, "com.example.bank2"))
        assertFalse(CredentialPolicy.matchesTarget(app, CredentialTargetType.WEBSITE, "com.example.bank"))

        val site = entry(targetType = CredentialTargetType.WEBSITE, target = "example.com")
        assertTrue(CredentialPolicy.matchesTarget(site, CredentialTargetType.WEBSITE, "www.example.com"))
        assertFalse(CredentialPolicy.matchesTarget(site, CredentialTargetType.WEBSITE, "evil.example.com"))
    }

    @Test
    fun `broker allows an approved matching fill and returns only the requested field`() {
        val entry = entry()
        val secret = CredentialSecret("user-name", "super-secret-password")
        val passwordRequest =
            CredentialFillRequest("bank", CredentialTargetType.APP, "com.example.bank", CredentialField.PASSWORD)
        val usernameRequest = passwordRequest.copy(field = CredentialField.USERNAME)

        val password =
            CredentialBroker.resolve(
                passwordRequest,
                entry,
                secret,
                CredentialFillContext(userApproved = true),
            )
        val username =
            CredentialBroker.resolve(
                usernameRequest,
                entry,
                secret,
                CredentialFillContext(activeSessionGrant = true),
            )

        assertTrue(password.allowed)
        assertEquals("super-secret-password", password.value)
        assertEquals("user-name", username.value)
        assertFalse(password.toString().contains("super-secret-password"))
        assertFalse(secret.toString().contains("super-secret-password"))
        assertFalse(secret.toString().contains("user-name"))
    }

    @Test
    fun `broker fails closed for unattended runs untrusted context mismatch and missing approval`() {
        val entry = entry()
        val secret = CredentialSecret("u", "p")
        val request =
            CredentialFillRequest("bank", CredentialTargetType.APP, "com.example.bank", CredentialField.PASSWORD)

        fun reason(
            request: CredentialFillRequest =
                CredentialFillRequest("bank", CredentialTargetType.APP, "com.example.bank", CredentialField.PASSWORD),
            storedEntry: CredentialEntry? = entry,
            secret: CredentialSecret? = CredentialSecret("u", "p"),
            context: CredentialFillContext = CredentialFillContext(userApproved = true),
        ) = CredentialBroker.resolve(request, storedEntry, secret, context)

        assertEquals(
            FillDenyReason.UNATTENDED_RUN,
            reason(context = CredentialFillContext(userApproved = true, unattendedRun = true)).denied,
        )
        assertEquals(
            FillDenyReason.UNTRUSTED_CONTEXT,
            reason(context = CredentialFillContext(userApproved = true, trustedPromptContext = false)).denied,
        )
        assertEquals(FillDenyReason.NOT_APPROVED, reason(context = CredentialFillContext()).denied)
        assertEquals(FillDenyReason.UNKNOWN_ENTRY, reason(storedEntry = null).denied)
        assertEquals(FillDenyReason.UNKNOWN_ENTRY, reason(request = request.copy(entryId = "other")).denied)
        assertEquals(
            FillDenyReason.TARGET_MISMATCH,
            reason(request = request.copy(target = "com.example.other")).denied,
        )
        assertEquals(FillDenyReason.EMPTY_SECRET, reason(secret = null).denied)
        assertEquals(FillDenyReason.EMPTY_SECRET, reason(secret = CredentialSecret("u", "")).denied)
        assertNull(reason().denied)
        assertNotNull(request)
        assertEquals("p", secret.password)
    }

    @Test
    fun `use credential request serializes without any secret fields`() {
        val request =
            CredentialFillRequest("bank", CredentialTargetType.WEBSITE, "example.com", CredentialField.USERNAME)
        val json = CredentialFillRequestCodec.encode(request)

        assertTrue(json.contains("use_credential"))
        assertTrue(json.contains("\"field\":\"username\""))
        assertFalse(json.contains("password"))
        assertFalse(json.contains("secret"))
        assertEquals(request, CredentialFillRequestCodec.decode(json))
        assertNull(CredentialFillRequestCodec.decode(json.dropLast(1) + ",\"secret\":\"x\"}"))
        assertNull(CredentialFillRequestCodec.decode("{\"action\":\"tap\"}"))
        assertNull(CredentialFillRequestCodec.decode("not json"))
    }

    @Test
    fun `lockout policy permits retries then locks and resets after cooldown or success`() {
        val policy = VaultLockoutPolicy(maxFailures = 3, lockoutMillis = 1_000L)

        assertEquals(VaultAuthState.ALLOWED, policy.stateAt(now = 0L))
        policy.recordFailure(now = 0L)
        policy.recordFailure(now = 10L)
        assertEquals(VaultAuthState.ALLOWED, policy.stateAt(now = 10L))
        policy.recordFailure(now = 20L)
        assertEquals(VaultAuthState.LOCKED_OUT, policy.stateAt(now = 21L))
        assertEquals(999L, policy.remainingLockMillis(now = 21L))
        assertEquals(VaultAuthState.ALLOWED, policy.stateAt(now = 1_020L))

        policy.recordFailure(now = 2_000L)
        policy.recordSuccess()
        assertEquals(0, policy.failures)
        assertEquals(VaultAuthState.ALLOWED, policy.stateAt(now = 2_000L))

        policy.recordFailure(now = 3_000L, permanentLockout = true)
        assertEquals(VaultAuthState.PERMANENTLY_LOCKED, policy.stateAt(now = 3_001L))
    }
}
