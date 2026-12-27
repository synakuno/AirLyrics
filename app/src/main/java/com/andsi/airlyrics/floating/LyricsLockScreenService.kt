package com.andsi.airlyrics.floating

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Lets the lyrics card be drawn over the lock screen, which Android allows only to accessibility services.
 * The only thing it hears is the system interface naming its open panel, to step aside for the notifications.
 * The screen content is off limits in its configuration.
 */
class LyricsLockScreenService : AccessibilityService() {
    override fun onServiceConnected() {
        paneNames = SystemPaneNames.read(this)
        connected = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Pop-ups and notices also change windows, but only panels carry a title of this kind.
        if (event == null || event.contentChangeTypes and PANE_CHANGES == 0) return
        val open = event.text.firstNotNullOfOrNull { paneNames.isShade(it?.toString().orEmpty()) } ?: return
        if (open == isShadeOpen) return
        isShadeOpen = open
        onShadeChanged?.invoke()
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        connected = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connected = null
        super.onDestroy()
    }

    private var paneNames = SystemPaneNames(emptySet(), emptySet())

    companion object {
        private const val PANE_CHANGES = AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_TITLE or
            AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_APPEARED

        /** The notifications or the quick settings cover the lock screen. */
        internal var isShadeOpen = false
            private set
        internal var onShadeChanged: (() -> Unit)? = null

        /** The panels are closed whenever the screen goes off or on, even if nobody says so. */
        internal fun forgetShade() {
            isShadeOpen = false
        }

        /** The running service, or null while the user has not turned it on. */
        internal var connected: LyricsLockScreenService? = null
            private set
        val isOn: Boolean get() = connected != null
    }
}
