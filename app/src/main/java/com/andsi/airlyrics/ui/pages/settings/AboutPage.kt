package com.andsi.airlyrics.ui.pages.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.doOnPreDraw
import com.andsi.airlyrics.design.tokens.EntranceMotion
import com.andsi.airlyrics.R
import com.andsi.airlyrics.ui.model.MainUiHost
import com.andsi.airlyrics.ui.components.bigText
import com.andsi.airlyrics.ui.components.enableSoftPressFeedback
import com.andsi.airlyrics.ui.components.playTinyPulse
import com.andsi.airlyrics.ui.components.scroll
import com.andsi.airlyrics.ui.components.smallHint
import com.andsi.airlyrics.ui.theme.colorAccentText
import com.andsi.airlyrics.ui.theme.colorAccentSoft
import com.andsi.airlyrics.ui.theme.colorStroke
import com.andsi.airlyrics.ui.theme.colorSurfaceLight
import com.andsi.airlyrics.ui.theme.colorTextMuted
import com.andsi.airlyrics.ui.theme.colorTextStrong
import com.andsi.airlyrics.design.tokens.AirUiTokens



// Motion Prompt #002 · MIT License (c) 2026 Shohei Ohtaki · https://showheyohtaki.github.io/motion-prompt/#002
// Motion Prompt #005 · MIT License (c) 2026 Shohei Ohtaki · https://showheyohtaki.github.io/motion-prompt/#005
// Motion Prompt #049 · MIT License (c) 2026 Shohei Ohtaki · https://showheyohtaki.github.io/motion-prompt/#049
internal fun createAboutSettingsPage(activity: MainUiHost, animateChildren: Boolean): View = with(activity) {
    val container = com.andsi.airlyrics.ui.components.pageContainer(activity)
    val dragOverlay = MascotDragOverlay(activity)
    val aboutHeader = aboutLogoHeader(dragOverlay)
    container.addView(settingsBackHeader(getString(R.string.ui_about)))
    container.addView(aboutHeader)
    val page = scroll(activity, container, animateChildren = false)
    if (animateChildren) {
        revealAboutContent(page, aboutHeader.getChildAt(1), aboutHeader.getChildAt(2))
    }
    return FrameLayout(activity).apply {
        clipChildren = false
        addView(page, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        addView(dragOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }
}

private fun MainUiHost.revealAboutContent(page: View, title: View, details: View) {
    if (!ValueAnimator.areAnimatorsEnabled()) return
    val titleOffset = dp(8).toFloat()
    val contentOffset = dp(6).toFloat()
    title.clipBounds = Rect()
    title.translationY = titleOffset
    details.alpha = 0f
    details.translationY = contentOffset
    var titleAnimator: ValueAnimator? = null

    fun settle() {
        titleAnimator?.cancel()
        titleAnimator = null
        title.clipBounds = null
        title.translationY = 0f
        details.animate().cancel()
        details.animate().startDelay = 0L
        details.alpha = 1f
        details.translationY = 0f
    }

    page.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = settle()
        },
    )
    page.doOnPreDraw {
        if ((!page.isAttachedToWindow) || (!ValueAnimator.areAnimatorsEnabled()) || (title.height == 0)) {
            settle()
            return@doOnPreDraw
        }
        titleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = 30L
            duration = 180L
            interpolator = EntranceMotion.ease
            addUpdateListener { animation ->
                val progress = animation.animatedValue as Float
                title.clipBounds = Rect(0, 0, title.width, (title.height * progress).toInt())
                title.translationY = titleOffset * (1f - progress)
            }
            addListener(
                object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        title.clipBounds = null
                        title.translationY = 0f
                        titleAnimator = null
                    }
                },
            )
            start()
        }
        details.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(60L)
            .setDuration(165L)
            .setInterpolator(DecelerateInterpolator(1.2f))
            .withEndAction { details.animate().startDelay = 0L }
            .start()
    }
}

