package com.quraeshi.sarathi.core.network

/**
 * Minimal provider contract. Concrete adapters for conversation, action, and speech providers
 * implement this and richer interfaces from Phase 9.
 */
interface ProviderClient {
    suspend fun healthCheck(): Boolean
}
