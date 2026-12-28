package com.andsi.airlyrics.apple

import java.util.Locale

/** Which of Apple's shops and languages suit somebody who uses the app in a given language. */
object AppleMusicLocale {
    private val shops = mapOf(
        "es" to listOf("es", "mx", "ar", "cl", "co", "pe", "uy", "ec", "cr", "gt", "pa", "do", "ve", "bo", "py", "sv", "hn", "ni"),
        "en" to listOf("us", "gb", "ie", "au", "nz", "ca", "za", "in", "sg"),
        "fr" to listOf("fr"),
        "de" to listOf("de", "at", "ch"),
        "it" to listOf("it"),
        "pt" to listOf("br", "pt"),
        "ja" to listOf("jp"),
        "ko" to listOf("kr"),
        "ru" to listOf("ru", "kz", "by"),
        "zh" to listOf("cn", "tw", "hk", "mo"),
    )

    /** Each shop has its own names for the languages, so all of them are tried. */
    private val lyricsTags = mapOf(
        "es" to "es-ES,es-MX", "en" to ENGLISH, "fr" to "fr-FR,fr-CA", "de" to "de-DE", "it" to "it-IT",
        "pt" to "pt-BR,pt-PT", "ja" to "ja", "ko" to "ko", "ru" to "ru",
    )

    /** The page takes its language from the shop, and once signed in Apple moves on to the one of the account. */
    fun loginUrl(app: Locale, phone: Locale): String {
        val sameLanguage = shops[app.language] ?: shops.getValue("en")
        val shop = when {
            app.language == "zh" && app.script == "Hant" && app.country.isEmpty() -> "tw"
            else -> listOf(app.country, phone.country).map { it.lowercase(Locale.ROOT) }.firstOrNull { it in sameLanguage }
                ?: sameLanguage.first()
        }
        return "https://music.apple.com/$shop/login"
    }

    private const val ENGLISH = "en-GB,en-US"

    /** Languages of the translations to ask for, best first. Empty for Chinese, which has a request of its own. */
    fun lyricsLanguage(appLanguage: String): String = if (appLanguage == "zh") "" else lyricsTags[appLanguage] ?: ENGLISH
}
