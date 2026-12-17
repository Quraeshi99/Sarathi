package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.agent.context.AssembledContext
import com.quraeshi.sarathi.core.agent.context.ContextAssembler
import com.quraeshi.sarathi.core.agent.context.ContextAuthor
import com.quraeshi.sarathi.core.agent.context.ContextMemory
import com.quraeshi.sarathi.core.agent.context.ContextRequest
import com.quraeshi.sarathi.core.agent.context.ContextRule
import com.quraeshi.sarathi.core.agent.context.ContextTurn
import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.PersonaRepository
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import com.quraeshi.sarathi.core.data.repository.StoredMessage
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the assistant identity editor. */
data class AssistantIdentityUiState(
    val loading: Boolean = true,
    val profile: AssistantProfile = AssistantProfile.Default,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val soulNotes: List<SoulNote> = emptyList(),
    val contextPreview: String = "",
    val contextTokens: Int = 0,
    val contextBudget: Int = ContextAssembler.DEFAULT_BUDGET_TOKENS,
    val contextTrimmed: Int = 0,
)

/** Loads and saves the assistant identity and previews the prompt it produces. */
@HiltViewModel
class AssistantIdentityViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val personaRepository: PersonaRepository,
        private val soulRepository: SoulRepository,
        private val memoryRepository: MemoryRepository,
        private val conversationRepository: ConversationRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AssistantIdentityUiState())
        val uiState: StateFlow<AssistantIdentityUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val persona = personaRepository.persona()
                _uiState.update { state -> state.copy(loading = false, profile = persona) }
            }
            viewModelScope.launch {
                soulRepository.observeNotes().collect { notes ->
                    _uiState.update { state -> state.copy(soulNotes = notes) }
                }
            }
            viewModelScope.launch {
                observePreview().collect { preview ->
                    _uiState.update { state ->
                        state.copy(
                            contextPreview = preview.text,
                            contextTokens = preview.tokens,
                            contextTrimmed = preview.trimmed,
                        )
                    }
                }
            }
        }

        /** Removes one rule the chat added to the assistant's soul. */
        fun onSoulNoteDelete(note: SoulNote) {
            viewModelScope.launch { soulRepository.forget(note.id) }
        }

        fun onAssistantNameChange(value: String) {
            updateProfile { it.copy(assistantName = value) }
        }

        fun onRoleSelected(role: AssistantRole) {
            updateProfile { it.copy(role = role) }
        }

        fun onToneSelected(tone: AssistantTone) {
            updateProfile { it.copy(tone = tone) }
        }

        fun onUserPreferredNameChange(value: String) {
            updateProfile { it.copy(userPreferredName = value) }
        }

        fun onCustomInstructionsChange(value: String) {
            updateProfile { it.copy(customInstructions = value) }
        }

        fun onSave() {
            if (_uiState.value.saving) {
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(saving = true) }
                settingsRepository.updateAssistantProfile(_uiState.value.profile)
                _uiState.update { it.copy(saving = false, saved = true) }
            }
        }

        fun consumeSaved() {
            _uiState.update { it.copy(saved = false) }
        }

        private fun updateProfile(transform: (AssistantProfile) -> AssistantProfile) {
            _uiState.update { it.copy(profile = transform(it.profile)) }
        }

        /**
         * Rebuilds the preview whenever the draft persona, the soul, memory or the latest thread
         * changes. The draft is used so an unsaved edit is visible before it is stored.
         */
        private fun observePreview(): Flow<Preview> {
            val draft = _uiState.map { state -> state.profile }.distinctUntilChanged()
            return combine(
                draft,
                soulRepository.observeNotes(),
                memoryRepository.observeMemories(),
                recentTurns(),
            ) { profile, notes, memories, messages ->
                previewOf(profile, notes, memories, messages)
            }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun recentTurns(): Flow<List<StoredMessage>> =
            flow { emit(conversationRepository.latestSessionId()) }
                .flatMapLatest { sessionId ->
                    if (sessionId == null) {
                        flowOf(emptyList())
                    } else {
                        conversationRepository.observeMessages(sessionId)
                    }
                }.map { messages -> messages.takeLast(PREVIEW_TURN_LIMIT) }

        private fun previewOf(
            profile: AssistantProfile,
            notes: List<SoulNote>,
            memories: List<MemoryItem>,
            messages: List<StoredMessage>,
        ): Preview {
            val assembled =
                ContextAssembler.assemble(
                    ContextRequest(
                        persona = profile,
                        rules = notes.map { note -> ContextRule(text = note.text, createdAt = note.createdAt) },
                        memories =
                            memories.map { memory ->
                                ContextMemory(
                                    text = memory.text,
                                    category = memory.category.name,
                                    pinned = memory.pinned,
                                    createdAt = memory.createdAt,
                                )
                            },
                        turns =
                            messages.map { message ->
                                ContextTurn(
                                    author =
                                        if (message.author == MessageAuthor.USER) {
                                            ContextAuthor.USER
                                        } else {
                                            ContextAuthor.ASSISTANT
                                        },
                                    text = message.text,
                                    createdAt = message.createdAt,
                                )
                            },
                    ),
                )
            return Preview(
                text = render(assembled, profile),
                tokens = assembled.usedTokens,
                trimmed = assembled.omittedRules + assembled.omittedMemories + assembled.omittedTurns,
            )
        }

        private fun render(
            assembled: AssembledContext,
            profile: AssistantProfile,
        ): String {
            val transcript =
                assembled.turns.joinToString(separator = "\n") { turn ->
                    val speaker =
                        if (turn.author == ContextAuthor.USER) {
                            "You"
                        } else {
                            profile.resolvedAssistantName
                        }
                    "$speaker: ${turn.text}"
                }
            return listOf(assembled.systemPrompt.trimEnd(), transcript)
                .filter { part -> part.isNotBlank() }
                .joinToString(separator = "\n\n")
        }

        private data class Preview(
            val text: String,
            val tokens: Int,
            val trimmed: Int,
        )

        companion object {
            /** The preview is a window into the prompt, not a transcript viewer. */
            private const val PREVIEW_TURN_LIMIT = 50
        }
    }
