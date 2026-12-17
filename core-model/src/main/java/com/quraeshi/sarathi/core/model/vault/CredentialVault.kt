package com.quraeshi.sarathi.core.model.vault

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Where a credential is allowed to be filled. */
@Serializable
enum class CredentialTargetType {
    @SerialName("app")
    APP,

    @SerialName("website")
    WEBSITE,
}

/** Non-secret metadata shown in the vault list and shared with the planner. */
@Serializable
data class CredentialEntry(
    val id: String,
    val label: String,
    val targetType: CredentialTargetType,
    val target: String,
)

/** Secret pair held only inside the encrypted vault and released by the broker. */
@Serializable
data class CredentialSecret(
    val username: String,
    val password: String,
) {
    /** Never expose secret material through logs, debug output or string templates. */
    override fun toString(): String = "CredentialSecret(redacted)"

    fun valueFor(field: CredentialField): String =
        when (field) {
            CredentialField.USERNAME -> username
            CredentialField.PASSWORD -> password
        }
}

/** Field the broker is allowed to fill. */
@Serializable
enum class CredentialField {
    @SerialName("username")
    USERNAME,

    @SerialName("password")
    PASSWORD,
}

/**
 * The only credential-related shape that can reach planner state: entry id, verified target, and
 * field role. It carries no username, password, or secret material.
 */
@Serializable
@SerialName("use_credential")
data class CredentialFillRequest(
    val entryId: String,
    val targetType: CredentialTargetType,
    val target: String,
    val field: CredentialField,
)

/** Strict wire schema for the planner intent that asks to fill one vault field. */
object CredentialFillRequestCodec {
    const val ACTION = "use_credential"

    private const val ENTRY_ID = "entryId"
    private const val TARGET_TYPE = "targetType"
    private const val TARGET = "target"
    private const val FIELD = "field"
    private val KEYS = setOf("action", ENTRY_ID, TARGET_TYPE, TARGET, FIELD)

    fun encode(request: CredentialFillRequest): String =
        buildJsonObject {
            put("action", ACTION)
            put(ENTRY_ID, request.entryId)
            put(TARGET_TYPE, request.targetType.name.lowercase())
            put(TARGET, request.target)
            put(FIELD, request.field.name.lowercase())
        }.toString()

    @Suppress("ReturnCount")
    fun decode(raw: String): CredentialFillRequest? {
        val root = parseObject(raw) ?: return null
        if (root.keys != KEYS) {
            return null
        }
        if (root.stringValue("action") != ACTION) {
            return null
        }
        val entryId = root.stringValue(ENTRY_ID) ?: return null
        val targetType =
            root.stringValue(TARGET_TYPE)?.let { value ->
                CredentialTargetType.entries.firstOrNull { type -> type.name.equals(value, ignoreCase = true) }
            } ?: return null
        val target = root.stringValue(TARGET) ?: return null
        val field =
            root.stringValue(FIELD)?.let { value ->
                CredentialField.entries.firstOrNull { candidate -> candidate.name.equals(value, ignoreCase = true) }
            } ?: return null
        return CredentialFillRequest(entryId = entryId, targetType = targetType, target = target, field = field)
    }

    private fun parseObject(raw: String): JsonObject? =
        runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull()

    private fun JsonObject.stringValue(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { value -> value.isString }?.content
}

/** Validation failures returned without echoing the offending value. */
enum class CredentialError {
    INVALID_ID,
    BLANK_LABEL,
    LABEL_TOO_LONG,
    INVALID_TARGET,
    EMPTY_SECRET,
    TOO_MANY_ENTRIES,
    STORAGE_FAILURE,
}

/** Checks metadata, targets, and domains without touching secret values in messages. */
object CredentialPolicy {
    const val MAX_ID_CHARS = 64
    const val MAX_LABEL_CHARS = 60
    const val MAX_TARGET_CHARS = 253
    const val MAX_SECRET_CHARS = 512
    const val MAX_ENTRIES = 100
    private const val MIN_DOMAIN_LABELS = 2

