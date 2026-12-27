package com.andsi.airlyrics.floating

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.scale
import com.andsi.airlyrics.media.MediaArtwork

/** The cover as the card needs it: a small blurred copy for the background and one color for the controls. */
internal class LyricsCardArtwork(val cover: Bitmap, val backdrop: Bitmap, val accent: Int) {
    companion object {
        /** Reads and blurs the cover, so call it off the main thread. */
        fun load(context: Context, artwork: MediaArtwork): LyricsCardArtwork? = runCatching {
            when (artwork) {
                is MediaArtwork.BitmapImage -> of(artwork.bitmap)
                is MediaArtwork.UriImage -> context.contentResolver.openInputStream(artwork.uri)
                    ?.use(BitmapFactory::decodeStream)
                    ?.let(::of)
            }
        }.getOrNull()

        fun of(cover: Bitmap): LyricsCardArtwork {
            val readable = if (cover.config == Bitmap.Config.HARDWARE) cover.copy(Bitmap.Config.ARGB_8888, false) else cover
            val small = readable.scale(BACKDROP_SIZE * 4, BACKDROP_SIZE * 4).scale(BACKDROP_SIZE, BACKDROP_SIZE)
            val pixels = IntArray(BACKDROP_SIZE * BACKDROP_SIZE)
            small.getPixels(pixels, 0, BACKDROP_SIZE, 0, 0, BACKDROP_SIZE, BACKDROP_SIZE)
            val accent = accentOf(pixels)
            repeat(BLUR_PASSES) {
                blurRows(pixels)
                transpose(pixels)
                blurRows(pixels)
                transpose(pixels)
            }
            val backdrop = Bitmap.createBitmap(pixels, BACKDROP_SIZE, BACKDROP_SIZE, Bitmap.Config.ARGB_8888)
            return LyricsCardArtwork(readable.fittedTo(COVER_SIZE), backdrop, accent)
        }

        /** Notifications travel to another process, so the cover goes no larger than it is shown. */
        private fun Bitmap.fittedTo(size: Int): Bitmap {
            val largest = maxOf(width, height)
            if (largest <= size) return this
            return scale((width * size / largest).coerceAtLeast(1), (height * size / largest).coerceAtLeast(1))
        }

        /** The most vivid hue of the cover, bright enough to read on the dark card. */
        private fun accentOf(pixels: IntArray): Int {
            val weights = FloatArray(HUE_BUCKETS)
            val saturations = FloatArray(HUE_BUCKETS)
            val hsv = FloatArray(3)
            pixels.forEach { pixel ->
                Color.colorToHSV(pixel, hsv)
                val bucket = (hsv[0] / 360f * HUE_BUCKETS).toInt().coerceIn(0, HUE_BUCKETS - 1)
                val weight = hsv[1] * hsv[1] * hsv[2]
                weights[bucket] += weight
                saturations[bucket] += weight * hsv[1]
            }
            val best = weights.indices.maxBy { weights[it] }
            if (weights[best] < pixels.size * MIN_COLOR_WEIGHT) return Color.rgb(225, 228, 238)
            return Color.HSVToColor(
                floatArrayOf(
                    (best + .5f) * 360f / HUE_BUCKETS,
                    (saturations[best] / weights[best]).coerceIn(.45f, .8f),
                    1f,
                ),
            )
        }

        private fun blurRows(pixels: IntArray) {
            val row = IntArray(BACKDROP_SIZE)
            for (y in 0 until BACKDROP_SIZE) {
                pixels.copyInto(row, 0, y * BACKDROP_SIZE, (y + 1) * BACKDROP_SIZE)
                for (x in 0 until BACKDROP_SIZE) {
                    var red = 0
                    var green = 0
                    var blue = 0
                    for (offset in -BLUR_RADIUS..BLUR_RADIUS) {
                        val pixel = row[(x + offset).coerceIn(0, BACKDROP_SIZE - 1)]
                        red += Color.red(pixel)
                        green += Color.green(pixel)
                        blue += Color.blue(pixel)
                    }
                    val count = BLUR_RADIUS * 2 + 1
                    pixels[y * BACKDROP_SIZE + x] = Color.rgb(red / count, green / count, blue / count)
                }
            }
        }

        private fun transpose(pixels: IntArray) {
            for (y in 0 until BACKDROP_SIZE) {
                for (x in y + 1 until BACKDROP_SIZE) {
                    val first = y * BACKDROP_SIZE + x
                    val second = x * BACKDROP_SIZE + y
                    pixels[first] = pixels[second].also { pixels[second] = pixels[first] }
                }
            }
        }

        private const val COVER_SIZE = 480
        private const val BACKDROP_SIZE = 32
        private const val BLUR_RADIUS = 2
        private const val BLUR_PASSES = 2
        private const val HUE_BUCKETS = 24
        private const val MIN_COLOR_WEIGHT = .004f
    }
}
