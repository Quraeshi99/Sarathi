package com.quraeshi.sarathi.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Exposes the window hierarchy and gesture dispatch to the agent runtime.
 *
 * The service is intentionally passive: it never reads events on its own and only acts when the
 * runtime asks for a snapshot or an action. Android owns its lifecycle, so [AccessibilityBridge]
 * is the single source of truth for whether it is available.
 */
class SarathiAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        AccessibilityBridge.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Snapshots are pulled on demand by the agent loop, never pushed from events.
    }

    override fun onInterrupt() {
        AccessibilityBridge.detach()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        AccessibilityBridge.detach()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        AccessibilityBridge.detach()
        super.onDestroy()
    }
}
