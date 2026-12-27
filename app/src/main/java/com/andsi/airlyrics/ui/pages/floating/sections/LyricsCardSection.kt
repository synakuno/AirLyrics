package com.andsi.airlyrics.ui.pages.floating.sections

import android.widget.LinearLayout
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.andsi.airlyrics.R
import com.andsi.airlyrics.core.model.FloatingLyricsTextSize
import com.andsi.airlyrics.core.model.LyricsCardBackground
import com.andsi.airlyrics.core.model.LyricsCardSettings
import com.andsi.airlyrics.core.model.LyricsContentDisplayMode
import com.andsi.airlyrics.core.model.LyricsNowBarMode
import com.andsi.airlyrics.core.model.LyricsVoiceSettings
import com.andsi.airlyrics.ui.components.card
import com.andsi.airlyrics.ui.components.horizontalButtons
import com.andsi.airlyrics.ui.components.panelChoiceRow
import com.andsi.airlyrics.ui.components.panelSwitch
import com.andsi.airlyrics.ui.components.smallHint
import com.andsi.airlyrics.ui.model.KeyedOptionItem
import com.andsi.airlyrics.ui.pages.floating.FloatingPageScope
import com.andsi.airlyrics.ui.pages.floating.floatingSectionTitle
import kotlin.math.abs

/** Everything the lyrics card can change, in plain sight and applied to the preview and the overlay at once. */
internal fun FloatingPageScope.addLyricsCardSections(list: LinearLayout) = with(host) {
    list.addView(lyricsCardPreview())
    list.addView(
        card(host) {
            addOverlayStyleRow(this)
            addView(
                horizontalButtons(
                    host,
                    getString(R.string.ui_show) to { uiActions.showFloatingLyrics() },
                    getString(R.string.ui_hide) to { uiActions.hideFloatingLyrics() },
                ),
            )
        },
    )
    addLyricsControls(list)
    addAnimationControls(list)
    addAppearanceControls(list)
    addPlaceControls(list)
    addLockScreenControls(list)
    list.addView(floatingSectionTitle(getString(R.string.ui_behavior)))
    list.addView(settingGrid(offsetTile(), autoHideTile(), displayScopeTile()))
}

private fun FloatingPageScope.addOverlayStyleRow(panel: LinearLayout) = with(host) {
    panel.addView(
        panelChoiceRow(
            label = getText(R.string.ui_overlay_style),
            options = listOf(getText(R.string.ui_overlay_card), getText(R.string.ui_overlay_floating)),
            selectedIndex = 0,
        ) { index -> setLyricsCardEnabled(index == 0) },
    )
}

/** The first thing on the page of the floating lyrics: one touch goes back to the card, and the page changes with it. */
internal fun FloatingPageScope.addOverlayStyleSection(list: LinearLayout) = section(list, R.string.ui_overlay_style) {
    addView(
        host.liveOptionGrid(
            listOf(
                KeyedOptionItem("card", host.getString(R.string.ui_overlay_card), selected = false) {
                    host.setLyricsCardEnabled(true)
                },
                KeyedOptionItem("floating", host.getString(R.string.ui_overlay_floating), selected = true) {},
            ),
        ),
    )
}

private fun FloatingPageScope.changeCard(update: (LyricsCardSettings) -> LyricsCardSettings) {
    host.setLyricsCardSettings(update(host.lyricsCardSettings()))
}

private fun FloatingPageScope.changeVoices(update: (LyricsVoiceSettings) -> LyricsVoiceSettings) {
    host.setLyricsVoiceSettings(update(host.lyricsVoiceSettings()))
    host.notifyFloatingTextChanged()
}

private fun FloatingPageScope.section(list: LinearLayout, @StringRes title: Int, content: LinearLayout.() -> Unit) {
    list.addView(host.floatingSectionTitle(host.getString(title)))
    list.addView(card(host, content))
}

private fun FloatingPageScope.addSwitch(
    panel: LinearLayout,
    @StringRes title: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) = panelSwitch(host, host.getString(title), checked, onChange).also(panel::addView)

private fun FloatingPageScope.addLyricsControls(list: LinearLayout) = section(list, R.string.ui_lyrics_display) {
    val voices = host.lyricsVoiceSettings()
    addSwitch(this, R.string.ui_show_romaji, voices.showRomaji) { on -> changeVoices { it.copy(showRomaji = on) } }
    addSwitch(
        this, R.string.ui_card_translation, contentDisplayMode() != LyricsContentDisplayMode.ORIGINAL_ONLY,
    ) { on ->
        host.setLyricsContentDisplayMode(
            if (on) LyricsContentDisplayMode.ORIGINAL_WITH_TRANSLATION else LyricsContentDisplayMode.ORIGINAL_ONLY,
        )
        host.notifyFloatingTextChanged()
    }
    addHideChineseSwitch(this)
    val names = panelSwitch(host, host.getString(R.string.ui_show_voice_names), voices.showVoiceNames) { on ->
        changeVoices { it.copy(showVoiceNames = on) }
    }
    names.isVisible = voices.separateVoices
    addSwitch(this, R.string.ui_separate_voices, voices.separateVoices) { on ->
        names.isVisible = on
        changeVoices { it.copy(separateVoices = on) }
    }
    addView(names)
}

