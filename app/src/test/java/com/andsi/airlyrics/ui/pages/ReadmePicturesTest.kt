package com.andsi.airlyrics.ui.pages

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import com.andsi.airlyrics.app.MainActivity
import com.andsi.airlyrics.ui.pages.floating.createFloatingPage
import com.andsi.airlyrics.ui.pages.settings.createAboutSettingsPage
import com.andsi.airlyrics.ui.pages.settings.createLyricsSettingsPage
import com.andsi.airlyrics.ui.theme.airLyricsPalette
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** Leaves the pictures of the README in build/card-shots. The song in them is made up. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-night-xhdpi")
class ReadmePicturesTest {
    @Test
    fun pagesOfTheReadme() {
        for (language in listOf("en", "es")) {
            RuntimeEnvironment.setQualifiers("+$language")
            RuntimeEnvironment.getApplication().getSharedPreferences("floating_lyrics_style", Context.MODE_PRIVATE)
                .edit().clear().commit()
            for (name in listOf("floating", "lyrics", "about")) {
                Robolectric.buildActivity(MainActivity::class.java).setup().visible().use { controller ->
                    val activity = controller.get()
                    val host = activity.graph.uiHost
                    val page = when (name) {
                        "floating" -> createFloatingPage(host)
                        "lyrics" -> createLyricsSettingsPage(host)
                        else -> createAboutSettingsPage(host, animateChildren = false)
                    }
                    page.setBackgroundColor(host.airLyricsPalette.background)
                    activity.setContentView(page)
                    repeat(30) {
                        ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
                        Thread.sleep(20)
                    }
                    val width = host.dp(WIDTH_DP)
                    val height = host.dp(HEIGHT_DP)
                    repeat(2) {
                        page.measure(exactly(width), exactly(height))
                        page.layout(0, 0, width, height)
                        ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
                    }
                    val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    repeat(12) {
                        page.draw(Canvas(picture))
                        ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
                    }
                    page.draw(Canvas(picture))
                    val file = File("build/card-shots").apply { mkdirs() }.resolve("readme-$name-$language.png")
                    file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    assertTrue(file.length() > 0)
                }
            }
        }
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private companion object {
        const val WIDTH_DP = 400
        const val HEIGHT_DP = 860
    }
}
