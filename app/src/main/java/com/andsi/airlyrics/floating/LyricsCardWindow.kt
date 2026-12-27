package com.andsi.airlyrics.floating

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import com.andsi.airlyrics.settings.store.FloatingLyricsStyleStore
import kotlin.math.roundToInt

/** Overlay window of the lyrics card, right below the status bar. */
internal class LyricsCardWindow(
    private val context: Context,
    private val host: LyricsCardHost,
) {
    private val windowContext = if (Build.VERSION.SDK_INT >= 30) {
        val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        context.createDisplayContext(manager.defaultDisplay)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else context
    private val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var params: WindowManager.LayoutParams? = null
    private var contentHeight = 0

    var view: LyricsCardView? = null
        private set
    val isShown: Boolean get() = view != null

    /** Cover shown behind the lyrics. It survives while the overlay is hidden. */
    var artwork: LyricsCardArtwork? = null
        set(value) {
            field = value
            view?.artwork = value
        }

    fun show(): Boolean {
        if (view != null) return true
        contentHeight = 0
        val card = LyricsCardView(windowContext, host, onWindowHeight = ::resize)
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            0,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            title = "AirLyrics card"
            if (Build.VERSION.SDK_INT >= 30) isFitInsetsIgnoringVisibility = true
        }
        return runCatching {
            place(layoutParams)
            applyBehavior(layoutParams)
            card.artwork = artwork
            if (Build.VERSION.SDK_INT >= 30) {
                card.setOnApplyWindowInsetsListener { target, insets ->
                    // Games and videos hide the status bar; the card stays out of their way.
                    (target as LyricsCardView).obstructed = !insets.isVisible(WindowInsets.Type.statusBars())
                    insets
                }
            }
            windowManager.addView(card, layoutParams)
            view = card
            params = layoutParams
            FloatingWindowRuntimeState.attachOverlay(card)
            card.requestApplyInsets()
            card.tick()
            true
        }.getOrElse {
            Log.w(TAG, "Unable to show the lyrics card", it)
            false
        }
    }

    fun hide(): Boolean {
        val card = view ?: return true
        FloatingWindowRuntimeState.detachOverlay(card)
        view = null
        params = null
        return runCatching { windowManager.removeView(card) }.isSuccess
    }

    fun tick() {
        view?.tick()
    }

    /** The system can leave an overlay with stale bounds and insets after the lock screen, so start afresh. */
    fun restart() {
        if (view == null) return
        hide()
        show()
    }

    /** A missed inset change would leave the card hidden for good, so ask the system again now and then. */
    fun recheckObstruction() {
        val card = view ?: return
        if (!card.obstructed || Build.VERSION.SDK_INT < 30) return
        val insets = windowManager.currentWindowMetrics.windowInsets
        if (insets.isVisible(WindowInsets.Type.statusBars())) card.obstructed = false
    }

    fun onConfigurationChanged() = update { place(it) }

    fun updateBehavior(): Boolean = update { applyBehavior(it) }

    private fun resize(height: Int) {
        contentHeight = height
        update {
            it.height = height.coerceAtLeast(1)
            applyBehavior(it)
        }
    }

    private fun update(change: (WindowManager.LayoutParams) -> Unit): Boolean {
        val card = view ?: return true
        val layoutParams = params ?: return true
        return runCatching {
            change(layoutParams)
            windowManager.updateViewLayout(card, layoutParams)
            true
        }.getOrElse {
            Log.w(TAG, "Unable to update the lyrics card", it)
            false
        }
    }

    private fun place(layoutParams: WindowManager.LayoutParams) {
        val margin = dp(SIDE_MARGIN_DP)
        val areaWidth: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val metrics = windowManager.currentWindowMetrics
            val area = FloatingWindowArea.fromInsets(metrics.bounds.width(), metrics.bounds.height(), metrics.windowInsets)
            layoutParams.fitInsetsTypes = area.fitInsetsTypes
            layoutParams.y = area.topOffset + dp(TOP_MARGIN_DP)
            areaWidth = area.width
        } else {
            layoutParams.y = dp(TOP_MARGIN_DP)
            areaWidth = windowContext.resources.displayMetrics.widthPixels
        }
        layoutParams.width = (areaWidth - 2 * margin).coerceIn(1, dp(MAX_WIDTH_DP))
    }

    private fun applyBehavior(layoutParams: WindowManager.LayoutParams) {
        val clickThrough = FloatingLyricsStyleStore.isClickThrough(context)
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (clickThrough || contentHeight == 0) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        layoutParams.flags = flags
        // Android blocks touches that would go through an overlay more opaque than this.
        layoutParams.alpha = if (clickThrough) CLICK_THROUGH_ALPHA else 1f
    }

    private fun dp(value: Int): Int = (value * windowContext.resources.displayMetrics.density).roundToInt()

    private companion object {
        const val TAG = "LyricsCardWindow"
        const val SIDE_MARGIN_DP = 12
        const val TOP_MARGIN_DP = 6
        const val MAX_WIDTH_DP = 440
        const val CLICK_THROUGH_ALPHA = .8f
    }
}
