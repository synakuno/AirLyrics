package com.andsi.airlyrics.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.andsi.airlyrics.R
import com.andsi.airlyrics.core.prefs.AppLanguage
import com.andsi.airlyrics.core.prefs.prefs
import java.util.Locale

object LanguageSettingsStore {
    const val MODE_SYSTEM = AppLanguage.MODE_SYSTEM
    const val MODE_ZH_CN = "zh-CN"
    const val MODE_ZH_TW = "zh-TW"
    const val MODE_EN = "en"
    const val MODE_ES = "es"
    const val MODE_JA = "ja"
    const val MODE_KO = "ko"
    const val MODE_FR = "fr"
    const val MODE_DE = "de"
    const val MODE_IT = "it"
    const val MODE_RU = "ru"

    /** Every language of the app, with its name in that language. */
    private val languageNames = mapOf(
        MODE_ZH_CN to R.string.ui_chinese_simplified,
        MODE_ZH_TW to R.string.ui_chinese_traditional,
        MODE_EN to R.string.ui_english,
        MODE_ES to R.string.ui_spanish,
        MODE_JA to R.string.ui_japanese,
        MODE_KO to R.string.ui_korean,
        MODE_FR to R.string.ui_french,
        MODE_DE to R.string.ui_german,
        MODE_IT to R.string.ui_italian,
        MODE_RU to R.string.ui_russian,
    )

    /** The languages to choose from, in the order they are shown. */
    val languages: List<Pair<String, Int>> = languageNames.toList()

    private const val PREFS = AppLanguage.PREFS
    private const val KEY_MODE = AppLanguage.KEY_MODE
    private const val KEY_APP_LOCALES_MIGRATED = "app_locales_migrated"

    private fun store(context: Context) = prefs(context, PREFS)

    /**
     * Connects the existing language preference to Android's per-app language APIs.
     * On Android 13+, the system setting becomes the source of truth after a one-time
     * migration. Older versions continue restoring the app's own stored preference.
     */
    fun initialize(context: Context) {
        val preferences = store(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!preferences.getBoolean(KEY_APP_LOCALES_MIGRATED, false)) {
                val legacyMode = storedMode(context)
                val systemLocales = context.getSystemService(LocaleManager::class.java).applicationLocales
                if (systemLocales.isEmpty && preferences.contains(KEY_MODE)) {
                    setApplicationLocales(context, legacyMode)
                }
                preferences.setBoolean(KEY_APP_LOCALES_MIGRATED, true, commit = true)
            }
            syncStoredMode(context, systemMode(context))
        } else {
            setApplicationLocales(context, storedMode(context))
        }
    }

    fun getMode(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return systemMode(context).also { syncStoredMode(context, it) }
        }
        return storedMode(context)
    }

    private fun storedMode(context: Context): String {
        return store(context).getString(KEY_MODE, MODE_SYSTEM).takeIf { it in languageNames } ?: MODE_SYSTEM
    }

    fun setMode(context: Context, mode: String) {
        val normalized = mode.takeIf { it in languageNames } ?: MODE_SYSTEM
        store(context).setString(KEY_MODE, normalized)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            store(context).setBoolean(KEY_APP_LOCALES_MIGRATED, true)
        }
        setApplicationLocales(context, normalized)
        // Older Android versions only recreate AppCompat activities. Notify running services too.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            context.sendBroadcast(LanguageChangedBroadcast.intent(context))
        }
    }

    private fun setApplicationLocales(context: Context, mode: String) {
        val tags = mode.takeUnless { it == MODE_SYSTEM }.orEmpty()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                LocaleList.forLanguageTags(tags)
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun systemMode(context: Context): String {
        val tags = context.getSystemService(LocaleManager::class.java)
            .applicationLocales
            .toLanguageTags()
        return modeFromLanguageTags(tags)
    }

    private fun syncStoredMode(context: Context, mode: String) {
        if (storedMode(context) != mode) {
            store(context).setString(KEY_MODE, mode)
        }
    }

    internal fun modeFromLanguageTags(tags: String): String {
        val primaryTag = tags.substringBefore(',').trim()
        val locale = Locale.forLanguageTag(primaryTag)
        return when {
            locale.isChineseLanguage() -> if (locale.usesTraditionalChinese()) MODE_ZH_TW else MODE_ZH_CN
            else -> locale.language.takeIf { it in languageNames } ?: MODE_SYSTEM
        }
    }

    fun currentDisplayName(context: Context): String {
        val mode = getMode(context)
        languageNames[mode]?.let { return context.getString(it) }

        return context.getString(R.string.ui_follow_system) + " · " + systemLanguageName(context)
    }

    internal fun matchesCurrentLanguage(context: Context, mode: String): Boolean {
        val target = if (mode == MODE_SYSTEM) {
            Resources.getSystem().configuration.locales[0]
        } else {
            Locale.forLanguageTag(mode)
        }
        return languageNameRes(target) == languageNameRes(context.resources.configuration.locales[0])
    }

    internal fun systemLanguageName(context: Context): String {
        val locale = Resources.getSystem().configuration.locales[0]
        return context.getString(languageNameRes(locale))
    }

    internal fun languageNameRes(locale: Locale): Int {
        if (!locale.isChineseLanguage()) {
            return languageNames[locale.language] ?: R.string.ui_english
        }

        return if (locale.usesTraditionalChinese()) {
            R.string.ui_chinese_traditional
        } else {
            R.string.ui_chinese_simplified
        }
    }
}
