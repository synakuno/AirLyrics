package com.andsi.airlyrics.floating

/**
 * Tells the lock screen from the panel that covers it by the names of the parts on show. The system announces that
 * a panel opens, but not always that it closes, and every maker names its parts differently, so nothing is taken for
 * granted: the lock screen is remembered while it is in sight and recognized when it comes back.
 */
internal class PanelMemory {
    private val seen = ArrayDeque<Pair<Long, Set<String>>>()
    private var lockScreen: Set<String> = emptySet()
    private var panel: Set<String> = emptySet()
    private var openedAtMs = 0L

    /** The lock screen, with no panel over it, shows [parts]. */
    fun onLockScreen(parts: Set<String>, nowMs: Long) {
        if (parts.isEmpty()) return
        seen.addLast(nowMs to parts)
        while (seen.size > KEPT) seen.removeFirst()
    }

    fun onOpened(nowMs: Long) {
        // The latest pictures may already show the panel on its way down.
        lockScreen = (seen.lastOrNull { nowMs - it.first >= DRAG_MS } ?: seen.firstOrNull())?.second.orEmpty()
        seen.clear()
        panel = emptySet()
        openedAtMs = nowMs
    }

    /** Whether the panel that opened is gone, now that [parts] are on show. */
    fun isClosed(parts: Set<String>, nowMs: Long): Boolean {
        val elapsed = nowMs - openedAtMs
        if (elapsed < SETTLE_MS) return false
        if (parts.isEmpty()) return elapsed >= BLIND_MS
        if (lockScreen.isNotEmpty() && parts.likeness(lockScreen) >= SAME) return true
        if (panel.isEmpty()) {
            panel = parts
            return false
        }
        val onlyPanel = panel - lockScreen
        val onlyLockScreen = lockScreen - panel
        if (onlyPanel.isEmpty() && onlyLockScreen.isEmpty()) return elapsed >= BLIND_MS
        val panelLeft = onlyPanel.isEmpty() || onlyPanel.count { it in parts } < onlyPanel.size * FEW
        val lockScreenBack = onlyLockScreen.isEmpty() || onlyLockScreen.count { it in parts } > onlyLockScreen.size * MOST
        return panelLeft && lockScreenBack
    }

    private fun Set<String>.likeness(other: Set<String>): Double {
        val shared = count { it in other }
        return shared.toDouble() / (size + other.size - shared)
    }

    private companion object {
        const val KEPT = 4
        const val DRAG_MS = 900L
        const val SETTLE_MS = 700L

        /** Without anything to compare, better back too soon than never. */
        const val BLIND_MS = 6_000L
        const val SAME = .85
        const val FEW = .35
        const val MOST = .5
    }
}
