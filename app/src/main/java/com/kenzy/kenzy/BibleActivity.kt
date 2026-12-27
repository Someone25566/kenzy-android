package com.kenzy.kenzy

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Bible: four languages, book list with search, chapter grid, reading screen. */
class BibleActivity : AppCompatActivity() {

    private enum class Mode { BOOKS, CHAPTERS, VERSES }

    private lateinit var root: LinearLayout
    private var mode = Mode.BOOKS
    private var lang = Lang.AR
    private var testament = "OT"
    private var book: BibleBook? = null
    private var chapter = 0
    private var fontSize = 17f
    private var query = ""
    private var pageFrom = 0
    private val hl = mutableMapOf<Int, String>()
    private val verseRows = mutableMapOf<Int, LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Lang.get(this)
        window.statusBarColor = Theme.pal(this).card
        window.decorView.layoutDirection =
            if (Lang.rtl(lang)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        setContentView(root)
        render()
    }

    private fun render() {
        when (mode) {
            Mode.BOOKS -> renderBooks()
            Mode.CHAPTERS -> renderChapters()
            Mode.VERSES -> renderVerses()
        }
    }

    // ── book list ────────────────────────────────────────────────────
    private fun renderBooks() {
        val ctx = this
        val p = Theme.pal(ctx)
        root.removeAllViews()
        root.setBackgroundColor(p.bg)
        root.addView(Ui.topBar(ctx, p, Lang.t(ctx, "bible"), { finish() }))

        // language pills
        val pills = LinearLayout(ctx)
        pills.orientation = LinearLayout.HORIZONTAL
        pills.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 10), Ui.dp(ctx, 12), Ui.dp(ctx, 6))
        Lang.ALL.forEach { code ->
            val pill = Ui.pill(ctx, Lang.native[code] ?: code, p.text2, code == lang, p.primary) {
                lang = code
                Lang.set(ctx, code)
                window.decorView.layoutDirection =
                    if (Lang.rtl(code)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                renderBooks()
                Anim.fade(root)
            }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(Ui.dp(ctx, 3), 0, Ui.dp(ctx, 3), 0)
            pills.addView(pill, lp)
        }
        root.addView(pills)

        // search
        val search = EditText(ctx)
        search.hint = Lang.t(ctx, "search")
        search.setTextSize(14f)
        search.setTextColor(p.text)
        search.setHintTextColor(p.muted)
        search.setSingleLine(true)
        search.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 10), Ui.dp(ctx, 14), Ui.dp(ctx, 10))
        search.background = Ui.round(ctx, 14, p.card, 1, p.border)
        search.setText(query)
        search.setSelection(query.length)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString() ?: ""
                fillBooks()
            }
        })
        val slp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slp.setMargins(Ui.dp(ctx, 14), Ui.dp(ctx, 6), Ui.dp(ctx, 14), Ui.dp(ctx, 6))
        root.addView(search, slp)

        // testament switch
        val tabs = LinearLayout(ctx)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 6), Ui.dp(ctx, 14), Ui.dp(ctx, 6))
        tabs.addView(tab(Lang.t(ctx, "ot"), testament == "OT") { testament = "OT"; renderBooks(); Anim.fade(root) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(tab(Lang.t(ctx, "nt"), testament == "NT") { testament = "NT"; renderBooks(); Anim.fade(root) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(tabs)

        val scroll = ScrollView(ctx)
        val holder = LinearLayout(ctx)
        holder.orientation = LinearLayout.VERTICAL
        holder.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 6), Ui.dp(ctx, 12), Ui.dp(ctx, 24))
        holder.id = View.generateViewId()
        scroll.addView(holder)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        holder.tag = "books"
        bookHolder = holder
        fillBooks()
    }

    private var bookHolder: LinearLayout? = null

    private fun fillBooks() {
        val ctx = this
        val p = Theme.pal(ctx)
        val holder = bookHolder ?: return
        holder.removeAllViews()
        val q = query.trim().lowercase()
        val books = BibleRepo.index(ctx)
            .filter { it.testament == testament }
            .filter { q.isEmpty() || it.name(lang).lowercase().contains(q) || it.en.lowercase().contains(q) }
        if (books.isEmpty()) {
            holder.addView(Ui.text(ctx, "—", 14f, p.muted))
            return
        }
        var row: LinearLayout? = null
        books.forEachIndexed { i, b ->
            if (i % 3 == 0) {
                row = LinearLayout(ctx)
                row!!.orientation = LinearLayout.HORIZONTAL
                holder.addView(row)
            }
            val cell = bookCell(b)
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(Ui.dp(ctx, 4), Ui.dp(ctx, 4), Ui.dp(ctx, 4), Ui.dp(ctx, 4))
            row!!.addView(cell, lp)
        }
    }

    private fun bookCell(b: BibleBook): LinearLayout {
        val ctx = this
        val p = Theme.pal(ctx)
        val cell = LinearLayout(ctx)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER
        cell.background = Ui.round(ctx, 16, p.card, 1, p.border)
        cell.setPadding(Ui.dp(ctx, 6), Ui.dp(ctx, 14), Ui.dp(ctx, 6), Ui.dp(ctx, 14))
        cell.elevation = Ui.dp(ctx, 1).toFloat()
        val name = Ui.text(ctx, b.name(lang), 14f, p.text, true)
        name.gravity = Gravity.CENTER
        val ch = Ui.text(ctx, b.chapters.toString() + " " + Lang.t(ctx, "chapters"), 11f, p.muted)
        ch.gravity = Gravity.CENTER
        cell.addView(name)
        cell.addView(ch)
        cell.setOnClickListener {
            book = b
            mode = Mode.CHAPTERS
            render()
        }
        return cell
    }

    // ── chapters ─────────────────────────────────────────────────────
    private fun renderChapters() {
        val ctx = this
        val p = Theme.pal(ctx)
        val b = book ?: return
        root.removeAllViews()
        root.setBackgroundColor(p.bg)
        root.addView(Ui.topBar(ctx, p, b.name(lang), { mode = Mode.BOOKS; render() }))

        val scroll = ScrollView(ctx)
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 14), Ui.dp(ctx, 14), Ui.dp(ctx, 24))
        col.addView(Ui.text(ctx, Lang.t(ctx, "choose_chapter"), 13f, p.muted, true))
        col.addView(Ui.gap(ctx, 12))

        var row: LinearLayout? = null
        for (i in 0 until b.chapters) {
            if (i % 5 == 0) {
                row = LinearLayout(ctx)
                row!!.orientation = LinearLayout.HORIZONTAL
                col.addView(row)
                col.addView(Ui.gap(ctx, 8))
            }
            val cell = Ui.text(ctx, (i + 1).toString(), 16f, p.primary, true)
            cell.gravity = Gravity.CENTER
            cell.background = Ui.round(ctx, 14, p.primaryLight)
            cell.setPadding(0, Ui.dp(ctx, 14), 0, Ui.dp(ctx, 14))
            cell.setOnClickListener {
                chapter = i
                mode = Mode.VERSES
                render()
            }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), 0)
            row!!.addView(cell, lp)
        }
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    // ── reading ──────────────────────────────────────────────────────
    private fun renderVerses() {
        val ctx = this
        val p = Theme.pal(ctx)
        val b = book ?: return
        root.removeAllViews()
        root.setBackgroundColor(p.bg)

        val actions = listOf(
            Ui.actionButton(ctx, p, "A+") { if (fontSize < 30f) { fontSize += 2f; render() } },
            Ui.actionButton(ctx, p, "A-") { if (fontSize > 13f) { fontSize -= 2f; render() } }
        )
        root.addView(Ui.topBar(ctx, p, b.name(lang) + " " + (chapter + 1), { mode = Mode.CHAPTERS; render() }, actions))

        val meta = Ui.text(ctx, BibleRepo.translationName(lang), 11f, p.muted)
        meta.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 8), Ui.dp(ctx, 18), 0)
        root.addView(meta)
        val hint = Ui.text(ctx, Lang.t(ctx, "highlight_hint"), 10f, p.muted)
        hint.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 2), Ui.dp(ctx, 18), 0)
        root.addView(hint)

        val scroll = ScrollView(ctx)
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 10), Ui.dp(ctx, 18), Ui.dp(ctx, 20))

        val verses = try { BibleRepo.verses(ctx, lang, b.index, chapter) } catch (e: Exception) { emptyList<String>() }
        if (verses.isEmpty()) {
            col.addView(Ui.text(ctx, Lang.t(ctx, "not_bundled"), 14f, p.muted))
        }
        hl.clear()
        hl.putAll(HighlightStore.load(ctx, lang, b.index, chapter))
        verseRows.clear()
        verses.forEachIndexed { i, verse ->
            val n = i + 1
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, Ui.dp(ctx, 5), 0, Ui.dp(ctx, 5))
            row.tag = "verse:$n"
            val num = Ui.text(ctx, n.toString(), 12f, p.primary, true)
            num.minWidth = Ui.dp(ctx, 26)
            num.setPadding(0, Ui.dp(ctx, 4), Ui.dp(ctx, 8), 0)
            row.addView(num)
            val t = Ui.text(ctx, verse, fontSize, p.text)
            t.setLineSpacing(Ui.dp(ctx, 7).toFloat(), 1.0f)
            row.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.setOnLongClickListener {
                it.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                openHighlightSheet(n)
                true
            }
            verseRows[n] = row
            col.addView(row)
        }
        verseRows.keys.forEach { paintVerse(it) }
        scroll.addView(col)

        val pager = SwipePager(ctx)
        pager.onNext = { if (chapter < b.chapters - 1) { chapter += 1; pageFrom = 1; render() } }
        pager.onPrev = { if (chapter > 0) { chapter -= 1; pageFrom = -1; render() } }
        pager.setPage(scroll, pageFrom)
        pageFrom = 0
        root.addView(pager, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val nav = LinearLayout(ctx)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.layoutDirection = if (Lang.rtl(Lang.get(this))) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        nav.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 8), Ui.dp(ctx, 12), Ui.dp(ctx, 14))
        nav.setBackgroundColor(p.card)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), 0)
        nav.addView(navButton(Lang.t(ctx, "prev"), chapter > 0) { chapter -= 1; pageFrom = -1; render() }, lp)
        nav.addView(navButton(Lang.t(ctx, "next"), chapter < b.chapters - 1) { chapter += 1; pageFrom = 1; render() },
            LinearLayout.LayoutParams(lp))
        root.addView(nav)
    }

    /** Long press on a verse: pick a colour, change it, or take it off. */
    private fun openHighlightSheet(n: Int) {
        val ctx = this
        val b = book ?: return
        HighlightSheet.show(
            this,
            Lang.t(ctx, "verse") + " " + n,
            hl[n],
            { color ->
                hl[n] = color
                HighlightStore.set(this, lang, b.index, chapter, n, color)
                paintVerse(n)
            },
            {
                hl.remove(n)
                HighlightStore.remove(this, lang, b.index, chapter, n)
                paintVerse(n)
            }
        )
    }

    /** One verse's wash, repainted in place so the page does not jump. */
    private fun paintVerse(n: Int) {
        val ctx = this
        val p = Theme.pal(ctx)
        val row = verseRows[n] ?: return
        val c = hl[n]
        if (c == null) {
            row.background = null
            row.setPadding(0, Ui.dp(ctx, 5), 0, Ui.dp(ctx, 5))
            return
        }
        val color = try { android.graphics.Color.parseColor(c) } catch (e: Exception) { return }
        row.background = Ui.round(
            ctx, 12,
            HighlightStore.wash(p.bg, color, if (p.isDark) 0.26f else 0.34f)
        )
        row.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 5), Ui.dp(ctx, 8), Ui.dp(ctx, 5))
    }

    private fun navButton(label: String, enabled: Boolean, onClick: () -> Unit): TextView {
        val ctx = this
        val p = Theme.pal(ctx)
        val t = Ui.text(ctx, label, 14f, if (enabled) 0xFFFFFFFF.toInt() else p.muted, true)
        t.gravity = Gravity.CENTER
        t.setPadding(0, Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12))
        t.background = Ui.round(ctx, 14, if (enabled) p.primary else p.border)
        if (enabled) t.setOnClickListener { onClick() }
        return t
    }

    private fun tab(label: String, active: Boolean, onClick: () -> Unit): TextView {
        val ctx = this
        val p = Theme.pal(ctx)
        val t = Ui.text(ctx, label, 14f, if (active) 0xFFFFFFFF.toInt() else p.text2, true)
        t.gravity = Gravity.CENTER
        t.setPadding(0, Ui.dp(ctx, 10), 0, Ui.dp(ctx, 10))
        t.background = Ui.round(ctx, 12, if (active) p.primary else p.card)
        t.setOnClickListener { onClick() }
        return t
    }

    override fun onBackPressed() {
        when (mode) {
            Mode.VERSES -> { mode = Mode.CHAPTERS; render() }
            Mode.CHAPTERS -> { mode = Mode.BOOKS; render() }
            else -> super.onBackPressed()
        }
    }
}
