package com.quraeshi.sarathi.feature.chat

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Localized text the chat screen shows for runtime events that carry no message of their own.
 * Keeping it behind an interface lets the view model stay free of Android resources.
 */
interface ChatStrings {
    fun accessibilityOff(): String

    fun stopped(): String

    fun declined(): String

    fun memorySaved(redacted: Boolean): String

    fun memoryRejected(): String

    fun memoryFailed(): String

    fun memoryConflict(kept: String): String

    fun soulSaved(redacted: Boolean): String

    fun soulFailed(): String

    fun mainChatTitle(): String

    fun sideChatTitle(): String

    fun reminderSaved(): String

    fun reminderCancelled(): String

    fun reminderInvalid(): String

    fun reminderFailed(): String
}

/** Resource-backed implementation used in the app. */
@Singleton
class AndroidChatStrings
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ChatStrings {
        override fun accessibilityOff(): String = context.getString(R.string.chat_accessibility_off)

        override fun stopped(): String = context.getString(R.string.chat_stopped)

        override fun declined(): String = context.getString(R.string.chat_declined)

        override fun memorySaved(redacted: Boolean): String =
            context.getString(
                if (redacted) R.string.chat_memory_saved_redacted else R.string.chat_memory_saved,
            )

        override fun memoryRejected(): String = context.getString(R.string.chat_memory_rejected)

        override fun memoryFailed(): String = context.getString(R.string.chat_memory_failed)

        override fun memoryConflict(kept: String): String = context.getString(R.string.chat_memory_conflict, kept)

        override fun soulSaved(redacted: Boolean): String =
            context.getString(
                if (redacted) R.string.chat_soul_saved_redacted else R.string.chat_soul_saved,
            )

        override fun soulFailed(): String = context.getString(R.string.chat_soul_failed)

        override fun mainChatTitle(): String = context.getString(R.string.chat_main_title)

        override fun sideChatTitle(): String = context.getString(R.string.chat_side_title)

        override fun reminderSaved(): String = context.getString(R.string.chat_reminder_saved)

        override fun reminderCancelled(): String = context.getString(R.string.chat_reminder_cancelled)

        override fun reminderInvalid(): String = context.getString(R.string.chat_reminder_invalid)

        override fun reminderFailed(): String = context.getString(R.string.chat_reminder_failed)
    }

/** Binds the chat strings to their Android implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ChatStringsModule {
    @Binds
    @Singleton
    abstract fun bindChatStrings(implementation: AndroidChatStrings): ChatStrings
}
