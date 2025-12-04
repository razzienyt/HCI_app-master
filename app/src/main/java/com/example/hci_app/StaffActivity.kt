package com.example.hci_app

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class StaffActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_staff)

        // Initialize WebView
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
            }
        }
        webView.loadUrl("about:blank")

        findViewById<Button>(R.id.btnManageQueue).setOnClickListener {
            Toast.makeText(this, "Queue Management - Coming Soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnAssignPatient).setOnClickListener {
            Toast.makeText(this, "Assign Patient - Coming Soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnEditDoctor).setOnClickListener {
            Toast.makeText(this, "Edit Doctor Profiles - Coming Soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnEditSchedule).setOnClickListener {
            Toast.makeText(this, "Edit Schedules - Coming Soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnAttendanceReport).setOnClickListener {
            generateAttendanceReport()
        }

        findViewById<Button>(R.id.btnQueueReport).setOnClickListener {
            generateQueueReport()
        }

        findViewById<Button>(R.id.btnManageUsers).setOnClickListener {
            Toast.makeText(this, "User Management - Coming Soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadJavaScriptFiles() {
        val jsCode = """
            ${readAssetFile("js/queueManager.js")}
            ${readAssetFile("js/bluetoothPrinter.js")}
            ${readAssetFile("js/app.js")}
        """.trimIndent()
        webView.evaluateJavascript(jsCode, null)
    }

    private fun generateAttendanceReport() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const logs = getAttendanceLogs();
                    Android.onReportGenerated('attendance', JSON.stringify(logs));
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun generateQueueReport() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const stats = getQueueStatistics();
                    Android.onReportGenerated('queue', JSON.stringify(stats));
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

    fun showReport(type: String, data: String) {
        runOnUiThread {
            Toast.makeText(this, "$type Report Generated", Toast.LENGTH_LONG).show()
            // In a real app, you would display or export this data
        }
    }
}


