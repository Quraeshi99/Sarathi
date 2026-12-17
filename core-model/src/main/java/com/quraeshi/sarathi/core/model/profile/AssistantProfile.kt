package com.quraeshi.sarathi.core.model.profile

/** Role the user assigns to the assistant. */
enum class AssistantRole {
    PERSONAL_ASSISTANT,
    STUDY_PARTNER,
    COACH,
    COMPANION,
    CUSTOM,
}

/** Conversational tone selected by the user. */
enum class AssistantTone {
    FRIENDLY,
    PROFESSIONAL,
    CALM,
    PLAYFUL,
}

/**
 * Identity of the assistant and the user's preferred form of address.
 *
 * Every field is optional at the UI level. [assistantName] falls back to [DEFAULT_ASSISTANT_NAME]
 * when the user clears it.
 */
data class AssistantProfile(
    val assistantName: String = DEFAULT_ASSISTANT_NAME,
    val role: AssistantRole = AssistantRole.PERSONAL_ASSISTANT,
    val tone: AssistantTone = AssistantTone.FRIENDLY,
    val customInstructions: String = "",
    val userPreferredName: String = "",
    val userCity: String = "",
    val userLanguages: String = "",
    val userAbout: String = "",
) {
    /** Name used in prompts and UI after trimming and applying the fallback. */
    val resolvedAssistantName: String
        get() = assistantName.trim().ifBlank { DEFAULT_ASSISTANT_NAME }

    companion object {
        const val DEFAULT_ASSISTANT_NAME = "Sarathi"

        /** Profile fields are short context, not an essay; the editor and store share these limits. */
        const val MAX_USER_CITY_CHARS = 60
        const val MAX_USER_LANGUAGES_CHARS = 120
        const val MAX_USER_ABOUT_CHARS = 300

        val Default = AssistantProfile()
    }
}