private fun FloatingPageScope.addAnimationControls(list: LinearLayout) = section(list, R.string.ui_animation) {
    val settings = host.lyricsCardSettings()
    addSwitch(this, R.string.ui_card_appear_long, settings.appearWhenSung) { on -> changeCard { it.copy(appearWhenSung = on) } }
    addSwitch(this, R.string.ui_card_lift, settings.lift) { on -> changeCard { it.copy(lift = on) } }
    addSwitch(this, R.string.ui_card_glow, settings.glow) { on -> changeCard { it.copy(glow = on) } }
}

private fun FloatingPageScope.addAppearanceControls(list: LinearLayout) = section(list, R.string.ui_appearance) {
    val settings = host.lyricsCardSettings()
    with(host) {
        val sizes = CARD_TEXT_SIZES
        addView(
            panelChoiceRow(
                label = getText(R.string.ui_font_size),
                options = sizes.map { "${(it * 100 / FloatingLyricsTextSize.DEFAULT_SP).toInt()}%" },
                selectedIndex = sizes.indices.minBy { abs(sizes[it] - style().textSizeSp) },
            ) { index ->
                applyFloatingTextSize(sizes[index], refreshPage = false)
                notifyFloatingTextChanged()
            },
        )
        val backgrounds = LyricsCardBackground.entries
        addView(
            panelChoiceRow(
                label = getText(R.string.ui_background),
                options = backgrounds.map { background ->
                    getText(
                        when (background) {
                            LyricsCardBackground.COVER -> R.string.ui_card_background_cover
                            LyricsCardBackground.DARK -> R.string.ui_card_background_dark
                            LyricsCardBackground.BLACK -> R.string.ui_card_background_black
                        },
                    )
                },
                selectedIndex = backgrounds.indexOf(settings.background),
            ) { index -> changeCard { it.copy(background = backgrounds[index]) } },
        )
        addView(
            panelChoiceRow(
                label = getText(R.string.ui_opacity),
                options = CARD_OPACITIES.map { "$it%" },
                selectedIndex = CARD_OPACITIES.indices.minBy { abs(CARD_OPACITIES[it] - settings.opacityPercent) },
            ) { index -> changeCard { it.copy(opacityPercent = CARD_OPACITIES[index]) } },
        )
    }
    addSwitch(this, R.string.ui_card_mini_long, settings.mini) { on -> changeCard { it.copy(mini = on) } }
    addSwitch(this, R.string.ui_card_hide_in_silence, settings.hideInSilence) { on -> changeCard { it.copy(hideInSilence = on) } }
}

private fun FloatingPageScope.addPlaceControls(list: LinearLayout) = section(list, R.string.ui_card_place) {
    addSwitch(this, R.string.ui_card_movable, host.lyricsCardSettings().movable) { on -> changeCard { it.copy(movable = on) } }
    val clickThrough = addSwitch(this, R.string.ui_click_through, host.uiState.clickThrough) { checked ->
        if (checked != host.uiState.clickThrough) {
            host.uiActions.toggleClickThrough()
            pageRefs.clickThroughSwitch?.isChecked = host.uiState.clickThrough
        }
    }
    pageRefs.clickThroughSwitch = clickThrough
    addView(smallHint(host, host.getString(R.string.ui_card_swipe_hint)))
    addView(horizontalButtons(host, host.getString(R.string.ui_card_reset_place) to { host.resetLyricsCardPlace() }))
}

private fun FloatingPageScope.addLockScreenControls(list: LinearLayout) = section(list, R.string.ui_now_bar) {
    addLockScreenRow(this, R.string.ui_overlay_style)
}

/** What takes the lyrics to the lock screen, which works the same with the card and with the floating lyrics. */
internal fun FloatingPageScope.addLockScreenRow(panel: LinearLayout, @StringRes label: Int) {
    val modes = LyricsNowBarMode.entries
    panel.addView(
        host.panelChoiceRow(
            label = host.getText(label),
            options = modes.map { mode ->
                host.getText(
                    when (mode) {
                        LyricsNowBarMode.PLAYER -> R.string.ui_now_bar_player
                        LyricsNowBarMode.CARD -> R.string.ui_overlay_card
                        LyricsNowBarMode.OFF -> R.string.ui_off
                    },
                )
            },
            selectedIndex = modes.indexOf(host.lyricsNowBarMode()),
        ) { index -> host.setLyricsNowBarMode(modes[index]) },
    )
    panel.addView(smallHint(host, host.getString(R.string.ui_now_bar_hint)))
}

internal fun FloatingPageScope.addHideChineseSwitch(panel: LinearLayout) {
    addSwitch(panel, R.string.ui_hide_chinese_translations, host.hidesChineseTranslations()) { on ->
        host.setHidesChineseTranslations(on)
    }
}

private val CARD_TEXT_SIZES = listOf(15f, 18f, 21f, 24f)
private val CARD_OPACITIES = listOf(100, 85, 70, 55)