    private const val WWW_PREFIX = "www."
    private val BARE_HOST_PATTERN = Regex("^[a-z0-9.-]+$")
    private val ID_PATTERN = Regex("^[A-Za-z0-9_-]{1,$MAX_ID_CHARS}$")
    private val PACKAGE_PATTERN = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    private val DOMAIN_LABEL_PATTERN = Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$")

    fun validateEntry(entry: CredentialEntry): CredentialError? =
        when {
            !ID_PATTERN.matches(entry.id) -> CredentialError.INVALID_ID
            entry.label.isBlank() -> CredentialError.BLANK_LABEL
            entry.label.trim().length > MAX_LABEL_CHARS -> CredentialError.LABEL_TOO_LONG
            validateTarget(entry.targetType, entry.target) != null -> CredentialError.INVALID_TARGET
            else -> null
        }

    fun validateTarget(
        type: CredentialTargetType,
        rawTarget: String,
    ): CredentialError? {
        val target = rawTarget.trim()
        if (target.isEmpty() || target.length > MAX_TARGET_CHARS) {
            return CredentialError.INVALID_TARGET
        }
        val valid =
            when (type) {
                CredentialTargetType.APP -> PACKAGE_PATTERN.matches(target)
                CredentialTargetType.WEBSITE -> normalizedDomain(target) != null
            }
        return if (valid) null else CredentialError.INVALID_TARGET
    }

    fun validateSecret(secret: CredentialSecret): CredentialError? =
        when {
            secret.username.isBlank() && secret.password.isBlank() -> CredentialError.EMPTY_SECRET
            secret.username.length > MAX_SECRET_CHARS -> CredentialError.EMPTY_SECRET
            secret.password.length > MAX_SECRET_CHARS -> CredentialError.EMPTY_SECRET
            else -> null
        }

    /** Lower-cases a bare hostname and drops a single leading www; rejects schemes and paths. */
    @Suppress("ReturnCount")
    fun normalizedDomain(rawHost: String): String? {
        var host = rawHost.trim().lowercase()
        if (host.isEmpty() || !BARE_HOST_PATTERN.matches(host)) {
            return null
        }
        host = host.removeSuffix(".").removePrefix(WWW_PREFIX)
        val labels = host.split('.')
        if (labels.size < MIN_DOMAIN_LABELS || labels.any { label -> !DOMAIN_LABEL_PATTERN.matches(label) }) {
            return null
        }
        return host
    }

    /** True only for an exact normalized domain match; subdomains and suffixes never match. */
    fun matchesWebsite(
        allowedDomain: String,
        actualHost: String,
    ): Boolean {
        val allowed = normalizedDomain(allowedDomain) ?: return false
        val actual = normalizedDomain(actualHost) ?: return false
        return allowed == actual
    }

    fun matchesTarget(
        entry: CredentialEntry,
        targetType: CredentialTargetType,
        target: String,
    ): Boolean =
        when {
            entry.targetType != targetType -> false
            targetType == CredentialTargetType.APP -> entry.target == target.trim()
            else -> matchesWebsite(entry.target, target)
        }
}

/** Metadata store for the local vault; secrets are written but never listed. */
interface CredentialVault {
    suspend fun list(): List<CredentialEntry>

    suspend fun save(
        entry: CredentialEntry,
        secret: CredentialSecret,
    ): CredentialError?

    suspend fun remove(id: String)

