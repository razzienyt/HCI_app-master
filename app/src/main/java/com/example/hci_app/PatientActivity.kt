package com.example.hci_app

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PatientActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var tvTicketNumber: TextView
    private lateinit var tvCurrentQueue: TextView
    private lateinit var tvDoctorAvailability: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient)

        tvTicketNumber = findViewById(R.id.tvTicketNumber)
        tvCurrentQueue = findViewById(R.id.tvCurrentQueue)
        tvDoctorAvailability = findViewById(R.id.tvDoctorAvailability)

        // Initialize WebView for JavaScript execution
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        // Load JavaScript files
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
            }
        }
        webView.loadUrl("about:blank")

        findViewById<Button>(R.id.btnPrintTicket).setOnClickListener {
            printQueueTicket()
        }

        findViewById<Button>(R.id.btnRefresh).setOnClickListener {
            refreshStatus()
        }

        refreshStatus()
    }

    private fun loadJavaScriptFiles() {
        val jsCode = """
            ${readAssetFile("js/queueManager.js")}
            ${readAssetFile("js/bluetoothPrinter.js")}
            ${readAssetFile("js/app.js")}
        """.trimIndent()
        webView.evaluateJavascript(jsCode, null)
    }

    private fun printQueueTicket() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const ticket = printQueueTicket('Patient');
                    Android.onTicketGenerated(JSON.stringify(ticket));
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun refreshStatus() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const status = getCurrentQueueStatus();
                    Android.onStatusUpdated(JSON.stringify(status));
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun readAssetFile(fileName: String): String {
        return try {
            assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            ""
        }
    }

    fun updateTicketNumber(ticketNumber: Int) {
        runOnUiThread {
            tvTicketNumber.text = "Queue Number: $ticketNumber"
        }
    }

    fun updateQueueStatus(currentQueue: Int, doctors: String) {
        runOnUiThread {
            tvCurrentQueue.text = "Current Queue: $currentQueue"
            tvDoctorAvailability.text = "Doctor Status: $doctors"
        }
    }
}


