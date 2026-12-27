package com.andsi.airlyrics.ui.pages.settings

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.BuildConfig
import com.andsi.airlyrics.R
import com.andsi.airlyrics.app.MainActivity
import com.andsi.airlyrics.ui.theme.airLyricsPalette
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AboutEditionTest {
    @Test
    fun everyLanguageTellsTheSameHistory() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        fun history(language: String) = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) },
        ).loadEditionReleaseNotes()
        val english = history("en")
        val spanish = history("es")
        assertEquals("The newest entry is the version installed", BuildConfig.VERSION_NAME, english.first().version)
        assertEquals(english.map { it.version to it.date }, spanish.map { it.version to it.date })
        assertTrue((english + spanish).all { it.date != null && it.notes.isNotBlank() })
    }

    @Test
    @Config(qualifiers = "es-rES-w400dp-h800dp-night-xhdpi")
    fun thisEditionStandsAboveTheOriginal() {
        Robolectric.buildActivity(MainActivity::class.java).setup().visible().use { controller ->
            val host = controller.get().graph.uiHost
            val page = createAboutSettingsPage(host, animateChildren = false)
            val width = host.dp(400)
            val height = host.dp(800)
            page.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
            )
            page.layout(0, 0, width, height)
            val texts = descendants(page).filterIsInstance<TextView>()
            fun top(view: View) = topInside(page, view)
            fun top(text: String) = top(texts.first { it.text.toString() == text })
            assertTrue(top(host.getString(R.string.app_name)) < top(host.loadEditionReleaseNotes().first().version))
            assertTrue(top(host.loadEditionReleaseNotes().first().version) < top("AirLyrics"))
            // The words around the logo start below the heading, where nothing hides their first letter.
            val letters = texts.filter { it.text.length == 1 }
            assertTrue(letters.isNotEmpty())
            val heading = texts.first { it.text.toString() == host.getString(R.string.ui_about) }
            assertTrue(letters.all { top(it) >= top(heading) + heading.height })
            val original = host.loadBundledReleaseNotes().first().version
            assertTrue(top("AirLyrics") < top(original))
            val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(picture)
            assertTrue("Both versions fit without scrolling", top(original) < host.dp(MAX_TOP_DP))
            canvas.drawColor(host.airLyricsPalette.background)
            page.draw(canvas)
            val directory = File("build/card-shots").apply { mkdirs() }
            File(directory, "acerca-de.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp-night-xhdpi")
    fun everyLanguageFitsAboveTheOriginal() {
        for (language in listOf("en", "es", "ja", "ko", "fr", "de", "it", "ru", "zh-rCN", "zh-rTW")) {
            RuntimeEnvironment.setQualifiers("+$language")
            Robolectric.buildActivity(MainActivity::class.java).setup().visible().use { controller ->
                val host = controller.get().graph.uiHost
                for ((name, page) in listOf(
                    "acerca-de" to createAboutSettingsPage(host, animateChildren = false),
                    "letras" to createLyricsSettingsPage(host),
                )) {
                    val width = host.dp(400)
                    val height = host.dp(800)
                    repeat(2) {
                        page.measure(
                            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
                        )
                        page.layout(0, 0, width, height)
                    }
                    if (name == "acerca-de") {
                        val original = descendants(page).filterIsInstance<TextView>()
                            .first { it.text.toString() == host.loadBundledReleaseNotes().first().version }
                        val logo = descendants(page).filterIsInstance<InteractiveLogoView>().first()
                        val title = descendants(page).filterIsInstance<TextView>()
                            .first { it.text.toString() == host.getString(R.string.ui_about) }
                        assertTrue("The logo is whole in $language", topInside(page, logo) >= topInside(page, title) + title.height)
                        val letters = descendants(page).filterIsInstance<TextView>().filter { it.text.length == 1 }
                        assertTrue("Every letter has room in $language", letters.all { it.height > 0 })
                        assertTrue("Both versions fit in $language", topInside(page, original) < host.dp(MAX_TOP_DP))
                    }
                    val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(picture)
                    canvas.drawColor(host.airLyricsPalette.background)
                    page.draw(canvas)
                    File("build/card-shots").apply { mkdirs() }.resolve("$name-$language.png").outputStream()
                        .use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }

    /** The page is not attached to a window, so its own coordinates are added up. */
    private fun topInside(page: View, start: View): Int =
        generateSequence(start) { it.parent as? View }.takeWhile { it !== page }.sumOf { it.top }

    private fun descendants(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { descendants(view.getChildAt(it)) } else emptyList()

    private companion object {
        const val MAX_TOP_DP = 680
    }
}
