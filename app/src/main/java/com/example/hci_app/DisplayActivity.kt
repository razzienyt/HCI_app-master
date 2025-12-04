package com.example.hci_app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class DisplayActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var tvDisplayQueue: TextView
    private lateinit var rvDoctors: RecyclerView
    private lateinit var doctorAdapter: DoctorDisplayAdapter
    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            updateDisplay()
            handler.postDelayed(this, 5000) // Update every 5 seconds
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_display)

        tvDisplayQueue = findViewById(R.id.tvDisplayQueue)
        rvDoctors = findViewById(R.id.rvDoctors)
        rvDoctors.layoutManager = LinearLayoutManager(this)
        doctorAdapter = DoctorDisplayAdapter(emptyList())
        rvDoctors.adapter = doctorAdapter

        // Initialize WebView
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
                updateDisplay()
                handler.post(updateRunnable)
            }
        }
        webView.loadUrl("about:blank")
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateRunnable)
    }

    private fun loadJavaScriptFiles() {
        val jsCode = """
            ${readAssetFile("js/queueManager.js")}
            ${readAssetFile("js/bluetoothPrinter.js")}
            ${readAssetFile("js/app.js")}
        """.trimIndent()
        webView.evaluateJavascript(jsCode, null)
    }

    private fun updateDisplay() {
        // Use network if configured, otherwise use JavaScript
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            // Network mode - fetch from server
            Thread {
                val doctors = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.getAllDoctors()
                } else {
                    NetworkManager.getClient(this)?.getDoctors() ?: emptyList()
                }
                
                val queueInfo = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.getQueueInfo()
                } else {
                    NetworkManager.getClient(this)?.getQueueInfo() ?: mapOf("current" to 0, "next" to 0, "waiting" to 0)
                }
                
                // Get current serving queue number (the one being served now)
                val currentQueueNumber = queueInfo["current"] as? Int ?: 0
                
                // Format data for display
                val doctorsArray = org.json.JSONArray(doctors.map { org.json.JSONObject(it) })
                val displayData = org.json.JSONObject().apply {
                    put("currentQueueNumber", currentQueueNumber)
                    put("doctors", doctorsArray)
                }
                
                runOnUiThread {
                    updateDisplayData(displayData.toString())
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const data = getDisplayData();
                        Android.onDisplayDataUpdated(JSON.stringify(data));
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

    fun updateDisplayData(data: String) {
        runOnUiThread {
            try {
                val json = org.json.JSONObject(data)
                val queueNumber = json.optInt("currentQueueNumber", 0)
                tvDisplayQueue.text = if (queueNumber > 0) "Queue: $queueNumber" else "Queue: --"

                val doctorsArray = json.getJSONArray("doctors")
                val doctors = mutableListOf<DoctorDisplayItem>()
                for (i in 0 until doctorsArray.length()) {
                    val doctor = doctorsArray.getJSONObject(i)
                    doctors.add(DoctorDisplayItem(
                        doctor.getString("name"),
                        doctor.getString("status")
                    ))
                }
                doctorAdapter.updateDoctors(doctors)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

data class DoctorDisplayItem(val name: String, val status: String)


