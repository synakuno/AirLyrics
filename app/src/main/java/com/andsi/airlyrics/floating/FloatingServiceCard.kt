package com.andsi.airlyrics.floating

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.PowerManager
import android.view.Display
import android.view.KeyEvent
import com.andsi.airlyrics.R
import com.andsi.airlyrics.core.model.FloatingLyricsTextSize
import com.andsi.airlyrics.core.model.LyricsCardSettings
import com.andsi.airlyrics.core.model.LyricsContentDisplayMode
import com.andsi.airlyrics.core.model.LyricsNowBarMode
import com.andsi.airlyrics.media.CurrentMediaReader
import com.andsi.airlyrics.media.mediaArtwork
import com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore
import com.andsi.airlyrics.settings.store.LyricsSettingsStore
import java.util.concurrent.Executors
import kotlin.math.abs

/** The card's options as they are stored now. */
internal fun readLyricsCardOptions(context: Context): LyricsCardOptions {
    val mode = LyricsSettingsStore.getContentDisplayMode(context)
    val voices = LyricsSettingsStore.getVoiceSettings(context)
    val card = FloatingLyricsStyleStore.getLyricsCardSettings(context)
    val textSize = FloatingLyricsStyleStore.getStyle(context).textSizeSp
    return LyricsCardOptions(
        mini = card.mini,
        showRomaji = voices.showRomaji,
        showTranslation = mode != LyricsContentDisplayMode.ORIGINAL_ONLY,
        translationOnly = mode == LyricsContentDisplayMode.TRANSLATION_ONLY,
        karaoke = LyricsSettingsStore.isWordByWordLyricsEnabled(context),
        separateVoices = voices.separateVoices,
        showVoiceNames = voices.showVoiceNames,
        textScale = (textSize / FloatingLyricsTextSize.DEFAULT_SP).coerceIn(.8f, 1.4f),
        everyoneLabel = context.getString(R.string.ui_voice_everyone),
        appearWhenSung = card.appearWhenSung,
        lift = card.lift,
        glow = card.glow,
        hideInSilence = card.hideInSilence,
        movable = card.movable,
        background = card.background,
        opacity = card.opacityPercent / 100f,
        alwaysOnDisplay = card.alwaysOnDisplay,
    )
}

