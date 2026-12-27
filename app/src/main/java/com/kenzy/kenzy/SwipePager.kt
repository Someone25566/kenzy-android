package com.kenzy.kenzy

import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout

/**
 * A light horizontal pager: the page follows the finger and settles with a
 * short animation. Written by hand instead of pulling in a library, because
 * the whole point is to stay fast on a cheap phone.
 *
 * Direction rules, which is where the old version went wrong:
 *  - the page always leaves in the direction the finger was moving;
 *  - the next page always comes in from the opposite side of that exit.
 * Before, the page flew out against the finger and the new page arrived from
 * the same edge it had just left, which reads as running backwards.
 */
class SwipePager(ctx: Context) : FrameLayout(ctx) {

    var onNext: (() -> Unit)? = null
    var onPrev: (() -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var pendingEnter = 0          // -1 from the left, +1 from the right
    private var tracker: VelocityTracker? = null
    private val touchSlop = 8f * resources.displayMetrics.density
    private val threshold: Float get() = width * 0.22f
    private val ease = PathInterpolator(0.2f, 0f, 0f, 1f)

    /**
     * Which way a finished gesture goes: -1 next chapter, 1 previous, 0 stays.
     * Kept pure so the direction can be tested without a touch screen.
     */
    fun decide(dx: Float, width: Int, vx: Float): Int {
        if (width <= 0) return 0
        val past = kotlin.math.abs(dx) > width * 0.22f
        val flung = kotlin.math.abs(vx) > 900f && kotlin.math.abs(dx) > touchSlop * 3
        if (!past && !flung) return 0
        val dir = if (past) (if (dx < 0) -1 else 1) else (if (vx < 0) -1 else 1)
        return dir
    }

    /** Which edge the next page should come from after a tap on التالي. */
    fun enterForNext(): Int = 1
    /** …and after السابق. */
    fun enterForPrev(): Int = -1

    /**
     * Puts a page in place. [enterFrom] is -1 to slide in from the left, 1 from
     * the right, 0 for no movement. A swipe already knows which side it came
     * from, and that wins.
     */
    fun setPage(v: View, enterFrom: Int = 0) {
        removeAllViews()
        addView(v, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val from = if (pendingEnter != 0) pendingEnter else enterFrom
        pendingEnter = 0
        if (from == 0 || width == 0) return
        v.translationX = from * width * 0.34f
        v.alpha = 0.35f
        v.scaleX = 0.988f
        v.scaleY = 0.988f
        v.animate()
            .translationX(0f).alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(240)
            .setInterpolator(ease)
            .start()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y; dragging = false
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { it.addMovement(ev) }
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(ev)
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (!dragging && kotlin.math.abs(dx) > touchSlop &&
                    kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.4f
                ) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        tracker?.addMovement(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val dx = ev.x - downX
                    val child = getChildAt(0) ?: return true
                    // follow the finger almost exactly; a touch of resistance
                    // past the edge keeps the page from flying off
                    val travel = if (kotlin.math.abs(dx) <= width * 0.7f) dx
                    else {
                        val edge = width * 0.7f * (if (dx < 0) -1 else 1)
                        edge + (dx - edge) * 0.35f
                    }
                    child.translationX = travel
                    val p = (kotlin.math.abs(travel) / width).coerceIn(0f, 1f)
                    child.alpha = 1f - 0.45f * p
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val child = getChildAt(0)
                val dx = ev.x - downX
                val vx = tracker?.let {
                    it.computeCurrentVelocity(1000)
                    it.xVelocity
                } ?: 0f
                if (child == null) { dragging = false; return true }
                val dir = decide(dx, width, vx)
                if (dragging && dir != 0) {
                    // the page leaves in the direction of the finger, and the
                    // next one arrives from the opposite edge
                    pendingEnter = -dir
                    val progress = (kotlin.math.abs(dx) / width).coerceIn(0f, 1f)
                    child.animate()
                        .translationX(dir * width.toFloat())
                        .alpha(0.3f)
                        .setDuration((130 + 110 * (1f - progress)).toLong())
                        .setInterpolator(ease)
                        .withEndAction {
                            if (dir < 0) onNext?.invoke() else onPrev?.invoke()
                        }
                        .start()
                } else {
                    child.animate().translationX(0f).alpha(1f)
                        .setDuration(190)
                        .setInterpolator(ease)
                        .start()
                }
                dragging = false
                tracker?.recycle(); tracker = null
                return true
            }
        }
        return true
    }
}
