package com.andsi.airlyrics.ui.pages.floating

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.children
import com.andsi.airlyrics.R
import com.andsi.airlyrics.app.MainActivity
import com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore
import com.andsi.airlyrics.ui.model.MainUiHost
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w411dp-h891dp-xhdpi")
class LyricsCardPageTest {
    @Test
    fun cardPage_showsThePreview_andItsSwitchesChangeTheCard() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("floating_lyrics_style", Context.MODE_PRIVATE).edit().clear().commit()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val host: MainUiHost = activity.graph.uiHost
        val page = createFloatingPage(host)
        activity.setContentView(page)
        repeat(20) { ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS) }

        val width = activity.resources.displayMetrics.widthPixels
        repeat(2) {
            page.measure(exactly(width), exactly(HEIGHT))
            page.layout(0, 0, width, HEIGHT)
            ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
        }
        val picture = Bitmap.createBitmap(width, HEIGHT, Bitmap.Config.ARGB_8888)
        repeat(12) {
            page.draw(Canvas(picture))
            ShadowLooper.idleMainLooper(120, TimeUnit.MILLISECONDS)
        }
        page.draw(Canvas(picture))
        File("build/card-shots").apply { mkdirs() }.resolve("pagina.png").outputStream()
            .use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val texts = descendants(page).filterIsInstance<TextView>().map { it.text.toString() }.toList()
        assertTrue(activity.getString(R.string.ui_card_glow) in texts)
        assertFalse("The settings of the old style stay out", activity.getString(R.string.ui_shadow_stroke) in texts)

        val glow = descendants(page).filterIsInstance<SwitchCompat>()
            .single { it.text.toString() == activity.getString(R.string.ui_card_glow) }
        glow.performClick()
        assertFalse(FloatingLyricsStyleStore.getLyricsCardSettings(activity).glow)
    }

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) view.children.forEach { yieldAll(descendants(it)) }
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private companion object {
        const val HEIGHT = 4_600
    }
}
