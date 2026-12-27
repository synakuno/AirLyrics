package com.andsi.airlyrics.floating

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelMemoryTest {
    private val lockScreen = setOf("clock", "date", "phone", "camera", "now_bar", "battery")
    private val panel = setOf("battery", "tiles", "brightness", "clear_all", "notification", "media")

    @Test
    fun theLockScreenIsRecognizedWhenItComesBack() {
        val memory = PanelMemory()
        memory.onLockScreen(lockScreen, 0)
        memory.onLockScreen(lockScreen, 1_500)
        memory.onLockScreen(lockScreen + panel, 2_900)
        memory.onOpened(3_000)
        assertFalse(memory.isClosed(panel, 3_800))
        assertFalse("Scrolling the notifications", memory.isClosed(panel - "media", 9_800))
        assertFalse("Half way", memory.isClosed(panel + lockScreen, 12_000))
        assertTrue(memory.isClosed(lockScreen - "date" + "charging", 12_400))
    }

    @Test
    fun aPanelClosedAtOnceIsNoticed() {
        val memory = PanelMemory()
        memory.onLockScreen(lockScreen, 0)
        memory.onOpened(1_500)
        assertFalse(memory.isClosed(lockScreen, 1_600))
        assertTrue(memory.isClosed(lockScreen, 2_300))
    }

    @Test
    fun withoutALockScreenToCompareThePanelLeavingIsEnough() {
        val memory = PanelMemory()
        memory.onOpened(0)
        assertFalse(memory.isClosed(panel, 800))
        assertFalse(memory.isClosed(panel, 20_000))
        assertTrue(memory.isClosed(lockScreen, 20_400))
    }

    @Test
    fun theLyricsNeverStayHiddenForGoodWhenNothingCanBeSeen() {
        val memory = PanelMemory()
        memory.onOpened(0)
        assertFalse(memory.isClosed(emptySet(), 3_000))
        assertTrue(memory.isClosed(emptySet(), 6_000))
    }
}
