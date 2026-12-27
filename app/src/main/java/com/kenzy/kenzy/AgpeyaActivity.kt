package com.kenzy.kenzy

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Agpeya: hour list, then the sections of the hour. All bundled. */
class AgpeyaActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var hours: List<AgpeyaHour>
    private var hourIndex = -1
    private var sectionIndex = 0
    private var fontSize = 18f
    private var lang = Lang.AR
    private var pageFrom = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Lang.get(this)
        window.statusBarColor = Theme.pal(this).card
        window.decorView.layoutDirection =
            if (Lang.rtl(lang)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        hours = AgpeyaRepo.load(this)
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        setContentView(root)
        showList()
    }

    private fun showList() {
        val ctx = this
        val p = Theme.pal(ctx)
        hourIndex = -1
        root.removeAllViews()
        root.setBackgroundColor(p.bg)
        root.addView(Ui.topBar(ctx, p, Lang.t(ctx, "agpeya"), { finish() }))

        val scroll = ScrollView(ctx)
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 14), Ui.dp(ctx, 16), Ui.dp(ctx, 24))

        hours.forEachIndexed { i, h ->
            val card = Ui.row(ctx, p, 16)
            card.addView(Ui.badge(ctx, AgpeyaRepo.title(h, lang).take(1), p.primaryLight, p.primary))
            val inner = LinearLayout(ctx)
            inner.orientation = LinearLayout.VERTICAL
            inner.setPadding(Ui.dp(ctx, 14), 0, 0, 0)
            inner.addView(Ui.text(ctx, AgpeyaRepo.title(h, lang), 16f, p.text, true))
            inner.addView(Ui.text(ctx, h.sections.size.toString() + " " + Lang.t(ctx, "sections"), 12f, p.muted))
            card.addView(inner, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(Ui.chevron(ctx, !Lang.rtl(lang), p.muted))
            card.setOnClickListener {
                hourIndex = i
                sectionIndex = 0
                showSection()
            }
            col.addView(card)
            col.addView(Ui.gap(ctx, 10))
        }
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun showSection() {
        val ctx = this
        val p = Theme.pal(ctx)
        val hour = hours[hourIndex]
        val section = hour.sections.getOrNull(sectionIndex) ?: return
        root.removeAllViews()
        root.setBackgroundColor(p.bg)

        val actions = listOf(
            Ui.actionButton(ctx, p, "A+") { if (fontSize < 30f) { fontSize += 2f; showSection() } },
            Ui.actionButton(ctx, p, "A-") { if (fontSize > 14f) { fontSize -= 2f; showSection() } }
        )
        root.addView(Ui.topBar(ctx, p, AgpeyaRepo.title(section, lang), { showList() }, actions))

        val scroll = ScrollView(ctx)
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 20), Ui.dp(ctx, 16), Ui.dp(ctx, 20), Ui.dp(ctx, 24))
        col.addView(Ui.text(ctx, AgpeyaRepo.title(hour, lang), 12f, p.muted, true))
        col.addView(Ui.gap(ctx, 12))

        val body = Ui.text(ctx, AgpeyaRepo.body(section, lang).ifBlank { "—" }, fontSize, p.text)
        body.setLineSpacing(Ui.dp(ctx, 8).toFloat(), 1.0f)
        col.addView(body)

        col.addView(Ui.gap(ctx, 18))
        val counter = Ui.text(
            ctx,
            Lang.t(ctx, "section") + " " + (sectionIndex + 1) + " " + Lang.t(ctx, "of") + " " + hour.sections.size,
            12f, p.muted
        )
        counter.gravity = Gravity.CENTER
        col.addView(counter)

        scroll.addView(col)

        val pager = SwipePager(ctx)
        pager.onNext = {
            if (sectionIndex < hour.sections.size - 1) { sectionIndex += 1; pageFrom = 1; showSection() }
        }
        pager.onPrev = {
            if (sectionIndex > 0) { sectionIndex -= 1; pageFrom = -1; showSection() }
        }
        pager.setPage(scroll, pageFrom)
        pageFrom = 0
        root.addView(pager, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val bar = LinearLayout(ctx)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.layoutDirection = if (Lang.rtl(Lang.get(this))) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        bar.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12), Ui.dp(ctx, 14))
        bar.setBackgroundColor(p.card)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), 0)
        bar.addView(navButton(Lang.t(ctx, "prev"), sectionIndex > 0) { sectionIndex -= 1; pageFrom = -1; showSection() }, lp)
        bar.addView(
            navButton(
                if (sectionIndex == hour.sections.size - 1) Lang.t(ctx, "done") else Lang.t(ctx, "next"), true
            ) {
                if (sectionIndex < hour.sections.size - 1) { sectionIndex += 1; pageFrom = 1; showSection() } else showList()
            },
            LinearLayout.LayoutParams(lp)
        )
        root.addView(bar)
    }

    private fun navButton(label: String, enabled: Boolean, onClick: () -> Unit): TextView {
        val ctx = this
        val p = Theme.pal(ctx)
        val t = Ui.text(ctx, label, 15f, if (enabled) 0xFFFFFFFF.toInt() else p.muted, true)
        t.gravity = Gravity.CENTER
        t.setPadding(0, Ui.dp(ctx, 13), 0, Ui.dp(ctx, 13))
        t.background = Ui.round(ctx, 14, if (enabled) p.primary else p.border)
        if (enabled) t.setOnClickListener { onClick() }
        return t
    }

    override fun onBackPressed() {
        if (hourIndex >= 0) showList() else super.onBackPressed()
    }
}
