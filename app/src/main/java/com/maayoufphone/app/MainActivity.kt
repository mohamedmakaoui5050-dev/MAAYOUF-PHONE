package com.maayoufphone.app

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.webkit.*
import android.widget.*
import android.content.Intent
import android.net.Uri

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var errorPanel: LinearLayout
    private lateinit var errorText: TextView
    private val storeUrl = "https://maayouf-phone-live.hasnimakaoui526.workers.dev"
    private val gold = Color.rgb(220, 185, 100)
    private val dark = Color.rgb(9, 9, 9)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = 0

        val root = FrameLayout(this).apply { setBackgroundColor(dark) }
        webView = WebView(this).apply {
            setBackgroundColor(dark)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                javaScriptCanOpenWindowsAutomatically = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = false
                displayZoomControls = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(false)
                allowFileAccess = false
                allowContentAccess = true
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) safeBrowsingEnabled = true
            }
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
        }

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            progressDrawable.setColorFilter(gold, android.graphics.PorterDuff.Mode.SRC_IN)
            visibility = View.VISIBLE
        }
        errorPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
            setBackgroundColor(dark)
            visibility = View.GONE
        }
        val title = TextView(this).apply {
            text = "معيوف فون"
            setTextColor(gold)
            textSize = 25f
            gravity = Gravity.CENTER
        }
        errorText = TextView(this).apply {
            text = "تعذر الاتصال بالمتجر. تحقق من الإنترنت ثم أعد المحاولة."
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 22)
        }
        val retry = Button(this).apply {
            text = "إعادة المحاولة"
            setTextColor(Color.BLACK)
            setBackgroundColor(gold)
            setOnClickListener { loadStore() }
        }
        errorPanel.addView(title, LinearLayout.LayoutParams(-1, -2))
        errorPanel.addView(errorText, LinearLayout.LayoutParams(-1, -2))
        errorPanel.addView(retry, LinearLayout.LayoutParams(-2, -2))

        root.addView(webView, FrameLayout.LayoutParams(-1, -1))
        root.addView(progress, FrameLayout.LayoutParams(-1, 5, Gravity.TOP))
        root.addView(errorPanel, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                android.util.Log.e("MAAYOUF_WEB", "${consoleMessage.message()} line ${consoleMessage.lineNumber()}")
                return true
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                errorPanel.visibility = View.GONE
                progress.visibility = View.VISIBLE
            }
            override fun onPageCommitVisible(view: WebView?, url: String?) {
                errorPanel.visibility = View.GONE
                progress.visibility = View.GONE
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                progress.visibility = View.GONE
                // Detect a completely empty document instead of leaving a black screen.
                view?.evaluateJavascript("(function(){return !!document.body && (document.body.innerText.trim().length > 0 || document.body.children.length > 0)})()") { result ->
                    if (result == "false") showError("تم فتح الموقع لكن الصفحة فارغة. أعد المحاولة أو تحقق من اتصال الموقع.")
                }
            }
            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame == true) {
                    showError("تعذر تحميل المتجر (رمز الخطأ: ${error?.errorCode ?: -1}). تحقق من الإنترنت ثم أعد المحاولة.")
                }
            }
            override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, response: WebResourceResponse?) {
                if (request?.isForMainFrame == true) {
                    showError("المتجر أعاد استجابة HTTP ${response?.statusCode ?: "غير معروفة"}.")
                }
            }
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: android.net.http.SslError?) {
                handler?.cancel()
                showError("تعذر التحقق من شهادة أمان الاتصال. تأكد من ضبط التاريخ والوقت في الهاتف.")
            }
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                if (uri.scheme == "http" || uri.scheme == "https") return false
                if (uri.scheme == "tel" || uri.scheme == "mailto") {
                    try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) {}
                    return true
                }
                return true
            }
        }

        if (savedInstanceState != null) {
            val restored = webView.restoreState(savedInstanceState)
            if (restored == null) loadStore()
        } else loadStore()
    }

    private fun showError(message: String) {
        runOnUiThread {
            errorText.text = message
            errorPanel.visibility = View.VISIBLE
            progress.visibility = View.GONE
        }
    }

    private fun loadStore() {
        errorPanel.visibility = View.GONE
        progress.visibility = View.VISIBLE
        webView.loadUrl(storeUrl)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}
