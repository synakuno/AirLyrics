package com.andsi.airlyrics.floating

import android.content.Intent
import android.media.session.MediaController
import android.os.SystemClock
import com.andsi.airlyrics.R
import com.andsi.airlyrics.core.model.FloatingLyricsTextSize
import com.andsi.airlyrics.core.model.LyricsContentDisplayMode
import com.andsi.airlyrics.media.CurrentMediaReader
import com.andsi.airlyrics.media.mediaArtwork
import com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore
import com.andsi.airlyrics.settings.store.LyricsSettingsStore
import java.util.concurrent.Executors

/** Feeds the lyrics card from the service and carries out what its buttons ask for. */
internal class FloatingServiceCard(private val service: FloatingLyricsService) : LyricsCardHost {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "AirLyrics-CardArtwork") }
    private var artworkKey: String? = null
    private var artworkSong: PlaybackLyricsKey? = null
    private var artworkChecks = 0
    private var cachedOptions: LyricsCardOptions? = null

    val window = LyricsCardWindow(service, this)
    val nowBar = LyricsNowBar(
        service, this,
        mode = { FloatingLyricsStyleStore.getNowBarMode(service) },
        cover = { window.artwork?.cover },
    )

    fun tick() {
        window.tick()
        nowBar.update()
    }

    override val timeline get() = service.renderer.cardTimeline
    override val title get() = service.currentMedia.title
    override val artist get() = service.currentMedia.artist
    override val durationMs get() = service.currentMedia.durationMs
    override val isPlaying get() = service.playbackClock.isPlaying
    override val options: LyricsCardOptions get() = cachedOptions ?: readOptions().also { cachedOptions = it }
    override val labels
        get() = LyricsCardHost.Labels(
            romaji = service.getString(R.string.ui_card_romaji),
            translation = service.getString(R.string.ui_card_translation),
            mini = service.getString(R.string.ui_card_mini),
            more = service.getString(R.string.ui_card_more),
        )

    override fun lyricsPositionMs(): Long = service.renderer.getEstimatedPositionMs()
    override fun playbackPositionMs(): Long = service.playbackClock.estimatedPositionMs()

    /** Settings are read once and kept until something changes them. */
    fun settingsChanged() {
        cachedOptions = null
        window.tick()
        if (nowBar.isShown) nowBar.update()
    }

    private fun readOptions(): LyricsCardOptions {
        val mode = LyricsSettingsStore.getContentDisplayMode(service)
        val voices = LyricsSettingsStore.getVoiceSettings(service)
        val textSize = FloatingLyricsStyleStore.getStyle(service).textSizeSp
        return LyricsCardOptions(
            mini = FloatingLyricsStyleStore.isLyricsCardMini(service),
            showRomaji = voices.showRomaji,
            showTranslation = mode != LyricsContentDisplayMode.ORIGINAL_ONLY,
            translationOnly = mode == LyricsContentDisplayMode.TRANSLATION_ONLY,
            karaoke = LyricsSettingsStore.isWordByWordLyricsEnabled(service),
            separateVoices = voices.separateVoices,
            showVoiceNames = voices.showVoiceNames,
            textScale = (textSize / FloatingLyricsTextSize.DEFAULT_SP).coerceIn(.8f, 1.4f),
            everyoneLabel = service.getString(R.string.ui_voice_everyone),
        )
    }

    /** Players often publish the cover a moment after the title, so it is checked again for a while. */
    fun refreshArtwork() {
        if (service.currentMedia.isEmpty) return
        val song = service.currentMedia.playbackLyricsKey()
        if (song != artworkSong) {
            artworkSong = song
            artworkChecks = 0
        }
        if (artworkChecks >= MAX_ARTWORK_CHECKS) return
        artworkChecks++
        val artwork = controller()?.metadata.mediaArtwork() ?: return
        if (artwork.refreshKey == artworkKey) return
        artworkKey = artwork.refreshKey
        val key = artworkKey
        worker.execute {
            val loaded = LyricsCardArtwork.load(service, artwork)
            service.syncHandler.post { if (key == artworkKey) window.artwork = loaded }
        }
    }

    fun close() {
        nowBar.release()
        worker.shutdown()
    }

    private fun controller(): MediaController? =
        CurrentMediaReader.selectedController(CurrentMediaReader.getActiveControllers(service), service.selectedSourcePackage)

    private fun control(action: MediaController.TransportControls.() -> Unit) {
        val controls = controller()?.transportControls ?: return
        runCatching { controls.action() }
        // The player needs a moment before it reports the new state.
        service.syncHandler.postAtTime({ service.refreshSelectedCurrentMediaInfo() }, SystemClock.uptimeMillis() + CONTROL_DELAY_MS)
    }

    override fun seekTo(positionMs: Long) {
        control { seekTo(positionMs) }
        // Follow the finger at once; the player's own report corrects it afterwards.
        val playing = service.playbackClock.isPlaying
        service.playbackClock.reset()
        service.playbackClock.update(positionMs, playing)
        service.renderer.tick()
    }

    override fun previous() = control { skipToPrevious() }
    override fun next() = control { skipToNext() }
    override fun playPause() {
        val playing = isPlaying
        control { if (playing) pause() else play() }
    }

    override fun toggleRomaji() {
        val settings = LyricsSettingsStore.getVoiceSettings(service)
        LyricsSettingsStore.setVoiceSettings(service, settings.copy(showRomaji = !settings.showRomaji))
        settingsChanged()
    }

    override fun toggleTranslation() {
        val mode = if (options.showTranslation) LyricsContentDisplayMode.ORIGINAL_ONLY
        else LyricsContentDisplayMode.ORIGINAL_WITH_TRANSLATION
        LyricsSettingsStore.setContentDisplayMode(service, mode)
        settingsChanged()
    }

    override fun toggleMini() {
        FloatingLyricsStyleStore.setLyricsCardMini(service, !options.mini)
        settingsChanged()
    }

    override fun openApp() {
        val intent = service.packageManager.getLaunchIntentForPackage(service.packageName) ?: return
        runCatching { service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private companion object {
        const val MAX_ARTWORK_CHECKS = 8
        const val CONTROL_DELAY_MS = 250L
    }
}
