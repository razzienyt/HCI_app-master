package com.example.hci_app

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class DoctorDashboardActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var tvDoctorInfo: TextView
    private lateinit var tvStatus: TextView
    private var doctorId: Int = 0
    private var doctorName: String = ""
    private var specialty: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor_dashboard)

        tvDoctorInfo = findViewById(R.id.tvDoctorInfo)
        tvStatus = findViewById(R.id.tvStatus)

        // Get doctor info from intent
        val doctorJson = intent.getStringExtra("doctor") ?: ""
        if (doctorJson.isNotEmpty()) {
            try {
                val doctor = JSONObject(doctorJson)
                doctorId = doctor.getInt("id")
                doctorName = doctor.getString("name")
                specialty = doctor.getString("specialty")
                tvDoctorInfo.text = "$doctorName - $specialty"
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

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
            setStatus("Available")
        }

        findViewById<Button>(R.id.btnNotAvailable).setOnClickListener {
            setStatus("Not Available")
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            finish()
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

    private fun setStatus(status: String) {
        // Use network bridge to update status on server
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            // Network mode - update via server
            Thread {
                val success = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.updateDoctorStatus(doctorId, status)
                    true
                } else {
                    NetworkManager.getClient(this)?.updateDoctorStatus(doctorId, status) ?: false
                }
                
                runOnUiThread {
                    if (success) {
                        updateStatusDisplay(status)
                    } else {
                        android.widget.Toast.makeText(this, "Failed to update status", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        updateDoctorStatus($doctorId, '$status');
                        Android.onStatusChanged('$status');
                    } catch(e) {
                        Android.onError(e.toString());
                    }
                })();
            """.trimIndent(), null)
        }
    }

    private fun updateStatus() {
        // Use network if configured
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            // Network mode - fetch from server
            Thread {
                val doctors = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.getAllDoctors()
                } else {
                    NetworkManager.getClient(this)?.getDoctors() ?: emptyList()
                }
                
                val doctor = doctors.find { it["id"] == doctorId }
                runOnUiThread {
                    if (doctor != null) {
                        val status = doctor["status"] as? String ?: "Not Available"
                        updateStatusDisplay(status)
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const doctors = getDoctorAvailability();
                        const doctor = doctors.find(d => d.id === $doctorId);
                        if (doctor) {
                            Android.onStatusChanged(doctor.status);
                        }
                    } catch(e) {
                        Android.onError(e.toString());
                    }
                })();
            """.trimIndent(), null)
        }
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
            tvStatus.text = status
            when (status) {
                "Available" -> {
                    tvStatus.setTextColor(resources.getColor(R.color.green, theme))
                    tvStatus.setBackgroundColor(resources.getColor(R.color.light_green, theme))
                }
                "Not Available" -> {
                    tvStatus.setTextColor(resources.getColor(R.color.red, theme))
                    tvStatus.setBackgroundColor(resources.getColor(android.R.color.white, theme))
                }
            }
        }
    }
}

