package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.SoulDao
import com.quraeshi.sarathi.core.data.db.SoulNoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory stand-in for the Room soul table, with the same newest-first ordering. */
internal class FakeSoulDao : SoulDao {
    private val rows = MutableStateFlow<List<SoulNoteEntity>>(emptyList())
    private var nextId = 1L

    val stored: List<SoulNoteEntity>
        get() = rows.value

    override suspend fun insert(note: SoulNoteEntity): Long {
        val id = nextId++
        rows.update { current -> current + note.copy(id = id) }
        return id
    }

    override fun observeAll(): Flow<List<SoulNoteEntity>> =
        rows.map { notes ->
            notes.sortedWith(
                compareByDescending<SoulNoteEntity> { note -> note.createdAt }
                    .thenByDescending { note -> note.id },
            )
        }

    override suspend fun count(): Int = rows.value.size

    override suspend fun delete(id: Long) {
        rows.update { notes -> notes.filterNot { note -> note.id == id } }
    }

    override suspend fun deleteAll() {
        rows.update { emptyList() }
    }
}
