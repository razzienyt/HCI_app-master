package com.example.hci_app

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class DoctorLoginActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var ivFingerprint: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doctor_login)

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        ivFingerprint = findViewById(R.id.ivFingerprint)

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

        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            login()
        }

        // Fingerprint UI (no functionality - just visual)
        ivFingerprint.setOnClickListener {
            Toast.makeText(this, "Fingerprint login is not implemented in this prototype", Toast.LENGTH_SHORT).show()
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

    private fun login() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT).show()
            return
        }

        // Use network login if configured, otherwise use local JavaScript
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            // Network mode - login via server
            Thread {
                val doctor = if (NetworkManager.isServer(this)) {
                    // Server mode - check server's data store
                    val allDoctors = QueueServer.dataStore.getAllDoctors()
                    allDoctors.find { 
                        it["username"] == username && it["password"] == password 
                    }?.let { foundDoctor ->
                        mapOf(
                            "id" to foundDoctor["id"],
                            "name" to foundDoctor["name"],
                            "specialty" to foundDoctor["specialty"],
                            "status" to foundDoctor["status"]
                        )
                    }
                } else {
                    // Client mode - login via network client
                    NetworkManager.getClient(this)?.loginDoctor(username, password)
                }
                
                runOnUiThread {
                    if (doctor != null) {
                        val doctorJson = org.json.JSONObject(doctor).toString()
                        onLoginSuccess(doctorJson)
                    } else {
                        onLoginFailed("Invalid username or password")
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const result = loginDoctor('$username', '$password');
                        if (result.success) {
                            Android.onLoginSuccess(JSON.stringify(result.doctor));
                        } else {
                            Android.onLoginFailed(result.message);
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

    fun onLoginSuccess(doctorJson: String) {
        runOnUiThread {
            val intent = android.content.Intent(this, DoctorDashboardActivity::class.java)
            intent.putExtra("doctor", doctorJson)
            startActivity(intent)
            finish()
        }
    }

    fun onLoginFailed(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }
}

