package com.kenzy.kenzy

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One section of an Agpeya hour. */
data class AgpeyaSection(val ar: String, val en: String, val textAr: String, val textEn: String)

/** One hour of the Agpeya. */
data class AgpeyaHour(val id: String, val ar: String, val en: String, val sections: List<AgpeyaSection>)

/** Bundled Agpeya, loaded once from assets/agpeya.json. */
object AgpeyaRepo {
    private var hours: List<AgpeyaHour>? = null

    fun load(ctx: Context): List<AgpeyaHour> {
        hours?.let { return it }
        val raw = ctx.assets.open("agpeya.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("hours")
        val out = ArrayList<AgpeyaHour>(arr.length())
        for (i in 0 until arr.length()) {
            val h = arr.getJSONObject(i)
            val secs = h.optJSONArray("sections") ?: JSONArray()
            val list = ArrayList<AgpeyaSection>(secs.length())
            for (j in 0 until secs.length()) {
                val s = secs.getJSONObject(j)
                list.add(
                    AgpeyaSection(
                        s.optString("ar"), s.optString("en"),
                        s.optString("text_ar"), s.optString("text_en")
                    )
                )
            }
            out.add(AgpeyaHour(h.optString("id"), h.optString("ar"), h.optString("en"), list))
        }
        hours = out
        return out
    }

    fun title(h: AgpeyaHour, lang: String): String = if (lang == Lang.AR) h.ar else h.en
    fun title(s: AgpeyaSection, lang: String): String = if (lang == Lang.AR) s.ar else s.en
    fun body(s: AgpeyaSection, lang: String): String = if (lang == Lang.AR) s.textAr else s.textEn
}

data class BibleBook(
    val index: Int, val id: String,
    val ar: String, val en: String, val es: String, val fr: String,
    val testament: String, val chapters: Int
) {
    fun name(lang: String): String = when (lang) {
        Lang.AR -> ar
        Lang.ES -> es.ifBlank { en }
        Lang.FR -> fr.ifBlank { en }
        else -> en
    }
}

/**
 * Bundled Bible: one file per book per language, so a chapter opens instantly
 * and the phone never holds a 5 MB document in memory.
 *
 * Languages are pluggable: a language is a folder under assets/bible plus a
 * line in [translationDir] and a name column here.
 */
object BibleRepo {
    private val indexCache = HashMap<String, List<BibleBook>>()
    private val bookCache = HashMap<String, JSONArray>()

    fun translationDir(lang: String): String = when (lang) {
        Lang.ES -> "es"
        Lang.FR -> "fr"
        Lang.EN -> "en"
        else -> "ar"
    }

    fun translationName(lang: String): String = when (lang) {
        Lang.ES -> "Sagradas Escrituras (1569)"
        Lang.FR -> "Darby (1885)"
        Lang.EN -> "KJV"
        else -> "فان دايك"
    }

    fun index(ctx: Context): List<BibleBook> {
        indexCache["all"]?.let { return it }
        val raw = ctx.assets.open("bible/index.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val out = ArrayList<BibleBook>(arr.length())
        for (i in 0 until arr.length()) {
            val b = arr.getJSONObject(i)
            out.add(
                BibleBook(
                    b.optInt("i"), b.optString("id"),
                    b.optString("ar"), b.optString("en"),
                    b.optString("es"), b.optString("fr"),
                    b.optString("t"), b.optInt("c")
                )
            )
        }
        indexCache["all"] = out
        return out
    }

    fun chapters(ctx: Context, lang: String, bookIndex: Int): JSONArray {
        val key = lang + "/" + bookIndex
        bookCache[key]?.let { return it }
        val raw = ctx.assets.open("bible/" + translationDir(lang) + "/" + bookIndex + ".json")
            .bufferedReader().use { it.readText() }
        val chapters = JSONObject(raw).getJSONArray("chapters")
        if (bookCache.size > 6) bookCache.clear()
        bookCache[key] = chapters
        return chapters
    }

    fun verses(ctx: Context, lang: String, bookIndex: Int, chapterIndex: Int): List<String> {
        val chapters = chapters(ctx, lang, bookIndex)
        val arr = chapters.getJSONArray(chapterIndex)
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }
}
