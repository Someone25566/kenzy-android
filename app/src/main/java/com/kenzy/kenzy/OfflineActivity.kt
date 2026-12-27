package com.kenzy.kenzy

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * What he sees with the network off: the two things that never need it.
 *
 * This screen is the fallback, so it has to look finished rather than empty:
 * a status line that says plainly what is going on, a section that holds the
 * two offline features as full cards, one quiet row for the site, and one
 * clear action at the bottom.
 */
class OfflineActivity : AppCompatActivity() {

    private var watcher: OfflineWatcher? = null
    private lateinit var statusChip: TextView
    private lateinit var statusTitle: TextView
    private lateinit var statusNote: TextView
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Theme.pal(this).card
        window.decorView.layoutDirection =
            if (Lang.rtl(Lang.get(this))) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        setContentView(root)
        render()

        watcher = OfflineWatcher(this)
        watcher?.onChange = { online ->
            setStatus(online)
            if (!online) watcher?.ask { retrySite() }
        }
        watcher?.start()
    }

    private fun render() {
        val ctx = this
        val p = Theme.pal(ctx)
        val lang = Lang.get(ctx)
        root.removeAllViews()
        root.setBackgroundColor(p.bg)

        val actions = listOf(
            Ui.actionButton(ctx, p, Lang.native[lang] ?: "العربية") { pickLanguage() }
        )
        root.addView(Ui.topBar(ctx, p, Lang.t(ctx, "offline"), { finish() }, actions))

        val scroll = ScrollView(ctx)
        scroll.isFillViewport = true
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 16), Ui.dp(ctx, 18), Ui.dp(ctx, 30))

        // ── status hero ──────────────────────────────────────────────
        val hero = LinearLayout(ctx)
        hero.orientation = LinearLayout.VERTICAL
        hero.background = Ui.gradient(
            ctx,
            if (p.isDark) p.primaryLight else 0xFFEDF1FF.toInt(),
            p.card, 22
        )
        hero.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 18), Ui.dp(ctx, 18), Ui.dp(ctx, 18))
        hero.elevation = Ui.dp(ctx, 1).toFloat()

        val chipRow = LinearLayout(ctx)
        chipRow.orientation = LinearLayout.HORIZONTAL
        chipRow.gravity = Gravity.CENTER_VERTICAL
        statusChip = Ui.text(ctx, "", 11f, p.muted, true)
        statusChip.setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 4), Ui.dp(ctx, 10), Ui.dp(ctx, 4))
        chipRow.addView(statusChip)
        hero.addView(chipRow)

        hero.addView(Ui.gap(ctx, 12))
        statusTitle = Ui.text(ctx, Lang.t(ctx, "offline_hub_title"), 19f, p.text, true)
        hero.addView(statusTitle)
        hero.addView(Ui.gap(ctx, 6))
        statusNote = Ui.text(ctx, Lang.t(ctx, "offline_hub_note"), 12.5f, p.text2)
        statusNote.setLineSpacing(Ui.dp(ctx, 5).toFloat(), 1.0f)
        hero.addView(statusNote)
        col.addView(hero)

        // ── what still works ────────────────────────────────────────
        col.addView(Ui.gap(ctx, 22))
        val label = Ui.text(ctx, Lang.t(ctx, "available_offline"), 11f, p.muted, true)
        label.letterSpacing = 0.08f
        label.setPadding(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), Ui.dp(ctx, 10))
        col.addView(label)

        // The Agpeya is 750 KB of JSON: it is parsed after the first frame, not
        // in front of it, so the screen appears immediately.
        val agpeyaSub = TextView(ctx)
        agpeyaSub.text = "…"
        agpeyaSub.setTextSize(12.5f)
        agpeyaSub.setTextColor(p.muted)
        val agpeyaCard = featureCard(
            "أ", p.primaryLight, p.primary,
            Lang.t(ctx, "agpeya"), ""
        ) { startActivity(Intent(ctx, AgpeyaActivity::class.java)) }
        agpeyaCard.second.addView(agpeyaSub)
        Thread {
            val count = try { AgpeyaRepo.load(ctx).size } catch (e: Exception) { 0 }
            runOnUiThread {
                agpeyaSub.text = if (count > 0) "$count " + Lang.t(ctx, "hours") + " · " + Lang.t(ctx, "agpeya_sub")
                else Lang.t(ctx, "not_bundled")
            }
        }.start()
        col.addView(agpeyaCard.first)
        col.addView(Ui.gap(ctx, 12))

        val bibleCard = featureCard(
            "ك", p.primaryLight, if (p.isDark) 0xFFC9B3FF.toInt() else p.accent,
            Lang.t(ctx, "bible"), Lang.t(ctx, "bible_sub")
        ) { startActivity(Intent(ctx, BibleActivity::class.java)) }
        col.addView(bibleCard.first)

        // ── the site, quietly ───────────────────────────────────────
        col.addView(Ui.gap(ctx, 20))
        val siteRow = Ui.row(ctx, p, 16)
        siteRow.addView(Ui.badge(ctx, "و", if (p.isDark) 0xFF14261A.toInt() else 0xFFE8F7EE.toInt(), p.success, 40))
        val siteCol = LinearLayout(ctx)
        siteCol.orientation = LinearLayout.VERTICAL
        siteCol.setPadding(Ui.dp(ctx, 12), 0, 0, 0)
        siteCol.addView(Ui.text(ctx, Lang.t(ctx, "site"), 15f, p.text, true))
        siteCol.addView(Ui.text(ctx, Lang.t(ctx, "site_needs_net"), 11.5f, p.muted))
        siteRow.addView(siteCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        siteRow.addView(Ui.chevron(ctx, !Lang.rtl(lang), p.muted))
        siteRow.setOnClickListener { retrySite() }
        col.addView(siteRow)

        // ── one tip, so the page does not end in empty space ───────
        col.addView(Ui.gap(ctx, 18))
        val tip = LinearLayout(ctx)
        tip.orientation = LinearLayout.VERTICAL
        tip.background = Ui.round(
            ctx, 18,
            if (p.isDark) p.primaryLight else 0xFFF1F4FF.toInt(), 1, p.border
        )
        tip.setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 14), Ui.dp(ctx, 16), Ui.dp(ctx, 14))
        tip.addView(Ui.text(ctx, Lang.t(ctx, "highlight"), 13f, p.text, true))
        tip.addView(Ui.gap(ctx, 4))
        val tipBody = Ui.text(ctx, Lang.t(ctx, "highlight_hint"), 12f, p.text2)
        tipBody.setLineSpacing(Ui.dp(ctx, 5).toFloat(), 1.0f)
        tip.addView(tipBody)
        col.addView(tip)

        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ── one clear action, pinned where the thumb is ──────────────
        val bottom = LinearLayout(ctx)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.setBackgroundColor(p.card)
        bottom.elevation = Ui.dp(ctx, 8).toFloat()
        bottom.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 12), Ui.dp(ctx, 18), Ui.dp(ctx, 14))

        val retry = Ui.text(ctx, Lang.t(ctx, "try_again"), 15f, 0xFFFFFFFF.toInt(), true)
        retry.gravity = Gravity.CENTER
        retry.setPadding(0, Ui.dp(ctx, 15), 0, Ui.dp(ctx, 15))
        retry.background = Ui.round(ctx, 16, p.primary)
        retry.setOnClickListener { retrySite() }
        Anim.press(retry)
        bottom.addView(retry, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val foot = Ui.text(ctx, Lang.t(ctx, "builtin"), 11f, p.muted)
        foot.gravity = Gravity.CENTER
        foot.setPadding(0, Ui.dp(ctx, 10), 0, 0)
        bottom.addView(foot)
        root.addView(bottom)

        Anim.stagger(listOf(hero, agpeyaCard.first, bibleCard.first, siteRow))
        setStatus(watcher?.isOnline() == true)
    }

    /** A full-width feature card: badge, title, subtitle, chevron. */
    private fun featureCard(
        letter: String,
        badgeBg: Int,
        badgeFg: Int,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ): Pair<LinearLayout, LinearLayout> {
        val ctx = this
        val p = Theme.pal(ctx)
        val card = Ui.row(ctx, p, 18)
        card.addView(Ui.badge(ctx, letter, badgeBg, badgeFg, 52))
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 14), 0, 0, 0)
        col.addView(Ui.text(ctx, title, 17f, p.text, true))
        if (subtitle.isNotBlank()) col.addView(Ui.text(ctx, subtitle, 12.5f, p.muted))
        card.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(Ui.chevron(ctx, !Lang.rtl(Lang.get(ctx)), p.muted))
        card.setOnClickListener { onClick() }
        return card to col
    }

    private fun setStatus(online: Boolean) {
        val p = Theme.pal(this)
        statusChip.text = Lang.t(this, if (online) "online" else "offline")
        statusChip.setTextColor(if (online) p.success else p.danger)
        statusChip.background = Ui.round(
            this, 20,
            if (online) (0x1A000000 or (p.success and 0x00FFFFFF)) else (0x1A000000 or (p.danger and 0x00FFFFFF))
        )
        statusTitle.text = Lang.t(this, if (online) "online" else "offline_hub_title")
        statusNote.text = Lang.t(this, "offline_hub_note")
    }

    private fun pickLanguage() {
        val ctx = this
        val codes = Lang.ALL
        val labels = codes.map { Lang.native[it] ?: it }.toTypedArray()
        AlertDialog.Builder(ctx)
            .setTitle(Lang.t(ctx, "language"))
            .setItems(labels) { _, which ->
                Lang.set(ctx, codes[which])
                window.decorView.layoutDirection =
                    if (Lang.rtl(codes[which])) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                render()
            }
            .show()
    }

    private fun retrySite() {
        if (watcher?.isOnline() != true) {
            android.widget.Toast.makeText(this, Lang.t(this, "offline"), android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val i = Intent(this, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(i)
        finish()
    }

    override fun onDestroy() {
        watcher?.stop()
        super.onDestroy()
    }
}
