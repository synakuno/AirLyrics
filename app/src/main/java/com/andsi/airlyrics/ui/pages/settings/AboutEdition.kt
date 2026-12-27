package com.andsi.airlyrics.ui.pages.settings

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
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

/** A version with the name of what it belongs to above it. */
internal fun MainUiHost.namedVersion(name: String, version: View): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    addView(
        TextView(context).apply {
            text = name
            textSize = AirUiTokens.TextSize.Caption
            setTextColor(colorTextMuted)
        },
    )
    addView(version, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
}

/** The version of this edition, which opens its history. */
internal fun MainUiHost.editionVersionEntry(): View {
    val version = loadEditionReleaseNotes().firstOrNull()?.version.orEmpty()
    return LinearLayout(this).apply {
        gravity = Gravity.CENTER
        minimumWidth = dp(AirUiTokens.Layout.IconTouchSize)
        minimumHeight = dp(AirUiTokens.Layout.IconTouchSize + AirUiTokens.Space.Xxl + AirUiTokens.Space.Xxs)
        contentDescription = getString(R.string.ui_edition_version, getString(R.string.app_name), version)
        addView(
            statusPill(this@editionVersionEntry, version, playing = true).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT),
        )
        isFocusable = true
        enableSoftPressFeedback()
        setOnClickListener { showEditionHistory() }
    }
}

/** Every version of this edition in one list, to follow how it grew. */
internal fun MainUiHost.showEditionHistory() {
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(resources.configuration.locales[0])
    showAirDialog(
        title = getString(R.string.ui_edition_history),
        positiveText = null,
        showCloseButton = true,
        body = {
            loadEditionReleaseNotes().forEachIndexed { index, release ->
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
