package com.kenzy.kenzy

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The highlight palette: a scrim, and a sheet at the bottom with the eight
 * colours, a remove action when the verse already has one, and a cancel.
 *
 * It is a plain view added over the screen rather than a dialog, so it can
 * animate with the rest of the page and so the screenshot renderer draws the
 * same thing the phone shows.
 */
class HighlightSheet private constructor(ctx: Context) : FrameLayout(ctx) {

    private lateinit var card: LinearLayout

    companion object {
        /** Shows the palette over [activity]. Returns the view so callers can dismiss it. */
        fun show(
            activity: Activity,
            verseLabel: String,
            current: String?,
            onPick: (String) -> Unit,
            onRemove: (() -> Unit)?
        ): HighlightSheet {
            val sheet = HighlightSheet(activity)
            sheet.build(verseLabel, current, onPick, onRemove)
            val host = activity.findViewById<ViewGroup>(android.R.id.content) ?: return sheet
            host.addView(
                sheet,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
            sheet.playIn()
            return sheet
        }
    }

    private fun build(verseLabel: String, current: String?, onPick: (String) -> Unit, onRemove: (() -> Unit)?) {
        val ctx = context
        val p = Theme.pal(ctx)
        val rtl = Lang.rtl(Lang.get(ctx))
        layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        isClickable = true
        tag = "hl-sheet"
        setBackgroundColor(0x73000000)

        setOnClickListener { dismiss() }

        card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.background = topRounded(ctx, 24, p.card)
        card.elevation = Ui.dp(ctx, 18).toFloat()
        card.setPadding(Ui.dp(ctx, 20), Ui.dp(ctx, 10), Ui.dp(ctx, 20), Ui.dp(ctx, 34))
        card.isClickable = true   // taps on the sheet must not dismiss it

        // grabber
        val grab = View(ctx)
        grab.background = Ui.round(ctx, 3, p.border)
        val glp = LinearLayout.LayoutParams(Ui.dp(ctx, 40), Ui.dp(ctx, 4))
        glp.gravity = Gravity.CENTER_HORIZONTAL
        glp.topMargin = Ui.dp(ctx, 2)
        card.addView(grab, glp)

        card.addView(Ui.gap(ctx, 14))

        val title = Ui.text(ctx, Lang.t(ctx, "highlight"), 16f, p.text, true)
        card.addView(title)
        card.addView(Ui.gap(ctx, 2))
        card.addView(Ui.text(ctx, verseLabel, 12f, p.muted))

        card.addView(Ui.gap(ctx, 16))

        // two rows of four swatches
        var row: LinearLayout? = null
        HighlightStore.COLORS.forEachIndexed { i, hex ->
            if (i % 4 == 0) {
                row = LinearLayout(ctx)
                row!!.orientation = LinearLayout.HORIZONTAL
                if (i > 0) card.addView(Ui.gap(ctx, 12))
                card.addView(row)
            }
            val size = Ui.dp(ctx, 44)
            val cell = FrameLayout(ctx)
            val dot = View(ctx)
            val c = Color.parseColor(hex)
            dot.background = swatch(ctx, c, hex == current, p.text)
            dot.contentDescription = hex
            dot.setOnClickListener {
                onPick(hex)
                dismiss()
            }
            Anim.press(dot)
            cell.addView(dot, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
            val lp = LinearLayout.LayoutParams(0, size, 1f)
            lp.setMargins(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), 0)
            row!!.addView(cell, lp)
        }

        card.addView(Ui.gap(ctx, 18))

        if (current != null && onRemove != null) {
            val remove = Ui.text(ctx, Lang.t(ctx, "remove_highlight"), 14f, p.danger, true)
            remove.gravity = Gravity.CENTER
            remove.setPadding(0, Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12))
            remove.background = Ui.round(
                ctx, 14,
                if (p.isDark) 0xFF2A1A1A.toInt() else 0xFFFDECEA.toInt()
            )
            remove.setOnClickListener {
                onRemove()
                dismiss()
            }
            Anim.press(remove)
            card.addView(remove, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            card.addView(Ui.gap(ctx, 8))
        }

        val cancel = Ui.text(ctx, Lang.t(ctx, "cancel"), 14f, p.text2, true)
        cancel.gravity = Gravity.CENTER
        cancel.setPadding(0, Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12))
        cancel.setOnClickListener { dismiss() }
        Anim.press(cancel)
        card.addView(cancel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // a weighted spacer pins the sheet to the bottom of whatever space the
        // window gives us, instead of trusting a bottom margin
        val column = LinearLayout(ctx)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(Ui.dp(ctx, 10), 0, Ui.dp(ctx, 10), Ui.dp(ctx, 14))
        val spacer = View(ctx)
        column.addView(spacer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        column.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(column, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun topRounded(ctx: Context, radiusDp: Int, color: Int): GradientDrawable {
        val r = Ui.dp(ctx, radiusDp).toFloat()
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        d.setColor(color)
        return d
    }

    private fun swatch(ctx: Context, color: Int, selected: Boolean, ring: Int): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.OVAL
        d.setColor(color)
        d.setStroke(Ui.dp(ctx, if (selected) 3 else 1), if (selected) ring else 0x22000000)
        return d
    }

    fun playIn() {
        // the sheet itself is visible from the first frame; only the card lifts
        alpha = 1f
        card.translationY = Ui.dp(context, 28).toFloat()
        card.animate().translationY(0f).setDuration(Anim.NORMAL).setInterpolator(Anim.EASE).start()
    }

    fun dismiss() {
        card.animate().translationY(Ui.dp(context, 40).toFloat())
            .setDuration(150).setInterpolator(Anim.EASE).start()
        animate().alpha(0f).setDuration(150).withEndAction {
            (parent as? ViewGroup)?.removeView(this)
        }.start()
    }
}
