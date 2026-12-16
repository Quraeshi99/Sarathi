package com.quraeshi.sarathi.core.data.db

import androidx.room.TypeConverter

/** Stores the small enums as stable strings so the schema survives enum reordering. */
class ConversationConverters {
    @TypeConverter
    fun toOutcome(value: String?): SessionOutcome? = value?.let { SessionOutcome.valueOf(it) }

    @TypeConverter
    fun fromOutcome(value: SessionOutcome?): String? = value?.name

    @TypeConverter
    fun toThreadType(value: String?): ThreadType? = value?.let { ThreadType.valueOf(it) }

    @TypeConverter
    fun fromThreadType(value: ThreadType?): String? = value?.name

    @TypeConverter
    fun toAuthor(value: String?): MessageAuthor? = value?.let { MessageAuthor.valueOf(it) }

    @TypeConverter
    fun fromAuthor(value: MessageAuthor?): String? = value?.name

    @TypeConverter
    fun toStepOutcome(value: String?): StepOutcome? = value?.let { StepOutcome.valueOf(it) }

    @TypeConverter
    fun fromStepOutcome(value: StepOutcome?): String? = value?.name

    @TypeConverter
    fun toMemoryCategory(value: String?): MemoryCategory? = value?.let { MemoryCategory.valueOf(it) }

    @TypeConverter
    fun fromMemoryCategory(value: MemoryCategory?): String? = value?.name
}
