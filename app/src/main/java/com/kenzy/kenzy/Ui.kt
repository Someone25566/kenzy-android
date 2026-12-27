package com.kenzy.kenzy

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A back chevron drawn with the canvas instead of a character.
 *
 * The text glyphs ‹ › are mirrored by Unicode bidi inside Arabic text, so a
 * "›" typed for RTL came out pointing the wrong way. Drawing it removes the
 * question entirely.
 */
class ChevronView(ctx: Context, private val pointRight: Boolean, private val color: Int) : View(ctx) {
    private fun px(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    init {
        layoutParams = LinearLayout.LayoutParams(px(ctx, 34), px(ctx, 34))
        isClickable = false
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = px(context, 2).toFloat()
        paint.strokeCap = android.graphics.Paint.Cap.ROUND
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) * 0.24f
        val dir = if (pointRight) 1f else -1f
        canvas.drawLine(cx - dir * r * 0.7f, cy - r, cx + dir * r * 0.7f, cy, paint)
        canvas.drawLine(cx + dir * r * 0.7f, cy, cx - dir * r * 0.7f, cy + r, paint)
    }
}

/** Small view helpers shared by the native screens. */
object Ui {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun round(ctx: Context, radiusDp: Int, color: Int, strokeDp: Int = 0, strokeColor: Int = 0): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = dp(ctx, radiusDp).toFloat()
        d.setColor(color)
        if (strokeDp > 0) d.setStroke(dp(ctx, strokeDp), strokeColor)
        return d
    }

    fun gradient(ctx: Context, from: Int, to: Int, radiusDp: Int = 20): GradientDrawable {
        val d = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(from, to))
        d.cornerRadius = dp(ctx, radiusDp).toFloat()
        return d
    }

    fun text(ctx: Context, s: CharSequence, sizeSp: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(ctx)
        t.text = s
        t.setTextSize(sizeSp)
        t.setTextColor(color)
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        t.setLineSpacing(dp(ctx, 4).toFloat(), 1.0f)
        return t
    }

    fun card(ctx: Context, p: Theme.Pal, padDp: Int = 16): LinearLayout {
        val c = LinearLayout(ctx)
        c.orientation = LinearLayout.VERTICAL
        c.background = round(ctx, 18, p.card, 1, p.border)
        c.setPadding(dp(ctx, padDp), dp(ctx, padDp), dp(ctx, padDp), dp(ctx, padDp))
        c.elevation = dp(ctx, 1).toFloat()
        return c
    }

    fun row(ctx: Context, p: Theme.Pal, padDp: Int = 16): LinearLayout {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.background = round(ctx, 18, p.card, 1, p.border)
        r.setPadding(dp(ctx, padDp), dp(ctx, 14), dp(ctx, padDp), dp(ctx, 14))
        r.elevation = dp(ctx, 1).toFloat()
        Anim.press(r)
        return r
    }

    fun badge(ctx: Context, letter: String, bg: Int, fg: Int, sizeDp: Int = 44): TextView {
        val t = text(ctx, letter, 18f, fg, true)
        t.includeFontPadding = false
        t.gravity = Gravity.CENTER
        t.background = round(ctx, 14, bg)
        val s = dp(ctx, sizeDp)
        t.layoutParams = LinearLayout.LayoutParams(s, s)
        return t
    }

    fun gap(ctx: Context, dp: Int): View {
        val v = View(ctx)
        v.layoutParams = LinearLayout.LayoutParams(1, Ui.dp(ctx, dp))
        return v
    }

    /** White header bar with a back arrow, a title and optional trailing actions. */
    fun topBar(ctx: Context, p: Theme.Pal, title: String, onBack: (() -> Unit)?, actions: List<View> = emptyList()): LinearLayout {
        val bar = LinearLayout(ctx)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setBackgroundColor(p.card)
        bar.setPadding(dp(ctx, 6), dp(ctx, 12), dp(ctx, 10), dp(ctx, 12))
        bar.elevation = dp(ctx, 2).toFloat()

        if (onBack != null) {
            val holder = LinearLayout(ctx)
            holder.gravity = Gravity.CENTER
            holder.setPadding(dp(ctx, 4), 0, dp(ctx, 4), 0)
            val chevron = ChevronView(ctx, Lang.rtl(Lang.get(ctx)), p.text)
            holder.addView(chevron)
            holder.setOnClickListener { onBack() }
            holder.isClickable = true
            bar.addView(holder)
        }
        val t = text(ctx, title, 17f, p.text, true)
        t.maxLines = 1
        t.ellipsize = TextUtils.TruncateAt.END
        t.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        bar.addView(t)
        actions.forEach { bar.addView(it) }
        return bar
    }

    fun actionButton(ctx: Context, p: Theme.Pal, label: String, onClick: () -> Unit): TextView {
        val b = text(ctx, label, 13f, p.primary, true)
        b.gravity = Gravity.CENTER
        b.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8))
        b.background = round(ctx, 12, p.primaryLight)
        b.setOnClickListener { onClick() }
        return b
    }

    fun pill(ctx: Context, label: String, color: Int, active: Boolean, activeBg: Int, onClick: () -> Unit): TextView {
        val t = text(ctx, label, 13f, if (active) Color.WHITE else color, active)
        t.gravity = Gravity.CENTER
        t.setPadding(dp(ctx, 14), dp(ctx, 9), dp(ctx, 14), dp(ctx, 9))
        Anim.press(t)
        t.background = if (active) round(ctx, 20, activeBg) else round(ctx, 20, color and 0x00FFFFFF or 0x14000000)
        t.setOnClickListener { onClick() }
        return t
    }

    /** Chevron for list rows and cards, pointing the way the language reads. */
    fun chevron(ctx: Context, pointRight: Boolean, color: Int): ChevronView = ChevronView(ctx, pointRight, color)
}