/** Feeds the lyrics card from the service and carries out what its buttons ask for. */
internal class FloatingServiceCard(private val service: FloatingLyricsService) : LyricsCardHost {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "AirLyrics-CardArtwork") }
    private var artworkKey: String? = null
    private var artworkSong: PlaybackLyricsKey? = null
    private var artworkChecks = 0
    private var cachedOptions: LyricsCardOptions? = null
    private var hidChinese = LyricsSettingsStore.hidesChineseTranslations(service)

    val window = LyricsCardWindow(service, this)
    val nowBar = LyricsNowBar(
        service, this,
        wanted = { isLocked && lockScreenMode == LyricsNowBarMode.PLAYER },
        cover = { window.artwork?.cover },
    )

    private val keyguard = service.getSystemService(KeyguardManager::class.java)
    private val power = service.getSystemService(PowerManager::class.java)
    private val lockScreenMode get() = FloatingLyricsStyleStore.getNowBarMode(service)
    private var lockWindow: LyricsCardWindow? = null
    private var lockOwner: LyricsLockScreenService? = null
    private val displays = service.getSystemService(DisplayManager::class.java)
    private val ambient = LyricsAmbientWindow(this, power)

    /** The screen is off, or shows the Always On Display. */
    private var isAsleep = false
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY || !isAsleep || !service.shouldSyncLyrics()) return
            // The clock stood still if the processor slept while nothing was shown.
            if (!ambient.isShown && showsSomething()) service.refreshSelectedCurrentMediaInfo()
            tick()
            service.scheduleNextLyricsSync()
        }
    }

    init {
        displays?.registerDisplayListener(displayListener, service.syncHandler)
    }

    private fun showsSomething(): Boolean =
        displays?.getDisplay(Display.DEFAULT_DISPLAY)?.state?.let { it != Display.STATE_OFF } ?: true

    /** Asleep, the lyrics advance in calm steps, and hardly at all while there is nothing to see. */
    val slowestSyncMs: Long
        get() = when {
            !isAsleep -> 0L
            showsSomething() -> LyricsAmbientView.STEP_MS
            else -> UNSEEN_STEP_MS
        }

    /** The status bar chip and its panel stay with the music player; the lyrics only take over the lock screen. */
    var isLocked = false
        internal set

    fun refreshLocked() {
        isAsleep = !power.isInteractive
        isLocked = keyguard.isKeyguardLocked || isAsleep
    }

    fun tick() {
        window.tick()
        nowBar.update()
        updateLockWindow()
    }

    private fun updateLockWindow() {
        val overlay = LyricsLockScreenService.connected
            ?.takeIf { isLocked && lockScreenMode == LyricsNowBarMode.CARD && timeline.lines.isNotEmpty() }
        ambient.accent = window.artwork?.accent
        ambient.update(overlay.takeIf { isAsleep && options.alwaysOnDisplay && isPlaying && showsSomething() })
        val owner = overlay.takeUnless { isAsleep }
        if (owner !== lockOwner) {
            lockWindow?.hide()
            lockWindow = owner?.let { LyricsCardWindow(it, this, onLockScreen = true) }
            lockOwner = owner
        }
        val card = lockWindow ?: return
        if (card.artwork !== window.artwork) card.artwork = window.artwork
        if (card.show()) card.tick()
    }

    /** Leaves the lock screen to the music player, such as when the lyrics are turned off. */
    fun leaveLockScreen() {
        nowBar.release()
        ambient.update(null)
        lockWindow?.hide()
        lockWindow = null
        lockOwner = null
    }

    override val timeline get() = service.renderer.cardTimeline
    override val title get() = service.currentMedia.title
    override val artist get() = service.currentMedia.artist
    override val durationMs get() = service.currentMedia.durationMs
    override val isPlaying get() = service.playbackClock.isPlaying
    override val options: LyricsCardOptions get() = cachedOptions ?: readLyricsCardOptions(service).also { cachedOptions = it }
    override val labels
        get() = LyricsCardHost.Labels(
            romaji = service.getString(R.string.ui_card_romaji),
            translation = service.getString(R.string.ui_card_translation),
            mini = service.getString(R.string.ui_card_mini),
            more = service.getString(R.string.ui_card_more),
            appear = service.getString(R.string.ui_card_appear),
            move = service.getString(R.string.ui_card_move),
            lock = service.getString(R.string.ui_card_lock),
            reset = service.getString(R.string.ui_card_reset),
        )

    override fun lyricsPositionMs(): Long = service.renderer.getEstimatedPositionMs()
    override fun playbackPositionMs(): Long = service.playbackClock.estimatedPositionMs()

    /** Settings are read once and kept until something changes them. */
    fun settingsChanged() {
        cachedOptions = null
        val hidesChinese = LyricsSettingsStore.hidesChineseTranslations(service)
        if (hidesChinese != hidChinese) {
            hidChinese = hidesChinese
            service.reloadCurrentLyrics()
        }
        window.tick()
        if (nowBar.isShown) nowBar.update()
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
        displays?.unregisterDisplayListener(displayListener)
        leaveLockScreen()
        worker.shutdown()
    }

    private fun controller(): MediaController? =
        CurrentMediaReader.selectedController(CurrentMediaReader.getActiveControllers(service), service.selectedSourcePackage)

    /**
     * Asks the player through its session and, if [worked] says that nothing happened, through the media key that a
     * headset would send. Some players only obey the second one when the order comes from another app.
     */
    private fun control(
        key: Int?,
        worked: (MediaController) -> Boolean,
        action: MediaController.TransportControls.() -> Unit,
    ) {
        val player = controller()
        player?.let { runCatching { it.transportControls.action() } }
        service.syncHandler.postDelayed(
            {
                if (player == null || !worked(player)) {
                    if (key != null) pressMediaKey(key) else service.showQuickFeedback(R.string.ui_player_no_answer)
                }
                service.refreshSelectedCurrentMediaInfo()
            },
            CONTROL_CHECK_MS,
        )
        service.syncHandler.postDelayed({ service.refreshSelectedCurrentMediaInfo() }, CONTROL_CHECK_MS * 2)
    }

    private fun pressMediaKey(key: Int) {
        val audio = service.getSystemService(AudioManager::class.java)
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            runCatching { audio.dispatchMediaKeyEvent(KeyEvent(action, key)) }
        }
    }

    private fun MediaController.positionMs() = CurrentMediaReader.estimatedPositionMs(playbackState)

    /** Follow the finger at once; the player's own report corrects it afterwards. */
    private fun assume(positionMs: Long, playing: Boolean) {
        service.playbackClock.reset()
        service.playbackClock.update(positionMs, playing)
        service.renderer.updateSpicyPlayback()
        service.renderer.tick()
        tick()
    }

    override fun seekTo(positionMs: Long) {
        val playing = isPlaying
        control(key = null, worked = { abs(it.positionMs() - positionMs) < SEEK_TOLERANCE_MS }) { seekTo(positionMs) }
        assume(positionMs, playing)
    }

    override fun playPause() {
        val pause = isPlaying
        val position = playbackPositionMs()
        control(
            key = if (pause) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY,
            worked = { (it.playbackState?.state == PlaybackState.STATE_PLAYING) != pause },
        ) { if (pause) pause() else play() }
        assume(position, playing = !pause)
    }

    override fun previous() = skip(KeyEvent.KEYCODE_MEDIA_PREVIOUS) { skipToPrevious() }
    override fun next() = skip(KeyEvent.KEYCODE_MEDIA_NEXT) { skipToNext() }

    private fun skip(key: Int, action: MediaController.TransportControls.() -> Unit) {
        val song = title
        // A new song, or this one from the start.
        control(
            key,
            worked = {
                it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) != song || it.positionMs() < SKIPPED_BELOW_MS
            },
            action,
        )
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

    private fun changeCard(update: (LyricsCardSettings) -> LyricsCardSettings) {
        FloatingLyricsStyleStore.setLyricsCardSettings(service, update(FloatingLyricsStyleStore.getLyricsCardSettings(service)))
        settingsChanged()
    }

    override fun toggleMini() {
        changeCard { it.copy(mini = !it.mini) }
    }

    override fun toggleAppearWhenSung() {
        changeCard { it.copy(appearWhenSung = !it.appearWhenSung) }
    }

    override fun setMovable(movable: Boolean) {
        changeCard { it.copy(movable = movable) }
    }

    override fun resetPlace() = window.resetPlace()

    override fun openApp() {
        val intent = service.packageManager.getLaunchIntentForPackage(service.packageName) ?: return
        runCatching { service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private companion object {
        const val MAX_ARTWORK_CHECKS = 8
        const val UNSEEN_STEP_MS = 1_000L
        const val CONTROL_CHECK_MS = 700L
        const val SEEK_TOLERANCE_MS = 4_000L
        const val SKIPPED_BELOW_MS = 2_500L
    }
}
