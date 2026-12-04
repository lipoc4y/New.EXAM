package com.example.ujianscan

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat

/**
 * Menampilkan halaman ujian secara online di WebView.
 * Tidak ada startLockTask() / screen pinning di sini.
 */
class ExamActivity : BaseActivity() {

    companion object {
        const val EXTRA_URL = "exam_url"
        const val EXTRA_SOURCE = "exam_source"
    }

    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var offlineView: View
    private var url: String? = null
    private var sessionId = 0L
    private var startTime = 0L
    private lateinit var tvTime: TextView
    private lateinit var tvBattery: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            updateTime()
            handler.postDelayed(this, 1000)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i != null) updateBattery(i)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exam)
        webView = findViewById(R.id.webView)
        progress = findViewById(R.id.progress)
        offlineView = findViewById(R.id.offlineView)
        tvTime = findViewById(R.id.tvTime)
        tvBattery = findViewById(R.id.tvBattery)
        findViewById<ImageButton>(R.id.btnExit).setOnClickListener { confirmExit() }

        val first = intent.getStringExtra(EXTRA_URL)
        if (first == null) {
            finish()
            return
        }
        url = first

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        // Selalu ambil dari internet, tidak memakai cache (mode online saja)
        webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, u: String?, favicon: Bitmap?) {
                progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, u: String?) {
                progress.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?, request: WebResourceRequest?, error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) showOffline(true)
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
            }
        }

        findViewById<Button>(R.id.btnRetry).setOnClickListener { load() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    webView.canGoBack() -> webView.goBack()
                    else -> finishWithSummary()
                }
            }
        })

        if (savedInstanceState == null) {
            startSession(first, intent.getStringExtra(EXTRA_SOURCE) ?: "Link")
            load()
        }
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari ujian?")
            .setPositiveButton("Keluar") { _, _ -> finishWithSummary() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateTime() {
        tvTime.text = TimeUtil.format("HH : mm", System.currentTimeMillis())
    }

    private fun updateBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        tvBattery.text = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "-"
    }

    override fun onStart() {
        super.onStart()
        handler.post(tick)
        val sticky = ContextCompat.registerReceiver(
            this, batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (sticky != null) updateBattery(sticky)
    }

    private fun startSession(u: String, source: String) {
        endSession()
        sessionId = HistoryStore.start(this, u, source)
        startTime = sessionId
    }

    /** Keluar dari ujian lalu tampilkan Ringkasan Sesi Ujian. */
    private fun finishWithSummary() {
        val end = System.currentTimeMillis()
        val start = if (startTime != 0L) startTime else end
        endSession()
        startActivity(
            Intent(this, SummaryActivity::class.java)
                .putExtra(SummaryActivity.EXTRA_START, start)
                .putExtra(SummaryActivity.EXTRA_END, end)
        )
        finish()
    }

    private fun endSession() {
        if (sessionId != 0L) {
            HistoryStore.finish(this, sessionId)
            sessionId = 0L
        }
    }

    private fun load() {
        if (!NetUtil.isOnline(this)) {
            showOffline(true)
            return
        }
        showOffline(false)
        webView.loadUrl(url!!)
    }

    private fun showOffline(show: Boolean) {
        offlineView.visibility = if (show) View.VISIBLE else View.GONE
        if (show) progress.visibility = View.GONE
    }

    override fun onStop() {
        handler.removeCallbacks(tick)
        runCatching { unregisterReceiver(batteryReceiver) }
        // Perbarui waktu selesai di riwayat setiap kali layar ujian ditinggalkan
        if (sessionId != 0L) HistoryStore.finish(this, sessionId)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("start_time", startTime)
        webView.saveState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        startTime = savedInstanceState.getLong("start_time", 0L)
        webView.restoreState(savedInstanceState)
    }

    override fun onDestroy() {
        endSession()
        webView.destroy()
        super.onDestroy()
    }
}