private fun MainUiHost.aboutLogoHeader(dragOverlay: MascotDragOverlay): LinearLayout {
    val activity = this
    return LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        params.setMargins(0, 0, 0, dp(AboutTokens.HEADER_BOTTOM_MARGIN_DP))
        layoutParams = params
        setPadding(0, dp(AirUiTokens.Space.Xxs), 0, dp(AirUiTokens.Space.Lg))

        val easterEggOverlay = EasterEggOverlay(activity)

        addView(
            FrameLayout(activity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    // The surprise around the logo needs a tall frame, but the texts can sit closer.
                    bottomMargin = -2 * dp(AboutTokens.HEADER_OVERLAP_DP)
                }
                minimumHeight = dp(AboutTokens.HEADER_MIN_HEIGHT_DP)

                addView(
                    InteractiveLogoView(activity, dragOverlay) {
                        easterEggOverlay.onLogoClicked()
                    }.apply {
                        layoutParams = FrameLayout.LayoutParams(
                            dp(AboutTokens.LOGO_SIZE_DP), dp(AboutTokens.LOGO_SIZE_DP), Gravity.CENTER,
                        ).apply {
                            bottomMargin = 2 * dp(AboutTokens.HEADER_OVERLAP_DP)
                        }
                    },
                )

                addView(
                    easterEggOverlay.apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    },
                )
            },
        )

        addView(
            bigText(activity, getString(R.string.app_name)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(AirUiTokens.Space.Xl), 0, 0)
            },
        )

        addView(
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(AirUiTokens.Space.Sm), 0, 0)
                addView(lyricIslandCredit())
                val project = githubIconButton(activity, EDITION_PROJECT_URL)
                dragOverlay.setGithubTarget(project)
                addView(versionRow(editionVersionEntry(), project))
                addView(
                    View(activity).apply { setBackgroundColor(colorStroke) },
                    LinearLayout.LayoutParams(dp(AboutTokens.DIVIDER_WIDTH_DP), dp(AirUiTokens.Stroke.Hairline)).apply {
                        topMargin = dp(AboutTokens.DIVIDER_MARGIN_DP)
                        bottomMargin = dp(AboutTokens.DIVIDER_MARGIN_DP)
                    },
                )
                addOriginalProject(this)
            },
        )
    }
}

/** The plugin this edition brings to the phone. Touching it opens the plugin on GitHub. */
private fun MainUiHost.lyricIslandCredit(): TextView {
    val credit = SpannableStringBuilder(getString(R.string.ui_edition_lyric_island)).append('\n')
    credit.append(LYRIC_ISLAND_REPOSITORY, ForegroundColorSpan(colorAccentText), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return TextView(this).apply {
        text = credit
        textSize = AirUiTokens.TextSize.BodySmall
        gravity = Gravity.CENTER
        setTextColor(colorTextMuted)
        maxWidth = dp(AboutTokens.CREDIT_MAX_WIDTH_DP)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply { bottomMargin = dp(AirUiTokens.Space.Lg) }
        enableSoftPressFeedback(AirUiTokens.Motion.StrongPressScale)
        setOnClickListener { openUrl("https://github.com/$LYRIC_ISLAND_REPOSITORY") }
    }
}

/** AirLyrics as published by its author, quieter than the edition above it. */
private fun MainUiHost.addOriginalProject(details: LinearLayout) {
    details.addView(
        smallHint(this, getString(R.string.ui_edition_credit)).apply { setPadding(0, 0, 0, 0) },
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
    )
    details.addView(
        TextView(this).apply {
            text = "AirLyrics"
            textSize = AboutTokens.ORIGINAL_NAME_SP
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colorTextStrong)
            setPadding(0, dp(AirUiTokens.Space.Xs), 0, 0)
        },
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
    )
    details.addView(versionRow(aboutVersionEntry(), githubIconButton(this, ORIGINAL_PROJECT_URL)))
}

private fun MainUiHost.versionRow(version: View, project: View): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER
    addView(
        version,
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(AirUiTokens.Space.Xl)
        },
    )
    addView(project)
}

private const val LYRIC_ISLAND_REPOSITORY = "synakuno/lyric-island"
private const val EDITION_PROJECT_URL = "https://github.com/synakuno/AirLyrics"
private const val ORIGINAL_PROJECT_URL = "https://github.com/AirLyrics/AirLyrics"

private fun MainUiHost.githubIconButton(activity: MainUiHost, url: String): View {
    return FrameLayout(activity).apply {
        layoutParams = LinearLayout.LayoutParams(dp(AboutTokens.GITHUB_BUTTON_WIDTH_DP), dp(AboutTokens.GITHUB_BUTTON_HEIGHT_DP))
        background = GradientDrawable().apply {
            cornerRadius = dp(AirUiTokens.Radius.Pill).toFloat()
            setColor(colorSurfaceLight)
            setStroke(dp(AirUiTokens.Stroke.Hairline), colorAccentSoft)
        }
        isClickable = true
        isFocusable = true
        enableSoftPressFeedback(AirUiTokens.Motion.StrongPressScale)
        setOnClickListener {
            playTinyPulse(this)
            openUrl(url)
        }

        addView(
            ImageView(activity).apply {
                setImageResource(R.drawable.ic_air_github)
                setColorFilter(colorAccentText)
                scaleType = ImageView.ScaleType.CENTER
                layoutParams = FrameLayout.LayoutParams(dp(AboutTokens.GITHUB_ICON_SIZE_DP), dp(AboutTokens.GITHUB_ICON_SIZE_DP), Gravity.CENTER)
                contentDescription = "GitHub"
            },
        )
    }
}
