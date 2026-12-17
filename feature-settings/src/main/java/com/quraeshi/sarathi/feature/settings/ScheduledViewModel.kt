package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskResult
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRun
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Which tab of the Scheduled screen is open. */
enum class ScheduledTab {
    UPCOMING,
    HISTORY,
}

/** Short feedback shown once after an edit or delete. */
enum class ScheduledNotice {
    SAVED,
    EDIT_FAILED,
    DELETED,
}

/** Everything the Scheduled screen renders. */
data class ScheduledUiState(
    val loading: Boolean = true,
    val tab: ScheduledTab = ScheduledTab.UPCOMING,
    val sections: ScheduledSections = ScheduledSections(),
    val runs: List<ScheduledTaskRun> = emptyList(),
    val pendingDelete: ScheduledTask? = null,
    val pendingEdit: ScheduledTask? = null,
    val editTitle: String = "",
    val editRecurrence: TaskRecurrence = TaskRecurrence.ONCE,
    val notice: ScheduledNotice? = null,
)

/** Drives the Scheduled screen: grouping, edit, pause/resume, delete, and run history. */
@HiltViewModel
class ScheduledViewModel
    @Inject
    constructor(
        private val repository: ScheduledTaskRepository,
        private val clock: ConversationClock,
    ) : ViewModel() {
        private val tab = MutableStateFlow(ScheduledTab.UPCOMING)
        private val pendingDelete = MutableStateFlow<ScheduledTask?>(null)
        private val pendingEdit = MutableStateFlow<ScheduledTask?>(null)
        private val editTitle = MutableStateFlow("")
        private val editRecurrence = MutableStateFlow(TaskRecurrence.ONCE)
        private val notice = MutableStateFlow<ScheduledNotice?>(null)
        private val _state = MutableStateFlow(ScheduledUiState())
        val state: StateFlow<ScheduledUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                repository.observeTasks().collect(::renderTasks)
            }
            viewModelScope.launch {
                repository.observeRuns().collect { runs ->
                    _state.update { current -> current.copy(runs = runs) }
                }
            }
            viewModelScope.launch {
                combine(tab, pendingDelete, pendingEdit, editTitle, editRecurrence) { values ->
                    EditSnapshot(
                        tab = values[0] as ScheduledTab,
                        pendingDelete = values[1] as ScheduledTask?,
                        pendingEdit = values[2] as ScheduledTask?,
                        editTitle = values[3] as String,
                        editRecurrence = values[4] as TaskRecurrence,
                    )
                }.collect { snapshot ->
                    _state.update { current ->
                        current.copy(
                            tab = snapshot.tab,
                            pendingDelete = snapshot.pendingDelete,
                            pendingEdit = snapshot.pendingEdit,
                            editTitle = snapshot.editTitle,
                            editRecurrence = snapshot.editRecurrence,
                        )
                    }
                }
            }
            viewModelScope.launch {
                notice.collect { value ->
                    _state.update { current -> current.copy(notice = value) }
                }
            }
        }

        fun onTabChange(value: ScheduledTab) {
            tab.value = value
        }

        fun requestDelete(task: ScheduledTask) {
            pendingDelete.value = task
        }

        fun cancelDelete() {
            pendingDelete.value = null
        }

        fun confirmDelete() {
            val target = pendingDelete.value ?: return
            pendingDelete.value = null
            viewModelScope.launch {
                runCatching { repository.delete(target.id) }
                notice.value = ScheduledNotice.DELETED
            }
        }

        fun requestEdit(task: ScheduledTask) {
            editTitle.value = task.title
            editRecurrence.value = task.recurrence
            pendingEdit.value = task
        }

        fun onEditTitleChange(value: String) {
            editTitle.value = value
        }

        fun onEditRecurrenceChange(value: TaskRecurrence) {
            editRecurrence.value = value
        }

        fun cancelEdit() {
            pendingEdit.value = null
        }

        fun confirmEdit() {
            val target = pendingEdit.value ?: return
            val title = editTitle.value
            val recurrence = editRecurrence.value
            pendingEdit.value = null
            viewModelScope.launch {
                val result =
                    runCatching {
                        repository.update(target.id, title, target.triggerAt, recurrence)
                    }.getOrNull()
                notice.value =
                    if (result is ScheduledTaskResult.Saved) {
                        ScheduledNotice.SAVED
                    } else {
                        ScheduledNotice.EDIT_FAILED
                    }
            }
        }

        fun pause(task: ScheduledTask) {
            viewModelScope.launch { runCatching { repository.pause(task.id) } }
        }

        fun resume(task: ScheduledTask) {
            viewModelScope.launch { runCatching { repository.resume(task.id) } }
        }

        /** Re-arms a missed or blocked one-time task for ten minutes from now. */
        fun retry(task: ScheduledTask) {
            viewModelScope.launch {
                runCatching { repository.snooze(task.id, clock.now() + RETRY_DELAY_MILLIS) }
            }
        }

        fun clearNotice() {
            notice.value = null
        }

        private fun renderTasks(tasks: List<ScheduledTask>) {
            val sections = groupUpcomingTasks(tasks, clock.now())
            _state.update { current ->
                current.copy(
                    loading = false,
                    sections = sections,
                )
            }
        }

        private data class EditSnapshot(
            val tab: ScheduledTab,
            val pendingDelete: ScheduledTask?,
            val pendingEdit: ScheduledTask?,
            val editTitle: String,
            val editRecurrence: TaskRecurrence,
        )

        private companion object {
            const val RETRY_DELAY_MILLIS = 10L * 60L * 1000L
        }
    }

/** True when a task is hidden from the upcoming sections but still worth resurfacing. */
fun ScheduledTask.needsRetry(): Boolean =
    status == TaskStatus.MISSED || status == TaskStatus.BLOCKED || status == TaskStatus.FAILED
