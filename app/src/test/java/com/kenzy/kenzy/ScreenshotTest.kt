package com.kenzy.kenzy

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real activities off-device and writes PNGs.
 *
 * This exists because the build machine has no emulator: it draws the actual
 * view hierarchy the app produces, so the screenshots are the app's own pixels
 * rather than a mock-up.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    private val out = File("/tmp/shots").apply { mkdirs() }

    private fun shoot(name: String, activity: Activity) {
        val root: View = activity.window.decorView
        val w = 1080
        val h = 2340
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        root.draw(canvas)
        FileOutputStream(File(out, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shootView(name: String, v: View, ctx: android.content.Context) {
        val w = 1080
        val h = 2340
        v.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        v.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        FileOutputStream(File(out, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun offlineHub() {
        val a = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        shoot("offline_hub", a)
    }

    @Test
    fun bibleBooks() {
        val a = Robolectric.buildActivity(BibleActivity::class.java).setup().get()
        shoot("bible_books", a)
    }

    /** Clicks a view whose text matches, the way a finger would. */
    private fun clickText(v: View, label: String): Boolean {
        if (v is android.widget.TextView && v.text?.toString() == label) {
            // the click listener lives on the card that holds the label
            var target: View? = v
            while (target != null && !target.isClickable) target = target.parent as? View
            (target ?: v).performClick()
            return true
        }
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                if (clickText(v.getChildAt(i), label)) return true
            }
        }
        return false
    }

    @Test
    fun offlineDialog() {
        val a = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val dialogView = OfflineDialogView(a, onRetry = {}, onOffline = {})
        shootView("offline_dialog", dialogView, a)
    }

    @Test
    fun bibleReading() {
        val a = Robolectric.buildActivity(BibleActivity::class.java).setup().get()
        clickText(a.window.decorView, "التكوين")
        clickText(a.window.decorView, "1")
        shoot("bible_reading", a)
    }

    @Test
    fun agpeyaReading() {
        val a = Robolectric.buildActivity(AgpeyaActivity::class.java).setup().get()
        clickText(a.window.decorView, "صلاة باكر")
        shoot("agpeya_reading", a)
    }

    @Test
    fun agpeyaList() {
        val a = Robolectric.buildActivity(AgpeyaActivity::class.java).setup().get()
        shoot("agpeya_list", a)
    }

    /** The same hub with the system in night mode. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rSA-night-xxhdpi")
    fun offlineHubDark() {
        val a = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        shoot("offline_hub_dark", a)
    }

    private fun findByTag(v: View, tag: String): View? {
        if (v.tag == tag) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                val hit = findByTag(v.getChildAt(i), tag)
                if (hit != null) return hit
            }
        }
        return null
    }

    /** Long-presses a verse the way a finger would, and leaves the palette open. */
    @Test
    fun highlightPalette() {
        val a = Robolectric.buildActivity(BibleActivity::class.java).setup().get()
        clickText(a.window.decorView, "التكوين")
        clickText(a.window.decorView, "1")
        val row = findByTag(a.window.decorView, "verse:2")
        row?.performLongClick()
        Thread.sleep(50)
        shoot("highlight_palette", a)
    }

    /** Picks a colour, so the reading screen shows a highlighted verse. */
    @Test
    fun bibleReadingHighlighted() {
        val a = Robolectric.buildActivity(BibleActivity::class.java).setup().get()
        clickText(a.window.decorView, "التكوين")
        clickText(a.window.decorView, "1")
        val row = findByTag(a.window.decorView, "verse:2")
        row?.performLongClick()
        Thread.sleep(50)
        val swatch = findDesc(a.window.decorView, "#ffd700")
        swatch?.performClick()
        Thread.sleep(50)
        // the sheet animates away on a phone; drop it here so the shot shows the verse
        findByTag(a.window.decorView, "hl-sheet")?.let { v ->
            (v.parent as? android.view.ViewGroup)?.removeView(v)
        }
        Thread.sleep(50)
        shoot("bible_reading_highlighted", a)
    }

    private fun findDesc(v: View, desc: String): View? {
        if (v.contentDescription?.toString() == desc) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                val hit = findDesc(v.getChildAt(i), desc)
                if (hit != null) return hit
            }
        }
        return null
    }
}
