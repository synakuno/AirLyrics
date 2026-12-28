package com.andsi.airlyrics.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import com.andsi.airlyrics.R
import com.andsi.airlyrics.lyrics.display.CardLine
import kotlin.math.abs

/** What the system shows for the moment of the song being sung. */
internal data class NowBarText(val title: String, val subtitle: String)

/**
 * Lends the lyrics to the Now Bar, which only accepts media players: the title grows syllable by syllable.
 * It exists only on the lock screen and while a song with timed lyrics is playing, so the music player keeps its place
 * otherwise, also when it is paused.
 */
internal class LyricsNowBar(
    private val service: FloatingLyricsService,
    private val host: LyricsCardHost,
    private val wanted: () -> Boolean,
    private val cover: () -> Bitmap?,
    private val uptimeMillis: () -> Long = SystemClock::uptimeMillis,
) {
    var session: MediaSession? = null
        private set
    var isShown = false
        private set
    private var shownText: NowBarText? = null
    private var shownCover: Bitmap? = null
    private var shownPlaying = false
    private var statePositionMs = 0L
    private var stateUptimeMs = 0L
    private var idleSinceMs = 0L
    private var postedAtMs = 0L

    private val manager get() = service.getSystemService(NotificationManager::class.java)

    fun update() {
        if (!wanted()) {
            release()
            return
        }
        val now = uptimeMillis()
        val playing = host.isPlaying
        val idleLimitMs = when {
            // The next song needs a moment to load its lyrics; do not blink in between.
            host.timeline.lines.isEmpty() -> LOADING_GRACE_MS
            !playing -> LyricsCardHost.PAUSE_GRACE_MS
            else -> Long.MAX_VALUE
        }
        if (idleLimitMs == Long.MAX_VALUE) idleSinceMs = 0L else if (idleSinceMs == 0L) idleSinceMs = now
        val expired = idleSinceMs != 0L && now - idleSinceMs >= idleLimitMs
        val nothingToShow = host.timeline.lines.isEmpty() && !isShown
        if (expired || nothingToShow || (!isShown && !playing)) {
            release()
            return
        }

        val text = currentText()
        val picture = cover()
        // Android drops the updates of an app that posts more than about five a second.
        val due = !isShown || playing != shownPlaying || now - postedAtMs >= MIN_POST_INTERVAL_MS
        val changed = due && (!isShown || text != shownText || picture !== shownCover || playing != shownPlaying)
        updateSession(text, picture, playing, now, changed)
        if (!changed) return
        isShown = true
        postedAtMs = now
        shownText = text
        shownCover = picture
        shownPlaying = playing
        ensureChannel()
        runCatching { manager.notify(NOTIFICATION_ID, playerNotification(text, picture)) }
    }

    fun release() {
        session?.let {
            it.isActive = false
            it.release()
        }
        session = null
        if (isShown) manager.cancel(NOTIFICATION_ID)
        isShown = false
        idleSinceMs = 0L
        shownText = null
        shownCover = null
    }

    private fun currentText(): NowBarText {
        val line = host.timeline.at(host.lyricsPositionMs()).main ?: return NowBarText(host.title, host.artist)
        val options = host.options
        return when {
            options.translationOnly && line.translation.isNotEmpty() -> NowBarText(line.translation, host.title)
            options.showTranslation && line.translation.isNotEmpty() -> NowBarText(sungText(line), line.translation)
            options.showRomaji && line.romaji.isNotEmpty() -> NowBarText(sungText(line), sungRomaji(line))
            else -> NowBarText(sungText(line), host.title)
        }
    }

    /** The line up to the syllable being sung. The Now Bar draws plain text, so this is all the karaoke it can do. */
    private fun sungText(line: CardLine): String {
        if (!host.options.karaoke || !host.options.appearWhenSung || line.segments.isEmpty()) return line.text
        val position = host.lyricsPositionMs()
        val sung = line.segments.indexOfLast { it.startMs <= position }.coerceAtLeast(0)
        return line.segments.take(sung + 1).joinToString("") { it.text }.trim().ifEmpty { line.text }
    }

    private fun sungRomaji(line: CardLine): String {
        if (!host.options.karaoke || !host.options.appearWhenSung || line.timedRomaji.isEmpty()) return line.romaji
        val position = host.lyricsPositionMs()
        val sung = line.timedRomaji.indexOfLast { it.startMs <= position }.coerceAtLeast(0)
        return line.timedRomaji.take(sung + 1).joinToString("") { it.text }.trim()
    }

    private fun updateSession(text: NowBarText, picture: Bitmap?, playing: Boolean, now: Long, changed: Boolean) {
        val isNew = session == null
        val current = session ?: MediaSession(service, SESSION_TAG).also {
            it.setCallback(controls, service.syncHandler)
            session = it
        }
        if (changed) {
            current.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, text.title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, text.subtitle)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, host.title)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, host.durationMs)
                    .apply { picture?.let { putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) } }
                    .build(),
            )
        }
        val position = host.playbackPositionMs()
        val expected = statePositionMs + if (shownPlaying) now - stateUptimeMs else 0L
        if (isNew || playing != shownPlaying || abs(position - expected) > POSITION_DRIFT_MS) {
            statePositionMs = position
            stateUptimeMs = now
            current.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(PLAYER_ACTIONS)
                    .setState(
                        if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                        position,
                        if (playing) 1f else 0f,
                    )
                    .build(),
            )
        }
        if (isNew) current.isActive = true
    }

    /** Every button is passed on to the real player. */
    private val controls = object : MediaSession.Callback() {
        override fun onPlay() {
            if (!host.isPlaying) host.playPause()
        }

        override fun onPause() {
            if (host.isPlaying) host.playPause()
        }

        override fun onSkipToNext() = host.next()
        override fun onSkipToPrevious() = host.previous()
        override fun onSeekTo(pos: Long) = host.seekTo(pos)
    }

    private fun playerNotification(text: NowBarText, picture: Bitmap?): Notification =
        Notification.Builder(service, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_air_notification)
            .setContentTitle(text.title)
            .setContentText(text.subtitle)
            .setLargeIcon(picture)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(host.isPlaying)
            .setContentIntent(openPlayer())
            .setStyle(Notification.MediaStyle().setMediaSession(session?.sessionToken))
            .build()

    private fun openPlayer(): PendingIntent? {
        val player = service.selectedSourcePackage ?: return null
        val intent = service.packageManager.getLaunchIntentForPackage(player) ?: return null
        return PendingIntent.getActivity(
            service, NOTIFICATION_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, service.getString(R.string.ui_now_bar), NotificationManager.IMPORTANCE_LOW,
        )
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val NOTIFICATION_ID = 2
        private const val CHANNEL_ID = "lyrics_now_bar"
        private const val SESSION_TAG = "AirLyrics"
        private const val LOADING_GRACE_MS = 5_000L
        private const val MIN_POST_INTERVAL_MS = 260L
        private const val POSITION_DRIFT_MS = 700L
        private const val PLAYER_ACTIONS = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO
    }
}
