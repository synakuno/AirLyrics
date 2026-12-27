package com.andsi.airlyrics.ui.pages.settings

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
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
        assertTrue(english.isNotEmpty())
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
            fun top(start: View): Int {
                // The page is not attached to a window, so its own coordinates are added up.
                var view: View? = start
                var top = 0
                while (view != null && view !== page) {
                    top += view.top
                    view = view.parent as? View
                }
                return top
            }
            fun top(text: String) = top(texts.first { it.text.toString() == text })
            assertTrue(top(host.getString(R.string.app_name)) < top(host.loadEditionReleaseNotes().first().version))
            assertTrue(top(host.loadEditionReleaseNotes().first().version) < top("AirLyrics"))
            // The words around the logo start below the heading, where nothing hides their first letter.
            val letters = texts.filter { it.text.length == 1 }
            assertTrue(letters.isNotEmpty())
            val heading = texts.first { it.text.toString() == host.getString(R.string.ui_about) }
            assertTrue(letters.all { top(it) >= top(heading) + heading.height })
            assertTrue(top("AirLyrics") < top(host.getAppVersionName()))
            val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(picture)
            assertTrue("Both versions fit without scrolling", top(host.getAppVersionName()) < host.dp(680))
            canvas.drawColor(host.airLyricsPalette.background)
            page.draw(canvas)
            val directory = File("build/card-shots").apply { mkdirs() }
            File(directory, "acerca-de.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun descendants(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { descendants(view.getChildAt(it)) } else emptyList()
}
