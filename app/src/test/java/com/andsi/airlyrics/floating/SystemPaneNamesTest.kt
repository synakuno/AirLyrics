package com.andsi.airlyrics.floating

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemPaneNamesTest {
    @Test
    fun theNamesOfThePhoneComeFirst() {
        val names = SystemPaneNames(lockScreen = setOf("ecran verrouill\u00E9"), shade = setOf("volet"))
        assertEquals(false, names.isShade("Ecran verrouill\u00E9 "))
        assertEquals(true, names.isShade("Volet"))
        assertNull(names.isShade("Volume"))
        assertNull(names.isShade(""))
    }

    @Test
    fun theUsualWordsAreKnownWithoutThem() {
        val names = SystemPaneNames(emptySet(), emptySet())
        assertEquals(false, names.isShade("Pantalla de bloqueo"))
        assertEquals(true, names.isShade("Panel de notificaciones."))
        assertEquals(true, names.isShade("Ajustes r\u00E1pidos"))
        assertEquals(false, names.isShade("Lock screen"))
        assertEquals(true, names.isShade("Quick settings"))
    }
}
