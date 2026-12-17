package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.MemoryDao
import com.quraeshi.sarathi.core.data.db.MemoryItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory stand-in for the Room memory table, with the same ordering and expiry rules. */
internal class FakeMemoryDao : MemoryDao {
    private val rows = MutableStateFlow<List<MemoryItemEntity>>(emptyList())
    private var nextId = 1L

    val stored: List<MemoryItemEntity>
        get() = rows.value

    override suspend fun insert(item: MemoryItemEntity): Long {
        val id = nextId++
        rows.update { current -> current + item.copy(id = id) }
        return id
    }

    override fun observeActive(now: Long): Flow<List<MemoryItemEntity>> =
        rows.map { items ->
            items
                .filter { item -> item.expiresAt == null || item.expiresAt > now }
                .sortedWith(compareByDescending<MemoryItemEntity> { it.pinned }.thenByDescending { it.createdAt })
        }

    override fun search(
        query: String,
        now: Long,
    ): Flow<List<MemoryItemEntity>> =
        rows.map { items ->
            items.filter { item ->
                (item.expiresAt == null || item.expiresAt > now) &&
                    item.content.contains(query, ignoreCase = true)
            }
        }

    override suspend fun active(now: Long): List<MemoryItemEntity> =
        rows.value.filter { item -> item.expiresAt == null || item.expiresAt > now }

    override suspend fun deleteByIds(ids: List<Long>) {
        rows.update { items -> items.filterNot { item -> item.id in ids } }
    }

    override suspend fun count(): Int = rows.value.size

    override suspend fun all(): List<MemoryItemEntity> = rows.value.sortedWith(compareBy({ it.createdAt }, { it.id }))

    override suspend fun oldestUnpinned(limit: Int): List<MemoryItemEntity> =
        all().filterNot { item -> item.pinned }.take(limit)

    override suspend fun deleteOlderThan(cutoff: Long): Int {
        val victims = rows.value.filter { item -> !item.pinned && item.createdAt < cutoff }
        rows.update { items -> items.filterNot { item -> item.id in victims.map { it.id } } }
        return victims.size
    }

    override suspend fun updateContent(
        id: Long,
        content: String,
    ): Int {
        val exists = rows.value.any { item -> item.id == id }
        if (exists) {
            rows.update { items -> items.map { item -> if (item.id == id) item.copy(content = content) else item } }
        }
        return if (exists) 1 else 0
    }

    override suspend fun setPinned(
        id: Long,
        pinned: Boolean,
    ) {
        rows.update { items ->
            items.map { item -> if (item.id == id) item.copy(pinned = pinned) else item }
        }
    }

    override suspend fun delete(id: Long) {
        rows.update { items -> items.filterNot { item -> item.id == id } }
    }

    override suspend fun deleteAll() {
        rows.update { emptyList() }
    }
}

/** Returns one fixed timestamp so stored values stay predictable in tests. */
internal val TestClock = ConversationClock { 1_000L }

/** Convenience for tests that only need one memory row. */
internal fun memoryOf(
    id: Long = 1,
    category: MemoryCategory = MemoryCategory.FACT,
    text: String = "Lives in Pune",
    pinned: Boolean = false,
    expiresAt: Long? = null,
) = MemoryItemEntity(
    id = id,
    category = category,
    content = text,
    pinned = pinned,
    createdAt = 1_000L,
    expiresAt = expiresAt,
)
