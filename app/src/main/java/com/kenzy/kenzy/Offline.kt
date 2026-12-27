package com.kenzy.kenzy

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.widget.Toast
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup

/** Watches the connection and offers the native offline screens when it drops. */
class OfflineWatcher(private val activity: Activity) {

    private val cm = activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var callback: ConnectivityManager.NetworkCallback? = null
    private var dialog: Dialog? = null
    var onChange: ((Boolean) -> Unit)? = null

    fun isOnline(): Boolean {
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun start() {
        if (callback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activity.runOnUiThread { onChange?.invoke(true) }
            }

            override fun onLost(network: Network) {
                activity.runOnUiThread { onChange?.invoke(false) }
            }
        }
        callback = cb
        try { cm.registerDefaultNetworkCallback(cb) } catch (e: Exception) { callback = null }
    }

    fun stop() {
        callback?.let { try { cm.unregisterNetworkCallback(it) } catch (e: Exception) { } }
        callback = null
        dialog?.dismiss()
        dialog = null
    }

    /**
     * The no-internet sheet: retry, or continue into the bundled screens.
     * Continuing is never a dead end — it opens the native hub.
     */
    fun ask(onRetry: () -> Unit) {
        if (dialog?.isShowing == true) return
        val ctx = activity
        val view = OfflineDialogView(
            ctx,
            onRetry = {
                dialog?.dismiss()
                if (isOnline()) onRetry()
                else {
                    Toast.makeText(ctx, Lang.t(ctx, "offline"), Toast.LENGTH_SHORT).show()
                    openHub(ctx)
                }
            },
            onOffline = {
                dialog?.dismiss()
                openHub(ctx)
            }
        )
        val d = Dialog(ctx, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen)
        d.setContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        d.setCanceledOnTouchOutside(true)
        dialog = d
        d.show()
        view.playEntrance()
    }

    companion object {
        fun openHub(ctx: Context) {
            val i = Intent(ctx, OfflineActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }
    }
}
