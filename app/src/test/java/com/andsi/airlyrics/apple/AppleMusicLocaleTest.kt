package com.andsi.airlyrics.apple

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppleMusicLocaleTest {
    private fun shop(app: String, phone: String) =
        AppleMusicLocale.loginUrl(Locale.forLanguageTag(app), Locale.forLanguageTag(phone))
            .removePrefix("https://music.apple.com/").removeSuffix("/login")

    @Test
    fun signInUsesTheLanguageOfTheApp() {
        assertEquals("es", shop("es", "es-ES"))
        assertEquals("mx", shop("es", "es-MX"))
        assertEquals("The language of the app goes before the one of the phone", "es", shop("es", "en-GB"))
        assertEquals("gb", shop("en", "en-GB"))
        assertEquals("us", shop("en", "es-ES"))
        assertEquals("jp", shop("ja", "es-ES"))
        assertEquals("cn", shop("zh-CN", "es-ES"))
        assertEquals("tw", shop("zh-TW", "es-ES"))
        assertEquals("us", shop("pl", "pl-PL"))
    }

    @Test
    fun translationsAreAskedForInTheLanguageOfTheApp() {
        assertEquals("es-ES,es-MX", AppleMusicLocale.lyricsLanguage("es"))
        assertEquals("", AppleMusicLocale.lyricsLanguage("zh"))
        assertEquals("en-GB,en-US", AppleMusicLocale.lyricsLanguage("en"))
        assertEquals("en-GB,en-US", AppleMusicLocale.lyricsLanguage("pl"))
    }
}
