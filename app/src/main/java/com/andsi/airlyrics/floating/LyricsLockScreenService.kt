package com.andsi.airlyrics.floating

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Lets the lyrics card be drawn over the lock screen, which Android allows only to accessibility services.
 * It steps aside while the notifications are open. To know when they close, it looks at which parts of the system
 * interface are on show, only on the lock screen and only by their internal names: never at texts or other apps.
 */
class LyricsLockScreenService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private var paneNames = SystemPaneNames(emptySet(), emptySet())
    private val thread = HandlerThread("AirLyrics-LockScreen").apply { start() }
    private val watcher = Handler(thread.looper)

    /** Only used on [watcher]. */
    private val memory = PanelMemory()
    private var isWatching = false
    private val look = object : Runnable {
        override fun run() {
            val parts = visibleParts()
            val now = SystemClock.uptimeMillis()
            if (!isShadeOpen) {
                memory.onLockScreen(parts, now)
            } else if (memory.isClosed(parts, now)) {
                main.post { setShadeOpen(false) }
            }
            watcher.postDelayed(this, if (isShadeOpen) OPEN_LOOK_MS else CLOSED_LOOK_MS)
        }
    }

    override fun onServiceConnected() {
        paneNames = SystemPaneNames.read(this)
        connected = this
    }

    /** Called on the main thread while the card is on the lock screen, and once it leaves. */
    internal fun watch(active: Boolean) {
        if (active == isWatching) return
        isWatching = active
        watcher.removeCallbacks(look)
        if (active) watcher.post(look)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Pop-ups and notices also change windows, but only panels carry a title of this kind.
        if (event == null || event.contentChangeTypes and PANE_CHANGES == 0) return
        setShadeOpen(event.text.firstNotNullOfOrNull { paneNames.isShade(it?.toString().orEmpty()) } ?: return)
    }

    private fun setShadeOpen(open: Boolean) {
        if (open == isShadeOpen) return
        isShadeOpen = open
        if (open && isWatching) {
            val now = SystemClock.uptimeMillis()
            watcher.removeCallbacks(look)
            watcher.post { memory.onOpened(now) }
            watcher.postDelayed(look, OPEN_LOOK_MS)
        }
        onShadeChanged?.invoke()
    }

    /** The internal names of what the system interface shows, without any of its texts. */
    private fun visibleParts(): Set<String> {
        val parts = mutableSetOf<String>()
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        runCatching {
            windows.mapNotNullTo(pending) { window -> window.root?.takeIf { it.packageName == SystemPaneNames.SYSTEM_UI } }
            var visited = 0
            while (pending.isNotEmpty() && visited++ < MAX_PARTS) {
                val node = pending.removeFirst()
                if (!node.isVisibleToUser) continue
                node.viewIdResourceName?.let(parts::add)
                for (index in 0 until node.childCount) node.getChild(index)?.let(pending::add)
            }
        }
        return parts
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        leave()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        leave()
        thread.quitSafely()
        super.onDestroy()
    }

    private fun leave() {
        watch(false)
        if (connected === this) connected = null
    }

    companion object {
        private const val PANE_CHANGES = AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_TITLE or
            AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_APPEARED
        private const val OPEN_LOOK_MS = 300L
        private const val CLOSED_LOOK_MS = 1_200L
        private const val MAX_PARTS = 500

        /** The notifications or the quick settings cover the lock screen. */
        @Volatile internal var isShadeOpen = false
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
