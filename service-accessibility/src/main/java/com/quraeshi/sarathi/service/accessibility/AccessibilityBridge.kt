package com.quraeshi.sarathi.service.accessibility

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide handle to the running accessibility service.
 *
 * Android owns the service lifecycle, so the rest of the app reaches it through this bridge
 * instead of a Hilt binding that could outlive the real service instance.
 */
object AccessibilityBridge {
    private val _connected = MutableStateFlow(false)

    /** True while the user has enabled the Sarathi accessibility service. */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    @Volatile
    private var service: SarathiAccessibilityService? = null

    fun attach(service: SarathiAccessibilityService) {
        this.service = service
        _connected.value = true
    }

    fun detach() {
        service = null
        _connected.value = false
    }

    fun current(): SarathiAccessibilityService? = service

    val isConnected: Boolean
        get() = service != null
}
