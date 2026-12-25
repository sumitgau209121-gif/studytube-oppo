package com.readingguard.oppo

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var statusLabel: TextView
    private var cssAssetBase64: String = ""
    private var bridgeAssetJs: String = ""
    private var contentAssetJs: String = ""
    private var failedAttempts = 0
    private var lockUntilMs = 0L

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadExtensionAssets()
        buildRootUi()
        configureWebView()
        setupBackNavigation()

        webView.loadUrl("https://m.youtube.com/")
    }

    private fun loadExtensionAssets() {
        try {
            val cssRaw = assets.open("readingguard/styles.css").bufferedReader().use { it.readText() }
            cssAssetBase64 = Base64.encodeToString(cssRaw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            bridgeAssetJs = assets.open("readingguard/bridge.js").bufferedReader().use { it.readText() }
            contentAssetJs = assets.open("readingguard/content.js").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Toast.makeText(this, "Asset load error: " + e.message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildRootUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#090D16"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        statusLabel = TextView(this).apply {
            text = "StudyTube Guard - AI Active"
            setTextColor(Color.parseColor("#6EE7B7"))
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val homeBtn = makeChipButton("Home", "#1E293B") {
            webView.loadUrl("https://m.youtube.com/")
        }

        val guardBtn = makeChipButton("YT Guard", "#065F46") {
            openAccessibilityPrompt()
        }

        val lockBtn = makeChipButton("Lock/Edit", "#1D4ED8") {
            openPasswordDialog()
        }

        topBar.addView(statusLabel)
        topBar.addView(homeBtn)
        topBar.addView(guardBtn)
        topBar.addView(lockBtn)

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0F0F0F"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        root.addView(topBar)
        root.addView(webView)
        setContentView(root)
        refreshStatusLabel()
    }

    private fun makeChipButton(label: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 11.5f
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            minHeight = 0
            minimumHeight = dp(32)
            minWidth = 0
            minimumWidth = 0
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = dp(10).toFloat()
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = dp(6)
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true

        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.addJavascriptInterface(AndroidExtensionBridge(), "ReadingGuardAndroid")
        webView.webChromeClient = WebChromeClient()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString()?.lowercase().orEmpty()
                if ((GuardConfig.isShortsLocked(this@MainActivity) || GuardConfig.isEnabled(this@MainActivity))
                    && url.contains("youtube.com/shorts")
                ) {
                    GuardConfig.incrementShortsBlocked(this@MainActivity)
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream("Blocked by ReadingGuard".toByteArray())
                    )
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val path = uri.path?.lowercase().orEmpty()

                if ((GuardConfig.isShortsLocked(this@MainActivity) || GuardConfig.isEnabled(this@MainActivity))
                    && path.startsWith("/shorts")
                ) {
                    GuardConfig.incrementShortsBlocked(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Shorts Permanently Blocked!", Toast.LENGTH_SHORT).show()
                    view?.loadUrl("https://m.youtube.com/")
                    return true
                }
                return false
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                injectReadingGuardEngine()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectReadingGuardEngine()
            }
        }
    }

    private fun injectReadingGuardEngine() {
        val injectCssJs = "(function(){try{if(!document.getElementById(\"rg-native-css\")){var st=document.createElement(\"style\");st.id=\"rg-native-css\";st.textContent=atob(window.ReadingGuardAndroid.getCssBase64());(document.head||document.documentElement).appendChild(st);}document.documentElement.classList.add(\"rg-block-shorts\");}catch(e){}})();"
        webView.evaluateJavascript(injectCssJs, null)
        webView.evaluateJavascript(bridgeAssetJs, null)
        webView.evaluateJavascript(contentAssetJs, null)
    }

    private fun notifyWebViewConfigChanged() {
        webView.evaluateJavascript("if(window.__RG_NOTIFY_CONFIG_CHANGED&&window.ReadingGuardAndroid){window.__RG_NOTIFY_CONFIG_CHANGED(window.ReadingGuardAndroid.getConfigJson());}", null)
        refreshStatusLabel()
    }

    private fun refreshStatusLabel() {
        val enabled = GuardConfig.isEnabled(this)
        val mode = if (GuardConfig.isStudyAiEnabled(this)) "Study AI" else "Strict"
        statusLabel.text = if (enabled) "StudyTube Guard - " + mode + " ON" else "StudyTube Guard - PAUSED"
        statusLabel.setTextColor(Color.parseColor(if (enabled) "#6EE7B7" else "#FDA4AF"))
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun openAccessibilityPrompt() {
        AlertDialog.Builder(this)
            .setTitle("Official YouTube App Guard (Oppo)")
            .setMessage(
                "Oppo ke original YouTube app me bhi Shorts aur non-study videos block karne ke liye:\n\n" +
                "1. Niche Open Accessibility par tap karein.\n" +
                "2. Downloaded Apps -> StudyTube Guard -> ON karein.\n" +
                "3. Agar Android 13/14/15 me Restricted Setting aaye, to App Info -> 3 dots -> Allow restricted settings ON karein."
            )
            .setPositiveButton("Open Accessibility") { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNeutralButton("App Info (Oppo)") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openPasswordDialog() {
        val now = System.currentTimeMillis()
        if (now < lockUntilMs) {
            val sec = ((lockUntilMs - now) / 1000) + 1
            Toast.makeText(this, "5 galat attempts! " + sec + "s baad dobara try karein.", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(this).apply {
            hint = "Master Password daalein..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("Master Password Required")
            .setMessage("Protection band karne ya Study channels edit karne ke liye password daalein:")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                val entered = input.text.toString()
                if (GuardConfig.verifyPassword(this, entered)) {
                    failedAttempts = 0
                    openAdminSettingsDialog()
                } else {
                    failedAttempts++
                    if (failedAttempts >= 5) {
                        lockUntilMs = System.currentTimeMillis() + 15000L
                        failedAttempts = 0
                        Toast.makeText(this, "5 galat attempts! 15s cooldown active.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Galat Master Password! (" + (5 - failedAttempts) + " attempts bache)", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openAdminSettingsDialog() {
        val scroll = ScrollView(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }

        val statsTv = TextView(this).apply {
            text = "Shorts Blocked: " + GuardConfig.getShortsBlockedCount(this@MainActivity) + "  |  Non-Study Blocked: " + GuardConfig.getVideosBlockedCount(this@MainActivity)
            textSize = 12f
            setPadding(0, 0, 0, dp(10))
        }
        box.addView(statsTv)

        val toggleProtBtn = Button(this).apply {
            text = if (GuardConfig.isEnabled(this@MainActivity)) "Turn Protection OFF" else "Turn Protection ON"
            setOnClickListener {
                GuardConfig.setEnabled(this@MainActivity, !GuardConfig.isEnabled(this@MainActivity))
                text = if (GuardConfig.isEnabled(this@MainActivity)) "Turn Protection OFF" else "Turn Protection ON"
                notifyWebViewConfigChanged()
            }
        }
        box.addView(toggleProtBtn)

        val toggleAiBtn = Button(this).apply {
            text = if (GuardConfig.isStudyAiEnabled(this@MainActivity)) "Mode: Automatic Study AI (Tap for Strict)" else "Mode: Strict Whitelist (Tap for Study AI)"
            setOnClickListener {
                GuardConfig.setStudyAiEnabled(this@MainActivity, !GuardConfig.isStudyAiEnabled(this@MainActivity))
                text = if (GuardConfig.isStudyAiEnabled(this@MainActivity)) "Mode: Automatic Study AI (Tap for Strict)" else "Mode: Strict Whitelist (Tap for Study AI)"
                notifyWebViewConfigChanged()
            }
        }
        box.addView(toggleAiBtn)

        val toggleShortsBtn = Button(this).apply {
            text = if (GuardConfig.isShortsLocked(this@MainActivity)) "Permanent Shorts Block: ON" else "Permanent Shorts Block: OFF"
            setOnClickListener {
                GuardConfig.setShortsLocked(this@MainActivity, !GuardConfig.isShortsLocked(this@MainActivity))
                text = if (GuardConfig.isShortsLocked(this@MainActivity)) "Permanent Shorts Block: ON" else "Permanent Shorts Block: OFF"
                notifyWebViewConfigChanged()
            }
        }
        box.addView(toggleShortsBtn)

        val toggleOfficialBtn = Button(this).apply {
            text = if (GuardConfig.isOfficialGuardEnabled(this@MainActivity)) "Official YouTube App Guard: ON" else "Official YouTube App Guard: OFF"
            setOnClickListener {
                GuardConfig.setOfficialGuardEnabled(this@MainActivity, !GuardConfig.isOfficialGuardEnabled(this@MainActivity))
                text = if (GuardConfig.isOfficialGuardEnabled(this@MainActivity)) "Official YouTube App Guard: ON" else "Official YouTube App Guard: OFF"
            }
        }
        box.addView(toggleOfficialBtn)

        val addChInput = EditText(this).apply { hint = "Naya Study Channel add karein..." }
        val addChBtn = Button(this).apply {
            text = "+ Add Study Channel"
            setOnClickListener {
                val ch = addChInput.text.toString().trim()
                if (ch.isNotEmpty()) {
                    GuardConfig.addAllowedChannel(this@MainActivity, ch)
                    addChInput.setText("")
                    notifyWebViewConfigChanged()
                    Toast.makeText(this@MainActivity, "Channel allowed: " + ch, Toast.LENGTH_SHORT).show()
                }
            }
        }
        box.addView(addChInput)
        box.addView(addChBtn)

        val newPassInput = EditText(this).apply {
            hint = "Naya Master Password (4+ chars)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val savePassBtn = Button(this).apply {
            text = "Change Master Password"
            setOnClickListener {
                val p = newPassInput.text.toString()
                if (p.length < 4) {
                    Toast.makeText(this@MainActivity, "Password kam se kam 4 chars ka rakhein.", Toast.LENGTH_SHORT).show()
                } else {
                    GuardConfig.updatePassword(this@MainActivity, p)
                    newPassInput.setText("")
                    notifyWebViewConfigChanged()
                    Toast.makeText(this@MainActivity, "Master Password badal diya gaya!", Toast.LENGTH_SHORT).show()
                }
            }
        }
        box.addView(newPassInput)
        box.addView(savePassBtn)

        scroll.addView(box)

        AlertDialog.Builder(this)
            .setTitle("Admin Controls (Auto-Locks on Close)")
            .setView(scroll)
            .setPositiveButton("Lock & Close") { _, _ ->
                webView.reload()
            }
            .show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    inner class AndroidExtensionBridge {
        @JavascriptInterface
        fun getCssBase64(): String = cssAssetBase64

        @JavascriptInterface
        fun getConfigJson(): String = GuardConfig.toWebExtensionJson(this@MainActivity)

        @JavascriptInterface
        fun saveConfigJson(jsonStr: String) {
            GuardConfig.applyFromWebExtensionJson(this@MainActivity, jsonStr)
        }

        @JavascriptInterface
        fun onShortsBlocked() {
            GuardConfig.incrementShortsBlocked(this@MainActivity)
        }

        @JavascriptInterface
        fun onVideoBlocked(channel: String, title: String) {
            GuardConfig.incrementVideosBlocked(this@MainActivity)
        }
    }
}