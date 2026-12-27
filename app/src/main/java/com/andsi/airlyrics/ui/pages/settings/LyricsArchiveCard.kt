package com.andsi.airlyrics.ui.pages.settings

import android.view.View
import com.andsi.airlyrics.R
import com.andsi.airlyrics.ui.components.actionButton
import com.andsi.airlyrics.ui.components.card
import com.andsi.airlyrics.ui.components.normalText
import com.andsi.airlyrics.ui.components.panelSwitch
import com.andsi.airlyrics.ui.components.smallHint
import com.andsi.airlyrics.ui.model.MainUiHost

/** The user's own archive on GitHub: on or off, how many songs it has and a button to look for new ones now. */
internal fun createLyricsArchiveCard(host: MainUiHost): View = with(host) {
    val status = normalText(host, "")
    card(host) {
        addView(panelSwitch(host, getString(R.string.ui_archive), usesLyricsArchive()) { on -> setUsesLyricsArchive(on) })
        addView(smallHint(host, getString(R.string.ui_archive_hint, lyricsArchiveName)))
        addView(status)
        addView(
            actionButton(host, getString(R.string.ui_archive_update)) {
                status.text = getString(R.string.ui_archive_updating)
                describeLyricsArchive(refresh = true) { status.text = it }
            },
        )
        describeLyricsArchive(refresh = false) { status.text = it }
    }
}
