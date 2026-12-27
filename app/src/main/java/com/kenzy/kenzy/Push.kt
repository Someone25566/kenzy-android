package com.kenzy.kenzy

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Notifications without Firebase.
 *
 * The phone asks the server "anything for me?" on a background wake and posts
 * the notification itself, so this works on the free plan with no push
 * credentials: no google-services.json, no service-account key, nothing to pay
 * for. The cost is timing — Android's shortest periodic interval is 15 minutes
 * and the system may stretch it when the phone is asleep, so a post can arrive
 * a little late. That is the honest trade for a plan with no scheduler.
 */
object Push {

    const val BASE = "https://9cx1.pythonanywhere.com"
    private const val PREFS = "kenzy_push"
    private const val CHANNEL = "kenzy_updates"
    private const val WORK = "kenzy-push-poll"

    fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun deviceId(ctx: Context): String {
        val p = prefs(ctx)
        var id = p.getString("device_id", null)
        if (id == null) {
            id = UUID.randomUUID().toString()
            p.edit().putString("device_id", id).apply()
        }
        return id
    }

    private fun cookie(): String? {
        val raw = CookieManager.getInstance().getCookie(BASE) ?: return null
        return raw.ifBlank { null }
    }

    /** Registers this phone with the server, once the user is signed in. */
    fun register(ctx: Context) {
        val cookie = cookie() ?: return
        val body = JSONObject()
            .put("device_id", deviceId(ctx))
            .put("platform", "android")
            .put("app_version", versionName(ctx))
            .toString()
        try {
            val c = (URL("$BASE/api/push/register").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Cookie", cookie)
                connectTimeout = 15000
                readTimeout = 15000
            }
            c.outputStream.use { it.write(body.toByteArray()) }
            c.responseCode
            c.inputStream.close()
        } catch (_: Exception) {
        }
    }

    private fun versionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
    } catch (_: Exception) {
        "1.0"
    }

    /** Hands the FCM token to the server so it can push to this phone. */
    fun registerToken(ctx: Context, token: String) {
        val cookie = cookie() ?: return
        val body = JSONObject()
            .put("device_id", deviceId(ctx))
            .put("token", token)
            .put("platform", "android")
            .toString()
        try {
            val c = (URL("$BASE/api/push/fcm-token").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Cookie", cookie)
                connectTimeout = 15000
                readTimeout = 15000
            }
            c.outputStream.use { it.write(body.toByteArray()) }
            c.responseCode
            c.inputStream.close()
        } catch (_: Exception) {
        }
    }

    /** Wakes every 15 minutes while there is a connection. */
    fun schedule(ctx: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<PushWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                WORK, ExistingPeriodicWorkPolicy.UPDATE, request
            )
        } catch (_: Exception) {
            // a phone without WorkManager simply gets no background checks
        }
    }

    fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (mgr.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "كنزي", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "منشورات أب الاعتراف، آية اليوم، وتهاني الأعياد"
        mgr.createNotificationChannel(ch)
    }

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    /** Posts one notification; tapping it opens the app on the item's page. */
    fun show(ctx: Context, item: JSONObject) {
        if (!canNotify(ctx)) return
        channel(ctx)
        val lang = Lang.get(ctx)
        val title = if (lang == Lang.AR) item.optString("title_ar") else item.optString("title_en")
        val body = if (lang == Lang.AR) item.optString("body_ar") else item.optString("body_en")
        val url = item.optString("url", "#/home")

        val open = Intent(ctx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("kenzy_url", url)
            data = Uri.parse("kenzy://open" + url.removePrefix("#"))
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        val pi = PendingIntent.getActivity(ctx, url.hashCode(), open, flags)

        val notif = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kenzy)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            mgr.notify(item.optString("id", "kenzy").hashCode(), notif)
        } catch (_: SecurityException) {
        }
    }
}

/** The background job: ask the server what is due, then post it. */
class PushWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val ctx = applicationContext
        val cookie = CookieManager.getInstance().getCookie(Push.BASE) ?: return Result.success()
        val device = Push.deviceId(ctx)
        val payload = try {
            val conn = (URL("${Push.BASE}/api/push/pending?device_id=$device")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Cookie", cookie)
                connectTimeout = 20000
                readTimeout = 20000
            }
            if (conn.responseCode != 200) return Result.success()
            conn.inputStream.bufferedReader().readText()
        } catch (_: Exception) {
            return Result.retry()
        }

        return try {
            val items = JSONObject(payload).optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    Push.show(ctx, items.getJSONObject(i))
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }
}