    suspend fun clear()
}

/** Narrow secret read path used only by the fill broker. */
interface CredentialSecretProvider {
    suspend fun secretFor(entryId: String): CredentialSecret?
}

/** Runtime conditions checked before a fill can be approved. */
data class CredentialFillContext(
    val userApproved: Boolean = false,
    val activeSessionGrant: Boolean = false,
    val unattendedRun: Boolean = false,
    val trustedPromptContext: Boolean = true,
)

/** Why a fill was refused; the UI maps these to localized text. */
enum class FillDenyReason {
    UNATTENDED_RUN,
    UNTRUSTED_CONTEXT,
    UNKNOWN_ENTRY,
    TARGET_MISMATCH,
    NOT_APPROVED,
    EMPTY_SECRET,
}

/** Outcome of a brokered fill; [value] is only present while the executor types one field. */
data class CredentialFillOutcome(
    val value: String? = null,
    val denied: FillDenyReason? = null,
) {
    val allowed: Boolean
        get() = value != null && denied == null

    override fun toString(): String =
        if (allowed) "CredentialFillOutcome(allowed)" else "CredentialFillOutcome(denied=$denied)"
}

/** Decides whether one field may be filled and returns only that field's value. */
object CredentialBroker {
    @Suppress("ReturnCount")
    fun resolve(
        request: CredentialFillRequest,
        entry: CredentialEntry?,
        secret: CredentialSecret?,
        context: CredentialFillContext,
    ): CredentialFillOutcome {
        if (context.unattendedRun) {
            return CredentialFillOutcome(denied = FillDenyReason.UNATTENDED_RUN)
        }
        if (!context.trustedPromptContext) {
            return CredentialFillOutcome(denied = FillDenyReason.UNTRUSTED_CONTEXT)
        }
        if (entry == null || entry.id != request.entryId) {
            return CredentialFillOutcome(denied = FillDenyReason.UNKNOWN_ENTRY)
        }
        if (!CredentialPolicy.matchesTarget(entry, request.targetType, request.target)) {
            return CredentialFillOutcome(denied = FillDenyReason.TARGET_MISMATCH)
        }
        if (!context.userApproved && !context.activeSessionGrant) {
            return CredentialFillOutcome(denied = FillDenyReason.NOT_APPROVED)
        }
        if (secret == null) {
            return CredentialFillOutcome(denied = FillDenyReason.EMPTY_SECRET)
        }
        val value = secret.valueFor(request.field).takeIf { it.isNotEmpty() }
        return if (value == null) {
            CredentialFillOutcome(denied = FillDenyReason.EMPTY_SECRET)
        } else {
            CredentialFillOutcome(value = value)
        }
    }
}

/** Result of checking whether another authentication attempt is allowed. */
enum class VaultAuthState {
    ALLOWED,
    LOCKED_OUT,
    PERMANENTLY_LOCKED,
}

/**
 * Local failure limit and cool-down for vault authentication, layered on top of the system
 * biometric lockout so repeated failures cannot be retried in a tight loop.
 */
class VaultLockoutPolicy(
    private val maxFailures: Int = DEFAULT_MAX_FAILURES,
    private val lockoutMillis: Long = DEFAULT_LOCKOUT_MILLIS,
) {
    var failures: Int = 0
        private set
    private var lockedUntil: Long = 0L
    private var permanent: Boolean = false

    fun stateAt(now: Long): VaultAuthState =
        when {
            permanent -> VaultAuthState.PERMANENTLY_LOCKED
            now < lockedUntil -> VaultAuthState.LOCKED_OUT
            else -> VaultAuthState.ALLOWED
        }

    fun remainingLockMillis(now: Long): Long = (lockedUntil - now).coerceAtLeast(0L)

    fun recordFailure(
        now: Long,
        permanentLockout: Boolean = false,
    ) {
        if (permanentLockout) {
            permanent = true
            return
        }
        failures += 1
        if (failures >= maxFailures) {
            lockedUntil = now + lockoutMillis
            failures = 0
        }
    }

    fun recordSuccess() {
        failures = 0
        lockedUntil = 0L
    }

    /** Mirrors a system biometric lockout so the app waits at least as long before retrying. */
    fun recordSystemLockout(
        now: Long,
        permanent: Boolean,
    ) {
        failures = 0
        if (permanent) {
            this.permanent = true
        } else {
            lockedUntil = now + lockoutMillis
        }
    }

    companion object {
        const val DEFAULT_MAX_FAILURES = 5
        const val DEFAULT_LOCKOUT_MILLIS = 30_000L
    }
}
