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

/** Overlay window of the lyrics card: below the status bar, or above the Now Bar when [onLockScreen]. */
internal class LyricsCardWindow(
    private val context: Context,
    private val host: LyricsCardHost,
    private val onLockScreen: Boolean = false,
) {
    private val windowContext = if (Build.VERSION.SDK_INT >= 30 && !onLockScreen) {
        val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        context.createDisplayContext(manager.defaultDisplay)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else context
    private val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var params: WindowManager.LayoutParams? = null
    private var contentHeight = 0
    private var isTucked = false
    private var moveOrigin: Pair<Int, Int>? = null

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
        isTucked = false
        val card = LyricsCardView(
            windowContext, host, onWindowHeight = ::resize, onMove = ::move, onTucked = ::tuck, anchorBottom = onLockScreen,
        )
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            1,
            if (onLockScreen) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            0,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = (if (onLockScreen) Gravity.BOTTOM else Gravity.TOP) or Gravity.CENTER_HORIZONTAL
            title = "AirLyrics card"
            if (Build.VERSION.SDK_INT >= 30) isFitInsetsIgnoringVisibility = true
        }
        return runCatching {
            place(layoutParams)
            applyBehavior(layoutParams)
            card.artwork = artwork
            if (Build.VERSION.SDK_INT >= 30 && !onLockScreen) {
                card.setOnApplyWindowInsetsListener { target, insets ->
                    // Games and videos hide the status bar; the card stays out of their way.
                    (target as LyricsCardView).obstructed = !insets.isVisible(WindowInsets.Type.statusBars())
                    insets
                }
            }
            windowManager.addView(card, layoutParams)
            view = card
            params = layoutParams
            if (!onLockScreen) FloatingWindowRuntimeState.attachOverlay(card)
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
        if (view == null || isTucked) return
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

    /** Takes the stored place, which the app can change too. */
    fun refreshPlace() = update { place(it) }

    /** Back to its place below the status bar. */
    fun resetPlace() {
        FloatingLyricsStyleStore.setLyricsCardOffset(context, 0, 0)
        update { place(it) }
    }

    private fun tuck(tucked: Boolean) {
        isTucked = tucked
        update { place(it) }
    }

    private fun move(x: Float, y: Float, done: Boolean) {
        val current = params ?: return
        val origin = moveOrigin ?: (current.x to current.y).also { moveOrigin = it }
        val (width, height) = areaSize()
        val top = topPosition()
        val side = ((width - current.width) / 2).coerceAtLeast(0)
        update {
            it.x = (origin.first + x.roundToInt()).coerceIn(-side, side)
            it.y = (origin.second + y.roundToInt()).coerceIn(top, maxOf(top, height - contentHeight))
        }
        if (!done) return
        moveOrigin = null
        FloatingLyricsStyleStore.setLyricsCardOffset(context, toDp(current.x), toDp(current.y - top))
    }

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

    private fun area(): FloatingWindowArea? {
        if (Build.VERSION.SDK_INT < 30) return null
        val metrics = windowManager.currentWindowMetrics
        return FloatingWindowArea.fromInsets(metrics.bounds.width(), metrics.bounds.height(), metrics.windowInsets)
    }

    private fun areaSize(): Pair<Int, Int> = area()?.let { it.width to it.height }
        ?: windowContext.resources.displayMetrics.let { it.widthPixels to it.heightPixels }

    private fun topPosition(): Int = (area()?.topOffset ?: 0) + dp(TOP_MARGIN_DP)

    private fun place(layoutParams: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= 30) area()?.let { layoutParams.fitInsetsTypes = it.fitInsetsTypes }
        val (width, height) = areaSize()
        layoutParams.width = if (isTucked) dp(LyricsCardView.TAB_WIDTH_DP)
        else (width - 2 * dp(SIDE_MARGIN_DP)).coerceIn(1, dp(MAX_WIDTH_DP))
        if (onLockScreen) {
            layoutParams.y = dp(LOCK_SCREEN_MARGIN_DP)
            return
        }
        val (x, y) = FloatingLyricsStyleStore.getLyricsCardOffset(context)
        val side = ((width - layoutParams.width) / 2).coerceAtLeast(0)
        val top = topPosition()
        layoutParams.x = dp(x).coerceIn(-side, side)
        layoutParams.y = (top + dp(y)).coerceIn(top, maxOf(top, height - contentHeight))
    }

    private fun applyBehavior(layoutParams: WindowManager.LayoutParams) {
        // On the lock screen every touch belongs to the system: unlocking, the Now Bar, the shortcuts.
        val clickThrough = onLockScreen || FloatingLyricsStyleStore.isClickThrough(context)
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (clickThrough || contentHeight == 0) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        layoutParams.flags = flags
        // Android blocks touches that would go through an overlay more opaque than this.
        layoutParams.alpha = if (clickThrough && !onLockScreen) CLICK_THROUGH_ALPHA else 1f
    }

    private fun dp(value: Int): Int = (value * windowContext.resources.displayMetrics.density).roundToInt()

    private fun toDp(pixels: Int): Int = (pixels / windowContext.resources.displayMetrics.density).roundToInt()

    private companion object {
        const val TAG = "LyricsCardWindow"
        const val SIDE_MARGIN_DP = 12
        const val TOP_MARGIN_DP = 6

        /** Leaves room for the Now Bar and the shortcuts at the bottom of the lock screen. */
        const val LOCK_SCREEN_MARGIN_DP = 104
        const val MAX_WIDTH_DP = 440
        const val CLICK_THROUGH_ALPHA = .8f
    }
}
