package com.kenzy.kenzy

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.view.View
import android.view.WindowManager
import android.webkit.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.progressindicator.LinearProgressIndicator

class MainActivity : AppCompatActivity() {

    private lateinit var myWebView: WebView
    private lateinit var progressBar: LinearProgressIndicator
    private var uploadMessage: ValueCallback<Array<Uri>>? = null
    private var watcher: OfflineWatcher? = null

    private val fileChooserLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            val results = when {
                data?.data != null -> arrayOf(data.data!!)
                data?.clipData != null -> {
                    val count = data.clipData!!.itemCount
                    Array(count) { i -> data.clipData!!.getItemAt(i).uri }
                }
                else -> null
            }
            uploadMessage?.onReceiveValue(results)
        } else {
            uploadMessage?.onReceiveValue(null)
        }
        uploadMessage = null
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT

        setContentView(R.layout.activity_main)

        val rootView = findViewById<View>(R.id.root_layout)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        myWebView = findViewById(R.id.webview)
        progressBar = findViewById(R.id.progressBar)

        myWebView.settings.apply {
            @Suppress("SetJavaScriptEnabled")
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Mobile Safari/537.36"
            cacheMode = if (isNetworkAvailable()) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
        }

        myWebView.addJavascriptInterface(object : Any() {
            @JavascriptInterface
            @Suppress("unused")
            fun printPage() {
                runOnUiThread {
                    createWebPrintJob(myWebView)
                }
            }
        }, "AndroidPrint")

        myWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url.toString()

                if (url.startsWith("mailto:") || url.startsWith("tel:") || url.startsWith("sms:")) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                        startActivity(intent)
                        return true
                    } catch (_: Exception) {
                        return false
                    }
                }

                if (url.contains("accounts.google.com") || url.contains("facebook.com") || url.contains("9cx1.pythonanywhere.com")) {
                    return false
                }

                try {
                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                    startActivity(intent)
                    return true
                } catch (_: Exception) {
                    return false
                }
            }

            override fun onLoadResource(view: WebView?, url: String?) = handleScreenshotProtection(url)
            override fun onPageFinished(view: WebView?, url: String?) = handleScreenshotProtection(url)

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame == true && !isNetworkAvailable()) {
                    watcher?.ask { view?.reload() }
                }
            }
        }

        myWebView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { request.grant(request.resources) }
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.visibility = if (newProgress == 100) View.GONE else View.VISIBLE
                progressBar.progress = newProgress
            }

            override fun onShowFileChooser(v: WebView?, f: ValueCallback<Array<Uri>>?, p: FileChooserParams?): Boolean {
                uploadMessage = f
                checkCameraPermissionAndOpen()
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (myWebView.canGoBack()) myWebView.goBack() else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        checkInitialPermissions()

        watcher = OfflineWatcher(this)
        watcher?.onChange = { online -> if (!online) watcher?.ask { myWebView.reload() } }
        watcher?.start()

        if (watcher?.isOnline() == true) {
            myWebView.loadUrl("https://9cx1.pythonanywhere.com/" + (intent.getStringExtra("kenzy_url") ?: ""))
        // notifications: ask permission once, register this phone, and start the
        // background check that makes them arrive while the app is closed
        Push.channel(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 731)
        }
        Push.schedule(this)
        askBatteryExemptionOnce()
        myWebView.postDelayed({ Push.register(this) }, 4000)
        // the FCM token, when Firebase gives us one; the 15-minute check stays
        // as the fallback for phones where push does not arrive
        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnCompleteListener { t ->
                    if (t.isSuccessful && t.result != null) Push.registerToken(this, t.result)
                }
        } catch (_: Exception) {
        }
        } else {
            // No connection at launch: never a dead end, go straight to the bundled screens.
            watcher?.ask { myWebView.loadUrl("https://9cx1.pythonanywhere.com/") }
        }
    }

    /**
     * Ask once, in the app's own language, to be left out of the system's battery
     * saver. Without it Android - and most phone makers' skins - hold or drop
     * notifications while the app is closed. The button opens the system screen
     * for this app; nothing is switched on behind his back.
     */
    private fun askBatteryExemptionOnce() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return
        val prefs = getSharedPreferences("kenzy_push", Context.MODE_PRIVATE)
        val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager ?: return
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            prefs.edit().putBoolean("asked_battery", true).apply()
            return
        }
        if (prefs.getBoolean("asked_battery", false)) return

        val text = when (Lang.get(this)) {
            Lang.EN -> Triple(
                "Keep notifications instant",
                "So the daily verse and your father of confession's posts arrive on time, let Android keep Kenzy running in the background.",
                "OK")
            Lang.ES -> Triple(
                "Notificaciones al instante",
                "Para que el versículo del día y las publicaciones de tu padre de confesión lleguen a tiempo, deja que Android mantenga Kenzy activa en segundo plano.",
                "Entendido")
            Lang.FR -> Triple(
                "Notifications instantanées",
                "Pour que le verset du jour et les publications de ton père de confession arrivent à temps, laisse Android garder Kenzy active en arrière-plan.",
                "D'accord")
            else -> Triple(
                "تشغيل الإشعارات في الخلفية",
                "علشان آية اليوم ومنشورات أب اعترافك توصلك فورًا، سيب أندرويد يشغّل كنزي في الخلفية.",
                "تمام")
        }
        val later = when (Lang.get(this)) {
            Lang.EN -> "Not now"
            Lang.ES -> "Ahora no"
            Lang.FR -> "Plus tard"
            else -> "بعدين"
        }

        try {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(text.first)
                .setMessage(text.second)
                .setPositiveButton(text.third) { _, _ ->
                    prefs.edit().putBoolean("asked_battery", true).apply()
                    try {
                        startActivity(Intent(
                            android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")))
                    } catch (_: Exception) {
                        try {
                            startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        } catch (_: Exception) {
                        }
                    }
                }
                .setNegativeButton(later) { _, _ ->
                    prefs.edit().putBoolean("asked_battery", true).apply()
                }
                .show()
        } catch (_: Exception) {
            // a window that cannot show a dialog simply skips the ask
        }
    }

    private fun handleScreenshotProtection(url: String?) {
        if (url != null && (url.contains("/profile/") || url.contains("/user_profile/"))) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun createWebPrintJob(webView: WebView) {
        val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
        val printAdapter = webView.createPrintDocumentAdapter("Kenzy_Card")
        printManager.print("Kenzy Card Print Job", printAdapter, PrintAttributes.Builder().build())
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    private fun checkInitialPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openImageChooser()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openImageChooser() {
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val chooserIntent = Intent(Intent.ACTION_CHOOSER).apply {
            putExtra(Intent.EXTRA_INTENT, getContentIntent)
            putExtra(Intent.EXTRA_TITLE, "Kenzy: Choose Action")
            putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
        }
        fileChooserLauncher.launch(chooserIntent)
    }

    override fun onDestroy() {
        watcher?.stop()
        super.onDestroy()
    }
}
