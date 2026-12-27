package com.andsi.airlyrics.core.prefs

import android.content.Context
import android.content.res.Resources
import java.util.Locale

/** Where the language chosen for the app is kept, for whoever needs it without depending on the texts. */
object AppLanguage {
    const val PREFS = "airlyrics_language_settings"
    const val KEY_MODE = "language_mode"
    const val MODE_SYSTEM = "system"

    /** The language of the app as a two-letter code, following the phone unless another one was chosen. */
    fun code(context: Context): String {
        val mode = prefs(context, PREFS).getString(KEY_MODE, MODE_SYSTEM)
        val locale = if (mode.isNullOrEmpty() || mode == MODE_SYSTEM) {
            Resources.getSystem().configuration.locales[0]
        } else {
            Locale.forLanguageTag(mode)
        }
        return locale.language
    }
}
