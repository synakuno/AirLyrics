package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.display.isChinese

/** Recognizes the languages of the app in whole songs, since most files do not say which one they are in. */
internal object LanguageGuess {
    private const val MIN_WORDS = 3
    private const val MIN_SHARE = .08

    private val commonWords = mapOf(
        "es" to "que el la los las un una y en es por con para mi tu se lo me te no de del al yo si como más pero cuando está soy eres a ti tú su le nos ya qué sin",
        "en" to "the and you i to of in is it my that me for on your with be we are was this not have but what when i'm don't it's",
        "fr" to "le la les un une et est je tu que qui dans pour pas ne des du de mon ton ma ce il elle nous vous sur avec mais c'est j'ai",
        "de" to "der die das und ich du ist nicht ein eine zu in den mit mir dir es wir sie auf so wie wenn mein dein für von dem bin",
        "it" to "il lo la gli le un una e che di non per con mi ti è sono io tu nel del della come ma se si più questo quando mia mio a su ma",
        "pt" to "que o a os as um uma e em é por com para meu minha você não de do da eu se como mais mas quando está sou no na",
    ).mapValues { (_, words) -> words.split(' ').toSet() }

    private val separators = Regex("""[^\p{L}'’]+""")

    /** True if at least half of the lines seem to be in the [language], given as a two-letter code. */
    fun isIn(lines: List<String>, language: String): Boolean {
        val texts = lines.filter { line -> line.any(Char::isLetter) }
        if (texts.isEmpty()) return false
        val matching = when (language) {
            "ja" -> texts.count { it.hasKana() }
            "ko" -> texts.count { text -> text.any { it.script() == Character.UnicodeScript.HANGUL } }
            "ru" -> texts.count { text -> text.any { it.script() == Character.UnicodeScript.CYRILLIC } }
            "zh" -> texts.count { it.isChinese() }
            else -> texts.filter { it.isLatin() }.takeIf { it.latinLanguage() == language }?.size ?: 0
        }
        return matching * 2 >= texts.size
    }

    /** Written in characters that are usually read with the help of a romanization. */
    fun needsRomanization(text: String): Boolean = text.any {
        when (it.script()) {
            Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA,
            Character.UnicodeScript.HAN, Character.UnicodeScript.HANGUL,
            -> true
            else -> false
        }
    }

    private fun List<String>.latinLanguage(): String? {
        val words = flatMap { it.lowercase().replace('’', '\'').split(separators) }.filter { it.isNotEmpty() }
        val hits = commonWords.mapValues { (_, common) -> words.count { it in common } }
        val best = hits.maxByOrNull { it.value } ?: return null
        val isClear = best.value >= MIN_WORDS && best.value >= words.size * MIN_SHARE && hits.count { it.value == best.value } == 1
        return best.key.takeIf { isClear }
    }

    private fun String.isLatin(): Boolean {
        val letters = filter(Char::isLetter)
        return letters.count { it.script() == Character.UnicodeScript.LATIN } * 2 > letters.length
    }

    private fun String.hasKana(): Boolean =
        any { it.script() == Character.UnicodeScript.HIRAGANA || it.script() == Character.UnicodeScript.KATAKANA }

    private fun Char.script(): Character.UnicodeScript = Character.UnicodeScript.of(code)
}
