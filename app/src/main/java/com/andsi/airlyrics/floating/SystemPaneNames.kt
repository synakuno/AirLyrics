package com.andsi.airlyrics.floating

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources

/** What the system interface calls the lock screen and the panels that cover it, in the language of the phone. */
internal class SystemPaneNames(private val lockScreen: Set<String>, private val shade: Set<String>) {
    /** True for a panel over the lock screen, false for the lock screen itself and null for anything else. */
    fun isShade(title: String): Boolean? {
        val name = title.trim().lowercase()
        return when {
            name.isEmpty() -> null
            name in lockScreen -> false
            name in shade -> true
            // Makers rename their panels, so the usual words count too.
            lockWords.any { it in name } -> false
            shadeWords.any { it in name } -> true
            else -> null
        }
    }

    companion object {
        private const val SYSTEM_UI = "com.android.systemui"
        private val lockWords = listOf("lock screen", "lockscreen", "pantalla de bloqueo")
        private val shadeWords = listOf(
            "notification", "quick settings", "quick panel", "notificaciones", "ajustes r\u00E1pidos", "panel r\u00E1pido",
        )

        @SuppressLint("DiscouragedApi")
        fun read(context: Context): SystemPaneNames {
            // This app may have its own language; the panels speak the one of the phone.
            val resources = runCatching {
                context.createPackageContext(SYSTEM_UI, 0).createConfigurationContext(Resources.getSystem().configuration).resources
            }.getOrNull()
            fun names(vararg keys: String): Set<String> = keys.mapNotNull { key ->
                runCatching {
                    val id = resources?.getIdentifier("accessibility_desc_$key", "string", SYSTEM_UI) ?: 0
                    if (id == 0) null else resources?.getString(id)?.trim()?.lowercase()?.ifEmpty { null }
                }.getOrNull()
            }.toSet()
            return SystemPaneNames(
                lockScreen = names("lock_screen"),
                shade = names("notification_shade", "quick_settings", "quick_settings_edit", "qs_notification_shade"),
            )
        }
    }
}
