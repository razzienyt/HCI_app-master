package com.example.hci_app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class QueueDashboardActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var tvCurrentQueue: TextView
    private lateinit var tvNextQueue: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            updateQueue()
            handler.postDelayed(this, 3000) // Refresh every 3 seconds
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_queue_dashboard)

        tvCurrentQueue = findViewById(R.id.tvCurrentQueue)
        tvNextQueue = findViewById(R.id.tvNextQueue)

        // Initialize WebView
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
                updateQueue()
                // Start auto-refresh
                handler.postDelayed(refreshRunnable, 3000)
            }
        }
        webView.loadUrl("about:blank")

        findViewById<Button>(R.id.btnNextQueue).setOnClickListener {
            nextQueue()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(refreshRunnable)
    }

    private fun loadJavaScriptFiles() {
        val jsCode = """
            ${readAssetFile("js/queueManager.js")}
            ${readAssetFile("js/bluetoothPrinter.js")}
            ${readAssetFile("js/app.js")}
        """.trimIndent()
        webView.evaluateJavascript(jsCode, null)
    }

    private fun nextQueue() {
        // Use network if configured
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            Thread {
                val queueNumber = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.callNextQueue()
                } else {
                    NetworkManager.getClient(this)?.callNextQueue() ?: 0
                }
                
                runOnUiThread {
                    if (queueNumber > 0) {
                        updateQueue() // Refresh to get updated info
                    } else {
                        android.widget.Toast.makeText(this, "No queue available", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const nextNumber = callNextQueue();
                        Android.onNextQueueCalled(nextNumber);
                    } catch(e) {
                        Android.onError(e.toString());
                    }
                })();
            """.trimIndent(), null)
        }
    }

    fun updateQueue() {
        // Use network if configured
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            Thread {
                val queueInfo = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.getQueueInfo()
                } else {
                    NetworkManager.getClient(this)?.getQueueInfo() ?: mapOf("current" to 0, "next" to 0, "waiting" to 0)
                }
                
                val current = queueInfo["current"] as? Int ?: 0
                val next = queueInfo["next"] as? Int ?: 0
                
                runOnUiThread {
                    updateQueueDisplay(current, next)
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const queue = getCurrentQueueInfo();
                        Android.onQueueUpdated(JSON.stringify(queue));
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

    fun updateQueueDisplay(current: Int, next: Int) {
        runOnUiThread {
            tvCurrentQueue.text = if (current > 0) current.toString() else "--"
            tvNextQueue.text = "Next: ${if (next > 0) next.toString() else "--"}"
        }
    }
}

