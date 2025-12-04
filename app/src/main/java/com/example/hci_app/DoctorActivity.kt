package com.example.hci_app

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DoctorActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var tvDoctorStatus: TextView
    private lateinit var tvQueueList: TextView
    private var currentDoctorId = 1 // Default doctor ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor)

        tvDoctorStatus = findViewById(R.id.tvDoctorStatus)
        tvQueueList = findViewById(R.id.tvQueueList)

        // Initialize WebView
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
                updateStatus()
            }
        }
        webView.loadUrl("about:blank")

        findViewById<Button>(R.id.btnAvailable).setOnClickListener {
            updateDoctorStatus("Available")
        }

        findViewById<Button>(R.id.btnOnBreak).setOnClickListener {
            updateDoctorStatus("On Break")
        }

        findViewById<Button>(R.id.btnOffDuty).setOnClickListener {
            updateDoctorStatus("Off Duty")
        }

        findViewById<Button>(R.id.btnCallNext).setOnClickListener {
            callNextPatient()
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

    private fun updateDoctorStatus(status: String) {
        webView.evaluateJavascript("""
            (function() {
                try {
                    updateDoctorStatus($currentDoctorId, '$status');
                    Android.onStatusChanged('$status');
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun callNextPatient() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const patient = callNextPatient($currentDoctorId);
                    if (patient) {
                        Android.onPatientCalled(JSON.stringify(patient));
                    } else {
                        Android.onError('No patients in queue');
                    }
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun updateStatus() {
        webView.evaluateJavascript("""
            (function() {
                try {
                    const queueList = getQueueList();
                    Android.onQueueListUpdated(JSON.stringify(queueList));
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

    fun updateStatusDisplay(status: String) {
        runOnUiThread {
            tvDoctorStatus.text = "Status: $status"
            val color = when (status) {
                "Available" -> {
                    tvDoctorStatus.setTextColor(resources.getColor(R.color.green, theme))
                    resources.getColor(R.color.light_green, theme)
                }
                "On Break" -> {
                    tvDoctorStatus.setTextColor(resources.getColor(R.color.orange, theme))
                    resources.getColor(R.color.light_orange, theme)
                }
                "Off Duty" -> {
                    tvDoctorStatus.setTextColor(resources.getColor(R.color.gray, theme))
                    resources.getColor(R.color.light_gray, theme)
                }
                else -> {
                    tvDoctorStatus.setTextColor(resources.getColor(R.color.gray, theme))
                    resources.getColor(R.color.light_gray, theme)
                }
            }
            tvDoctorStatus.setBackgroundColor(color)
        }
    }

    fun updateQueueList(queueList: String) {
        runOnUiThread {
            val list = try {
                val jsonArray = org.json.JSONArray(queueList)
                val sb = StringBuilder("Queue List:\n")
                for (i in 0 until jsonArray.length()) {
                    val item = jsonArray.getJSONObject(i)
                    sb.append("${item.getInt("number")} - ${item.getString("patientName")}\n")
                }
                sb.toString()
            } catch (e: Exception) {
                "Queue List:\n--"
            }
            tvQueueList.text = list
        }
    }
}

