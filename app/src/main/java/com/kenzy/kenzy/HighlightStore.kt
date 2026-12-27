package com.kenzy.kenzy

import android.content.Context
import org.json.JSONObject

/**
 * Verse highlights, kept on the device.
 *
 * Keyed by translation, book and chapter, so a highlight made in the Arabic
 * Van Dyke does not paint itself over the KJV, and the four languages each
 * keep their own marks. Values are plain hex colours, the same eight the web
 * app offers.
 */
object HighlightStore {

    val COLORS = listOf(
        "#ffd700", "#86efac", "#93c5fd", "#f9a8d4",
        "#fb923c", "#a5f3fc", "#d8b4fe", "#fca5a5"
    )

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences("kenzy_highlights", Context.MODE_PRIVATE)

    private fun key(lang: String, book: Int, chapter: Int) = "h_${lang}_${book}_$chapter"

    fun load(ctx: Context, lang: String, book: Int, chapter: Int): MutableMap<Int, String> {
        val out = mutableMapOf<Int, String>()
        val raw = prefs(ctx).getString(key(lang, book, chapter), null) ?: return out
        try {
            val o = JSONObject(raw)
            o.keys().forEach { k ->
                k.toIntOrNull()?.let { out[it] = o.optString(k) }
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun set(ctx: Context, lang: String, book: Int, chapter: Int, verse: Int, color: String) {
        val m = load(ctx, lang, book, chapter)
        m[verse] = color
        save(ctx, lang, book, chapter, m)
    }

    fun remove(ctx: Context, lang: String, book: Int, chapter: Int, verse: Int) {
        val m = load(ctx, lang, book, chapter)
        m.remove(verse)
        save(ctx, lang, book, chapter, m)
    }

    private fun save(ctx: Context, lang: String, book: Int, chapter: Int, m: Map<Int, String>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs(ctx).edit().putString(key(lang, book, chapter), o.toString()).apply()
    }

    /** A translucent wash of [color] over [base], so text stays readable in both themes. */
    fun wash(base: Int, color: Int, ratio: Float): Int {
        val r = ((color shr 16 and 0xFF) * ratio + (base shr 16 and 0xFF) * (1 - ratio)).toInt()
        val g = ((color shr 8 and 0xFF) * ratio + (base shr 8 and 0xFF) * (1 - ratio)).toInt()
        val b = ((color and 0xFF) * ratio + (base and 0xFF) * (1 - ratio)).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
