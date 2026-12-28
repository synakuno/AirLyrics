package com.andsi.airlyrics.floating

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.core.model.LyricsContentDisplayMode
import com.andsi.airlyrics.core.model.LyricsNowBarMode
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.media.model.CurrentMediaInfo
import com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore
import com.andsi.airlyrics.settings.store.LyricsSettingsStore
import com.andsi.airlyrics.settings.store.QuickFloatingStore
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSettings
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
class LyricsCardServiceTest {
    private lateinit var application: Application

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        application.getSharedPreferences("floating_lyrics_style", Context.MODE_PRIVATE).edit().clear().commit()
        ShadowSettings.setCanDrawOverlays(true)
        QuickFloatingStore.setDesiredVisible(application, true)
    }

    @After
    fun tearDown() {
        QuickFloatingStore.setDesiredVisible(application, false)
        application.getSharedPreferences("floating_lyrics_style", Context.MODE_PRIVATE).edit().clear().commit()
        ShadowSettings.setCanDrawOverlays(false)
    }

    @Test
    fun cardIsTheDefault_followsTheSong_andSwitchesToTheFloatingStyleAndBack() {
        val controller = Robolectric.buildService(FloatingLyricsService::class.java).create()
        val service = controller.get()
        assertTrue(service.showLyrics(manual = true))
        assertTrue(service.windowController.isVisible)
        assertNull(service.lyricsView)
        val card = requireNotNull(service.card.window.view)
        card.obstructed = false
        card.layout(0, 0, 1_000, 1)
        assertEquals("Nothing is shown before the lyrics arrive", 1, card.windowHeight())

        service.currentMedia = media()
        service.playbackClock.update(1_500L, isPlaying = false)
        service.applyLyricsResult(Result.success(lyrics()), media())
        service.card.window.tick()
        assertEquals("hello", service.renderer.cardTimeline.at(1_500L).main?.text)
        assertTrue(card.windowHeight() > 1)

        FloatingLyricsStyleStore.setLocked(service, true)
        assertFalse("A lock on the floating lyrics does not reach the card", FloatingLyricsStyleStore.isClickThrough(service))
        FloatingLyricsStyleStore.setLyricsCardEnabled(service, false)
        service.onStartCommand(FloatingServiceCommand.ApplyStyle.toIntent(service), 0, 1)
        assertFalse(service.card.window.isShown)
        assertNotNull(service.lyricsView)

        FloatingLyricsStyleStore.setLyricsCardEnabled(service, true)
        service.onStartCommand(FloatingServiceCommand.ApplyStyle.toIntent(service), 0, 2)
        assertTrue(service.card.window.isShown)
        assertNull(service.lyricsView)

        service.hideLyrics()
        assertFalse(service.windowController.isVisible)
        controller.destroy()
    }

    @Test
    fun nowBarPlayer_carriesTheLineAndItsTranslation_andLeavesWithTheLyrics() {
        val controller = Robolectric.buildService(FloatingLyricsService::class.java).create()
        val service = controller.get()
        LyricsSettingsStore.setContentDisplayMode(service, LyricsContentDisplayMode.ORIGINAL_WITH_TRANSLATION)
        val nowBar = service.card.nowBar
        assertTrue(service.showLyrics(manual = true))
        service.card.tick()
        assertFalse("The music player keeps the Now Bar until there are lyrics", nowBar.isShown)

        val playing = media().copy(isPlaying = true)
        service.currentMedia = playing
        service.playbackClock.update(1_500L, isPlaying = true)
        service.applyLyricsResult(Result.success(lyrics()), playing)
        service.card.settingsChanged()
        service.card.tick()
        assertFalse("Unlocked, the chip stays with the music player", nowBar.isShown)
        service.card.isLocked = true
        service.card.tick()
        assertEquals("hel" to "hola", posted(service))
        assertEquals(true, nowBar.session?.isActive)

        ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
        service.playbackClock.update(2_500L, isPlaying = true)
        service.card.tick()
        assertEquals("hello" to "hola", posted(service))

        ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
        service.playbackClock.update(40_000L, isPlaying = true)
        service.card.tick()
        assertEquals("Song" to "Singer", posted(service))

        service.card.playPause()
        assertFalse("The card follows the finger without waiting for the player", service.playbackClock.isPlaying)

        FloatingLyricsStyleStore.setNowBarMode(service, LyricsNowBarMode.OFF)
        service.card.settingsChanged()
        assertFalse(nowBar.isShown)
        assertNull(nowBar.session)
        controller.destroy()
    }

    @Test
    fun nowBarPlayer_leavesWhenTheSongIsPaused_andReturnsWithIt() {
        val controller = Robolectric.buildService(FloatingLyricsService::class.java).create()
        val service = controller.get()
        val nowBar = service.card.nowBar
        assertTrue(service.showLyrics(manual = true))
        val playing = media().copy(isPlaying = true)
        service.currentMedia = playing
        service.playbackClock.update(1_500L, isPlaying = true)
        service.applyLyricsResult(Result.success(lyrics()), playing)
        service.card.settingsChanged()
        service.card.isLocked = true
        service.card.tick()
        assertTrue(nowBar.isShown)

        service.playbackClock.update(1_600L, isPlaying = false)
        service.card.tick()
        ShadowSystemClock.advanceBy(Duration.ofMillis(500))
        service.card.tick()
        assertTrue("The moment between two songs is not a pause", nowBar.isShown)

        ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
        service.card.tick()
        assertFalse(nowBar.isShown)
        assertNull(nowBar.session)

        service.playbackClock.update(1_600L, isPlaying = true)
        service.card.tick()
        assertTrue(nowBar.isShown)
        controller.destroy()
    }

    /** Title and text of the notification that the system reads. */
    private fun posted(service: FloatingLyricsService): Pair<String?, String?> {
        val manager = service.getSystemService(NotificationManager::class.java)
        val extras = shadowOf(manager).getNotification(LyricsNowBar.NOTIFICATION_ID)?.extras
        return extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString() to
            extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
    }

    private fun LyricsCardView.windowHeight() = (layoutParams as WindowManager.LayoutParams).height

    private fun media() = CurrentMediaInfo(
        sourcePackage = "player",
        title = "Song",
        artist = "Singer",
        album = "",
        durationMs = 60_000L,
        isPlaying = false,
        positionMs = 1_500L,
    )

    private fun lyrics() = LyricsProviderResult(
        providerId = "local",
        providerName = "Local",
        lineLrc = "[00:01.00]hello / hola",
        wordByWordLines = listOf(
            WordByWordLine(1_000L, 3_000L, "hello", listOf(WordByWordSegment("hel", 1_000L, 2_000L), WordByWordSegment("lo", 2_000L, 3_000L))),
        ),
    )
}
