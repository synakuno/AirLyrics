package com.andsi.airlyrics.core.model

/** How the lyrics card looks and behaves. */
data class LyricsCardSettings(
    /** Each syllable shows up when it is sung instead of waiting in gray. */
    val appearWhenSung: Boolean = true,
    /** The letters climb to their place as they are sung. */
    val lift: Boolean = true,
    /** Long notes swell and shine. */
    val glow: Boolean = true,
    val mini: Boolean = false,
    val hideInSilence: Boolean = true,
    val movable: Boolean = false,
    val background: LyricsCardBackground = LyricsCardBackground.COVER,
    val opacityPercent: Int = 100,
    /** With the card on the lock screen, the lyrics go on in the Always On Display. */
    val alwaysOnDisplay: Boolean = true,
)

enum class LyricsCardBackground(val key: String) {
    COVER("cover"),
    DARK("dark"),
    BLACK("black"),
    ;

    companion object {
        fun fromKey(key: String?): LyricsCardBackground = entries.firstOrNull { it.key == key } ?: COVER
    }
}
