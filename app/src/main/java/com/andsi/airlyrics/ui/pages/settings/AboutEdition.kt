package com.andsi.airlyrics.ui.pages.settings

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.andsi.airlyrics.R
import com.andsi.airlyrics.design.tokens.AirUiTokens
import com.andsi.airlyrics.ui.components.enableSoftPressFeedback
import com.andsi.airlyrics.ui.components.showAirDialog
import com.andsi.airlyrics.ui.components.statusPill
import com.andsi.airlyrics.ui.model.MainUiHost
import com.andsi.airlyrics.ui.theme.colorAccentText
import com.andsi.airlyrics.ui.theme.colorText
import com.andsi.airlyrics.ui.theme.colorTextMuted
import com.andsi.airlyrics.ui.theme.colorTextStrong
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The version of AirLyrics this edition is built on, which opens what its author wrote about each one. */
internal fun MainUiHost.originalVersionEntry(): View {
    val releases = loadBundledReleaseNotes()
    val version = releases.firstOrNull()?.version.orEmpty()
    return LinearLayout(this).apply {
        gravity = Gravity.CENTER
        minimumWidth = dp(AirUiTokens.Layout.IconTouchSize)
        minimumHeight = dp(AirUiTokens.Layout.IconTouchSize + AirUiTokens.Space.Xxl + AirUiTokens.Space.Xxs)
        contentDescription = getString(R.string.ui_edition_version, "AirLyrics", version)
        addView(
            statusPill(this@originalVersionEntry, version, playing = true).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT),
        )
        isFocusable = true
        enableSoftPressFeedback()
        setOnClickListener { showHistory("AirLyrics", releases) }
    }
}

/** Every version of this edition in one list, to follow how it grew, and whether there is a newer one. */
internal fun MainUiHost.showEditionHistory() {
    val updates = appUpdates
    showHistory(getString(R.string.ui_edition_history), loadEditionReleaseNotes()) {
        if (updates != null) {
            val status = FrameLayout(context)
            addView(status)
            bindAppUpdateState(status, updates.availableUpdate) { release ->
                status.removeAllViews()
                status.addView(
                    if (release == null) currentReleaseStatus(updates)
                    else availableUpdateShortcut(release.versionName) { showAppUpdateDialog() },
                )
                status.setPadding(0, 0, 0, dp(AirUiTokens.Space.Xxl))
            }
        }
    }
}

private fun MainUiHost.showHistory(title: String, releases: List<AppReleaseNotes>, header: LinearLayout.() -> Unit = {}) {
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(resources.configuration.locales[0])
    showAirDialog(
        title = title,
        positiveText = null,
        showCloseButton = true,
        body = {
            header()
            releases.forEachIndexed { index, release ->
                addView(
                    TextView(context).apply {
                        text = release.version
                        textSize = AirUiTokens.TextSize.DialogTitle
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(if (index == 0) colorAccentText else colorTextStrong)
                        setPadding(0, if (index == 0) 0 else dp(AirUiTokens.Space.Xxl * 2), 0, 0)
                    },
                )
                release.date?.let { date ->
                    addView(
                        TextView(context).apply {
                            text = dates.format(date)
                            textSize = AirUiTokens.TextSize.BodySmall
                            setTextColor(colorTextMuted)
                        },
                    )
                }
                addView(
                    TextView(context).apply {
                        text = formatNotes(release.notes)
                        textSize = AirUiTokens.TextSize.Body
                        setTextColor(colorText)
                        setLineSpacing(dp(AirUiTokens.Space.Sm).toFloat(), 1f)
                        setPadding(0, dp(AirUiTokens.Space.Lg), 0, 0)
                    },
                )
            }
        },
    )
}
