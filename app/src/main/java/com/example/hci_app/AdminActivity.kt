package com.example.hci_app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText

class AdminActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var etDoctorName: TextInputEditText
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etSpecialty: TextInputEditText
    private lateinit var rvDoctors: RecyclerView
    private lateinit var doctorAdapter: DoctorAdminAdapter
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            loadDoctors()
            handler.postDelayed(this, 5000) // Refresh every 5 seconds
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        etDoctorName = findViewById(R.id.etDoctorName)
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        etSpecialty = findViewById(R.id.etSpecialty)
        rvDoctors = findViewById(R.id.rvDoctors)
        rvDoctors.layoutManager = LinearLayoutManager(this)
        doctorAdapter = DoctorAdminAdapter(emptyList())
        rvDoctors.adapter = doctorAdapter

        // Start server if this is server device
        if (NetworkManager.isServer(this)) {
            NetworkManager.startServer()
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
                loadDoctors()
                // Start auto-refresh for client devices
                if (!NetworkManager.isServer(this@AdminActivity)) {
                    handler.postDelayed(refreshRunnable, 5000)
                }
            }
        }
        webView.loadUrl("about:blank")

        findViewById<Button>(R.id.btnCreateDoctor).setOnClickListener {
            createDoctor()
        }

        findViewById<Button>(R.id.btnRefreshDoctors).setOnClickListener {
            loadDoctors()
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

    private fun createDoctor() {
        val name = etDoctorName.text.toString().trim()
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val specialty = etSpecialty.text.toString().trim()

        if (name.isEmpty() || username.isEmpty() || password.isEmpty() || specialty.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        // Use network bridge method
        webView.evaluateJavascript("""
            (function() {
                try {
                    const result = Android.createDoctorOnServer('$name', '$username', '$password', '$specialty');
                    const doctor = JSON.parse(result);
                    if (doctor.error) {
                        Android.onError(doctor.error);
                    } else {
                        Android.onDoctorCreated();
                    }
                } catch(e) {
                    Android.onError(e.toString());
                }
            })();
        """.trimIndent(), null)
    }

    private fun loadDoctors() {
        // Use network directly to get doctors
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            Thread {
                try {
                    val doctors = if (NetworkManager.isServer(this)) {
                        android.util.Log.d("AdminActivity", "Server mode - getting doctors from dataStore")
                        QueueServer.dataStore.getAllDoctors()
                    } else {
                        android.util.Log.d("AdminActivity", "Client mode - getting doctors from server")
                        val client = NetworkManager.getClient(this)
                        android.util.Log.d("AdminActivity", "Client: $client")
                        val doctorsList = client?.getDoctors() ?: emptyList()
                        android.util.Log.d("AdminActivity", "Got ${doctorsList.size} doctors from server")
                        doctorsList
                    }
                    
                    android.util.Log.d("AdminActivity", "Total doctors: ${doctors.size}")
                    val doctorsJson = org.json.JSONArray(doctors.map { org.json.JSONObject(it) }).toString()
                    android.util.Log.d("AdminActivity", "Doctors JSON: $doctorsJson")
                    runOnUiThread {
                        updateDoctorsList(doctorsJson)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AdminActivity", "Error loading doctors", e)
                    e.printStackTrace()
                    runOnUiThread {
                        android.widget.Toast.makeText(this, "Error loading doctors: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const data = Android.syncDataFromServer();
                        const parsed = JSON.parse(data);
                        const doctors = parsed.doctors || [];
                        Android.onDoctorsLoaded(JSON.stringify(doctors));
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

    fun onDoctorCreated() {
        runOnUiThread {
            Toast.makeText(this, "Doctor account created successfully", Toast.LENGTH_SHORT).show()
            etDoctorName.setText("")
            etUsername.setText("")
            etPassword.setText("")
            etSpecialty.setText("")
            loadDoctors()
        }
    }

    fun updateDoctorsList(doctorsJson: String) {
        runOnUiThread {
            try {
                val jsonArray = org.json.JSONArray(doctorsJson)
                val doctors = mutableListOf<DoctorAdminItem>()
                for (i in 0 until jsonArray.length()) {
                    val doctor = jsonArray.getJSONObject(i)
                    doctors.add(DoctorAdminItem(
                        doctor.getString("name"),
                        doctor.getString("specialty"),
                        doctor.getString("username")
                    ))
                }
                doctorAdapter.updateDoctors(doctors)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

data class DoctorAdminItem(val name: String, val specialty: String, val username: String)

