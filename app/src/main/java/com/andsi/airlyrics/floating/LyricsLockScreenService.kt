package com.andsi.airlyrics.floating

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Lets the lyrics card be drawn over the lock screen, which Android allows only to accessibility services.
 * It listens to nothing: no events are requested and the screen content is off limits in its configuration.
 */
class LyricsLockScreenService : AccessibilityService() {
    override fun onServiceConnected() {
        connected = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        connected = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connected = null
        super.onDestroy()
    }

    companion object {
        /** The running service, or null while the user has not turned it on. */
        internal var connected: LyricsLockScreenService? = null
            private set
        val isOn: Boolean get() = connected != null
    }
}
