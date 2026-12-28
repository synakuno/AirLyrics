package com.andsi.airlyrics.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.media.MediaSourceStore
import com.andsi.airlyrics.testutil.descendants
import com.andsi.airlyrics.ui.navigation.Page
import com.andsi.airlyrics.ui.navigation.SettingsSubPage
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSettings

@Suppress("UsePropertyAccessSyntax")
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-w400dp-h840dp-night-xhdpi")
class VideoPicturesTest {
    private val out = File("build/video-shots").apply { mkdirs() }

    @Test
    fun shots() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "com.example.reproductor"
        shadowOf(context.packageManager).installPackage(
            PackageInfo().apply {
                packageName = player
                applicationInfo = ApplicationInfo().apply {
                    packageName = player
                    nonLocalizedLabel = "Reproductor"
                }
            },
        )
        val style = context.getSharedPreferences("floating_lyrics_style", Context.MODE_PRIVATE)
        for (allowed in listOf(false, true)) {
            Settings.Secure.putString(
                context.contentResolver, "enabled_notification_listeners",
                if (allowed) "${context.packageName}/com.andsi.airlyrics.media.MediaNotificationListenerService" else "",
            )
            ShadowSettings.setCanDrawOverlays(allowed)
            shoot(if (allowed) "system-on" else "system-off") {
                it.graph.viewModel.selectPage(Page.SETTINGS); it.graph.viewModel.openSettingsSubPage(SettingsSubPage.SYSTEM)
            }
        }
        val session = MediaSession(context, "video")
        val controller = MediaController(context, session.sessionToken)
        shadowOf(controller).setPackageName(player)
        shadowOf(controller).setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "真夜中のオレンジ")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Aoi & Ren")
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, cover())
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 214_000L)
                .build(),
        )
        shadowOf(controller).setPlaybackState(
            PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 22_000L, 1f).build(),
        )
        shadowOf(context.getSystemService(MediaSessionManager::class.java)!!).addController(controller)
        MediaSourceStore.saveSelectedPackage(context, null)
        shoot("media-none") { it.graph.viewModel.selectPage(Page.MEDIA) }
        MediaSourceStore.saveSelectedPackage(context, player)
        shoot("media") { it.graph.viewModel.selectPage(Page.MEDIA) }
        style.edit().clear().commit()
        shoot("floating") { it.graph.viewModel.selectPage(Page.FLOATING) }
        shoot("floating-end", scroll = 1f) { it.graph.viewModel.selectPage(Page.FLOATING) }
        shoot("floating-middle", scroll = .5f) { it.graph.viewModel.selectPage(Page.FLOATING) }
        shoot("settings") { it.graph.viewModel.selectPage(Page.SETTINGS); it.graph.viewModel.openSettingsSubPage(SettingsSubPage.HOME) }
        shoot("lyrics") { it.graph.viewModel.selectPage(Page.SETTINGS); it.graph.viewModel.openSettingsSubPage(SettingsSubPage.LYRICS) }
        shoot("lyrics-end", scroll = 1f) { it.graph.viewModel.selectPage(Page.SETTINGS); it.graph.viewModel.openSettingsSubPage(SettingsSubPage.LYRICS) }
        shoot("about") { it.graph.viewModel.selectPage(Page.SETTINGS); it.graph.viewModel.openSettingsSubPage(SettingsSubPage.ABOUT) }
        for (extra in 1..4) shoot("floating-$extra", wait = 35 + extra * 7) { it.graph.viewModel.selectPage(Page.FLOATING) }
        com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore.setLyricsCardEnabled(context, false)
        shoot("classic") { it.graph.viewModel.selectPage(Page.FLOATING) }
        shoot("classic-2", wait = 50) { it.graph.viewModel.selectPage(Page.FLOATING) }
    }

    private fun settle(times: Int) = repeat(times) {
        ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
        Thread.sleep(15)
    }

    private fun shoot(name: String, scroll: Float = 0f, wait: Int = 35, before: (MainActivity) -> Unit = {}, open: (MainActivity) -> Unit) {
        try {
            Robolectric.buildActivity(MainActivity::class.java).setup().visible().use { holder ->
                val activity = holder.get()
                settle(10)
                before(activity)
                open(activity)
                settle(wait)
                val root = activity.window.decorView
                if (scroll > 0f) {
                    val pane = descendants(root).filter { it.isShown && it is ViewGroup && it.canScrollVertically(1) }
                        .maxBy { it.width * it.height }
                    val range = (pane as ViewGroup).getChildAt(0).height - pane.height
                    pane.scrollTo(0, (range * scroll).toInt())
                    settle(8)
                }
                val picture = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                repeat(12) {
                    root.draw(Canvas(picture))
                    ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
                }
                root.draw(Canvas(picture))
                out.resolve("$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                out.resolve("$name.txt").writeText(
                    descendants(root).filterIsInstance<TextView>().filter { it.isShown }.joinToString("\n") {
                        val at = IntArray(2)
                        it.getLocationInWindow(at)
                        "${at[0]} ${at[1]} ${it.width} ${it.height} ${it.text.toString().replace('\n', ' ')}"
                    },
                )
                println("SHOT $name ${root.width}x${root.height}")
            }
        } catch (error: Throwable) {
            println("SHOT $name failed: $error ${error.stackTrace.take(4)}")
        }
    }

    private fun cover(): Bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).also {
        val canvas = Canvas(it)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, 512f, Color.rgb(30, 16, 58), Color.rgb(120, 40, 60), Shader.TileMode.CLAMP)
        canvas.drawRect(Rect(0, 0, 512, 512), paint)
        paint.shader = RadialGradient(270f, 250f, 190f, Color.rgb(255, 178, 60), Color.rgb(255, 122, 40), Shader.TileMode.CLAMP)
        canvas.drawCircle(270f, 250f, 130f, paint)
        paint.shader = null
        paint.color = Color.rgb(22, 12, 34)
        for ((index, height) in listOf(120, 190, 90, 230, 150, 110, 200, 130).withIndex()) {
            canvas.drawRect(index * 64f, 512f - height, index * 64f + 58f, 512f, paint)
        }
    }
}
