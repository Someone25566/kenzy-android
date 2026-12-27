package com.kenzy.kenzy

import android.app.Activity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator

/**
 * Small, quick animations. Everything here uses the same two easings and two
 * durations so the app moves as one thing instead of a pile of effects, and
 * everything is short enough to feel instant on a cheap phone.
 */
object Anim {

    const val FAST = 130L
    const val NORMAL = 220L
    const val SLOW = 260L

    /** The standard "leaves fast, lands soft" curve. */
    val EASE = PathInterpolator(0.2f, 0f, 0f, 1f)

    /** A softer landing for things that arrive from off-screen. */
    val EASE_OUT = DecelerateInterpolator(1.6f)

    /** Fade + rise for a screen's content when it appears. */
    fun enter(v: View) {
        v.alpha = 0f
        v.translationY = 10f * v.resources.displayMetrics.density
        v.scaleX = 0.994f
        v.scaleY = 0.994f
        v.animate()
            .alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(NORMAL)
            .setInterpolator(EASE)
            .start()
    }

    /** Fade a view in place, for tab and language switches. */
    fun fade(v: View) {
        v.animate().cancel()
        v.alpha = 0.3f
        v.animate().alpha(1f).setDuration(FAST).setInterpolator(EASE).start()
    }

    /** Press feedback: a small, quick shrink and spring back. */
    fun press(v: View) {
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    view.animate().scaleX(0.965f).scaleY(0.965f)
                        .setDuration(90).setInterpolator(EASE).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    view.animate().scaleX(1f).scaleY(1f)
                        .setDuration(150).setInterpolator(EASE_OUT).start()
            }
            false
        }
    }

    /** Staggered entrance for a column of cards: each one a beat after the last. */
    fun stagger(views: List<View>, step: Long = 45L) {
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = 12f * v.resources.displayMetrics.density
            v.animate().alpha(1f).translationY(0f)
                .setStartDelay(i * step)
                .setDuration(NORMAL)
                .setInterpolator(EASE)
                .start()
        }
    }

    fun push(activity: Activity) {
        activity.overridePendingTransition(R.anim.kenzy_in, R.anim.kenzy_hold)
    }

    fun pop(activity: Activity) {
        activity.overridePendingTransition(R.anim.kenzy_hold, R.anim.kenzy_out)
    }
}
