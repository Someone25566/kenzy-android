package com.kenzy.kenzy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A wifi arc with a line through it, drawn rather than typed: emoji render
 * differently on every phone and looked out of place in the sheet.
 */
private class WifiOffView(ctx: Context, private val tint: Int) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h * 0.66f
        val r = minOf(w, h) * 0.46f
        paint.strokeWidth = r * 0.17f
        // two arcs opening upward
        val box1 = RectF(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(box1, 205f, 130f, false, paint)
        val r2 = r * 0.58f
        val box2 = RectF(cx - r2, cy - r2, cx + r2, cy + r2)
        canvas.drawArc(box2, 205f, 130f, false, paint)
        // the dot
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy + r * 0.12f, r * 0.13f, paint)
        // the slash
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.16f
        canvas.drawLine(cx - r * 0.95f, cy - r * 1.05f, cx + r * 0.95f, cy + r * 0.55f, paint)
    }
}

/**
 * The "no internet" sheet: an icon, a title, one line of explanation, a note
 * that the offline content still works, and two actions laid out for Arabic
 * (primary first, on the right).
 *
 * Built as a plain view so the dialog and the screenshot renderer draw the
 * same thing.
 */
class OfflineDialogView(
    ctx: Context,
    onRetry: () -> Unit,
    onOffline: () -> Unit
) : FrameLayout(ctx) {

    private val card: LinearLayout

    init {
        val p = Theme.pal(ctx)
        val rtl = Lang.rtl(Lang.get(ctx))
        layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(0x8C000000.toInt())

        card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.background = Ui.round(ctx, 26, p.card)
        card.elevation = Ui.dp(ctx, 16).toFloat()
        val pad = Ui.dp(ctx, 22)
        card.setPadding(pad, Ui.dp(ctx, 26), pad, Ui.dp(ctx, 18))

        // icon in a soft disc
        val iconWrap = FrameLayout(ctx)
        val size = Ui.dp(ctx, 66)
        iconWrap.background = Ui.round(ctx, 33, if (p.isDark) 0xFF23233D.toInt() else 0xFFEEF2FF.toInt())
        val icon = WifiOffView(ctx, if (p.isDark) 0xFFFF8A8A.toInt() else p.danger)
        iconWrap.addView(icon, FrameLayout.LayoutParams(size, size))
        card.addView(iconWrap, LinearLayout.LayoutParams(size, size))

        card.addView(Ui.gap(ctx, 16))

        val title = Ui.text(ctx, Lang.t(ctx, "no_net_title"), 19f, p.text, true)
        title.gravity = Gravity.CENTER
        card.addView(title)

        card.addView(Ui.gap(ctx, 8))

        val msg = Ui.text(ctx, Lang.t(ctx, "no_net_msg"), 13f, p.muted)
        msg.gravity = Gravity.CENTER
        msg.setLineSpacing(Ui.dp(ctx, 5).toFloat(), 1.0f)
        card.addView(msg)

        card.addView(Ui.gap(ctx, 14))

        // what still works, as a quiet chip
        val chip = Ui.text(ctx, Lang.t(ctx, "available_offline") + " · " +
                Lang.t(ctx, "agpeya") + " · " + Lang.t(ctx, "bible"), 11.5f, p.text2, true)
        chip.gravity = Gravity.CENTER
        chip.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 7), Ui.dp(ctx, 14), Ui.dp(ctx, 7))
        chip.background = Ui.round(ctx, 20, if (p.isDark) p.primaryLight else 0xFFEEF2FF.toInt())
        card.addView(chip)

        card.addView(Ui.gap(ctx, 22))

        // continue offline is the calm, primary path
        val primary = TextView(ctx)
        primary.text = Lang.t(ctx, "continue_offline")
        primary.setTextSize(15f)
        primary.setTextColor(Color.WHITE)
        primary.gravity = Gravity.CENTER
        primary.setPadding(0, Ui.dp(ctx, 14), 0, Ui.dp(ctx, 14))
        primary.background = Ui.round(ctx, 16, p.primary)
        primary.setOnClickListener { onOffline() }
        Anim.press(primary)
        card.addView(primary, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        card.addView(Ui.gap(ctx, 8))

        val secondary = TextView(ctx)
        secondary.text = Lang.t(ctx, "try_again")
        secondary.setTextSize(14.5f)
        secondary.setTextColor(p.text2)
        secondary.gravity = Gravity.CENTER
        secondary.setPadding(0, Ui.dp(ctx, 13), 0, Ui.dp(ctx, 13))
        secondary.background = Ui.round(ctx, 16, p.bg)
        secondary.setOnClickListener { onRetry() }
        Anim.press(secondary)
        card.addView(secondary, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val lp = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.gravity = Gravity.CENTER
        lp.leftMargin = Ui.dp(ctx, 26)
        lp.rightMargin = Ui.dp(ctx, 26)
        addView(card, lp)
    }

    /** Fade and lift the card in once the view is attached. */
    fun playEntrance() {
        card.alpha = 0f
        card.translationY = Ui.dp(context, 16).toFloat()
        card.scaleX = 0.96f
        card.scaleY = 0.96f
        card.animate()
            .alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(Anim.NORMAL)
            .setInterpolator(Anim.EASE)
            .start()
    }

    fun cardView(): View = card
}
