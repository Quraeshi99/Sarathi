package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone

/** Callbacks raised by the identity editor. */
interface AssistantIdentityCallbacks {
    fun onAssistantNameChange(value: String)

    fun onRoleSelected(role: AssistantRole)

    fun onToneSelected(tone: AssistantTone)

    fun onUserPreferredNameChange(value: String)

    fun onCustomInstructionsChange(value: String)

    fun onSoulNoteDelete(note: SoulNote)

    fun onSave()
}
