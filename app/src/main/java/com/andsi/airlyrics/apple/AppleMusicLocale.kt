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

    private val lyricsTags = mapOf(
        "es" to "es-ES", "en" to "en-US", "fr" to "fr-FR", "de" to "de-DE", "it" to "it-IT",
        "pt" to "pt-BR", "ja" to "ja-JP", "ko" to "ko-KR", "ru" to "ru-RU",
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

    /** Language of the translations to ask for. Empty for Chinese, which has a request of its own. */
    fun lyricsLanguage(appLanguage: String): String = if (appLanguage == "zh") "" else lyricsTags[appLanguage] ?: "en-US"
}
