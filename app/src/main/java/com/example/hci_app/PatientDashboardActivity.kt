package com.example.hci_app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections

class PatientDashboardActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var rvAvailableDoctors: RecyclerView
    private lateinit var tvSelectedDoctor: TextView
    private lateinit var btnPrintTicket: Button
    private lateinit var tvTicketNumber: TextView
    private lateinit var doctorAdapter: DoctorAvailableAdapter
    private var selectedDoctorId: Int = -1
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            loadAvailableDoctors()
            handler.postDelayed(this, 3000) // Refresh every 3 seconds
        }
    }

    private fun formatQueueNumber(ticketNumber: Int): String {
        return "A" + String.format("%03d", ticketNumber.coerceAtLeast(0))
    }

    private fun printQueueTicket(queueNumber: String) {
        Thread {
            try {
                val connection = BluetoothPrintersConnections.selectFirstPaired()
                if (connection == null) {
                    runOnUiThread {
                        Toast.makeText(this, "No paired printer found", Toast.LENGTH_SHORT).show()
                    }
                    return@Thread
                }

                val printer = EscPosPrinter(connection, 203, 48f, 32)
                val text = """
                    [C]<b>CLINIC QUEUE</b>
                    [L]
                    [C]<font size='big'>$queueNumber</font>
                    [L]
                    [C]Please wait for your number.
                    [L]
                """.trimIndent()

                printer.printFormattedText(text)
                printer.disconnectPrinter()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this, "Printing failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_dashboard)

        rvAvailableDoctors = findViewById(R.id.rvAvailableDoctors)
        tvSelectedDoctor = findViewById(R.id.tvSelectedDoctor)
        btnPrintTicket = findViewById(R.id.btnPrintTicket)
        tvTicketNumber = findViewById(R.id.tvTicketNumber)

        rvAvailableDoctors.layoutManager = LinearLayoutManager(this)
        doctorAdapter = DoctorAvailableAdapter(emptyList()) { doctor ->
            selectDoctor(doctor)
        }
        rvAvailableDoctors.adapter = doctorAdapter

        // Initialize WebView
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loadJavaScriptFiles()
                loadAvailableDoctors()
                // Start auto-refresh
                handler.postDelayed(refreshRunnable, 3000)
            }
        }
        webView.loadUrl("about:blank")

        btnPrintTicket.setOnClickListener {
            if (selectedDoctorId != -1) {
                printTicket()
            }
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

    private fun loadAvailableDoctors() {
        android.util.Log.d("PatientDashboard", "Loading available doctors...")
        android.util.Log.d("PatientDashboard", "Is Server: ${NetworkManager.isServer(this)}")
        android.util.Log.d("PatientDashboard", "Server IP: ${NetworkManager.getServerIp(this)}")
        
        // Use network if configured, otherwise use JavaScript
        val serverIp = NetworkManager.getServerIp(this)
        val isServer = NetworkManager.isServer(this)
        
        if (isServer || serverIp.isNotEmpty()) {
            android.util.Log.d("PatientDashboard", "Using network mode")
            // Network mode - fetch from server
            Thread {
                try {
                    var allDoctorsCount = 0
                    val doctors = if (isServer) {
                        android.util.Log.d("PatientDashboard", "Server mode - getting from dataStore")
                        val all = QueueServer.dataStore.getAllDoctors()
                        allDoctorsCount = all.size
                        android.util.Log.d("PatientDashboard", "Total doctors on server: $allDoctorsCount")
                        QueueServer.dataStore.getAvailableDoctors()
                    } else {
                        android.util.Log.d("PatientDashboard", "Client mode - connecting to server at $serverIp")
                        val client = NetworkManager.getClient(this)
                        if (client == null) {
                            android.util.Log.e("PatientDashboard", "Client is null!")
                            runOnUiThread {
                                android.widget.Toast.makeText(this, "Not connected to server. Check Network Configuration.", android.widget.Toast.LENGTH_LONG).show()
                            }
                            return@Thread
                        }
                        android.util.Log.d("PatientDashboard", "Client created, fetching doctors...")
                        val allDoctors = client.getDoctors()
                        allDoctorsCount = allDoctors.size
                        android.util.Log.d("PatientDashboard", "Got ${allDoctors.size} doctors from server")
                        
                        // Log all doctors received for debugging
                        for (doctor in allDoctors) {
                            android.util.Log.d("PatientDashboard", "Doctor: ${doctor["name"]}, Status: ${doctor["status"]}")
                        }
                        
                        // TEMPORARY DEBUG: Show all doctors if no available doctors found
                        // This helps debug if doctors are being received but filtered out
                        val availableDoctors = allDoctors.filter { it["status"] == "Available" }
                        android.util.Log.d("PatientDashboard", "Available doctors after filter: ${availableDoctors.size}")
                        
                        if (availableDoctors.isEmpty() && allDoctors.isNotEmpty()) {
                            android.util.Log.w("PatientDashboard", "DEBUG: No available doctors found, but ${allDoctors.size} total doctors exist. Showing all doctors for debugging.")
                            // For debugging: show all doctors if none are available
                            // Remove this in production - only show available doctors
                            allDoctors
                        } else {
                            availableDoctors
                        }
                    }
                    
                    android.util.Log.d("PatientDashboard", "Final doctors count: ${doctors.size}")
                    if (doctors.isNotEmpty()) {
                        for (doctor in doctors) {
                            android.util.Log.d("PatientDashboard", "Final doctor: ${doctor["name"]} - ${doctor["status"]}")
                        }
                    }
                    val doctorsJson = org.json.JSONArray(doctors.map { org.json.JSONObject(it) }).toString()
                    android.util.Log.d("PatientDashboard", "Doctors JSON: $doctorsJson")
                    runOnUiThread {
                        if (doctorsJson == "[]" || doctors.isEmpty()) {
                            android.util.Log.w("PatientDashboard", "No doctors to display - JSON is empty or doctors list is empty")
                            // Show a more informative message
                            val message = if (allDoctorsCount > 0) {
                                "No available doctors found. Total doctors on server: $allDoctorsCount (they may have 'Not Available' status)"
                            } else {
                                "No doctors found on server"
                            }
                            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
                        }
                        updateAvailableDoctors(doctorsJson)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("PatientDashboard", "Error loading doctors", e)
                    e.printStackTrace()
                    runOnUiThread {
                        android.widget.Toast.makeText(this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        } else {
            android.util.Log.d("PatientDashboard", "Using local mode (no network config)")
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const doctors = getAvailableDoctors();
                        Android.onAvailableDoctorsLoaded(JSON.stringify(doctors));
                    } catch(e) {
                        Android.onError(e.toString());
                    }
                })();
            """.trimIndent(), null)
        }
    }

    private fun selectDoctor(doctor: DoctorAvailableItem) {
        selectedDoctorId = doctor.id
        tvSelectedDoctor.text = "Selected: ${doctor.name} - ${doctor.specialty}"
        btnPrintTicket.isEnabled = true
    }

    private fun printTicket() {
        // Use network if configured
        if (NetworkManager.isServer(this) || NetworkManager.getServerIp(this).isNotEmpty()) {
            Thread {
                val ticket = if (NetworkManager.isServer(this)) {
                    QueueServer.dataStore.createTicket(selectedDoctorId, "Patient")
                } else {
                    NetworkManager.getClient(this)?.createTicket(selectedDoctorId, "Patient")
                }
                
                runOnUiThread {
                    if (ticket != null) {
                        val ticketNumber = ticket["number"] as? Int ?: 0
                        // Print via Bluetooth using WebAppInterface
                        val ticketJson = org.json.JSONObject(ticket).toString()
                        val webInterface = WebAppInterface(this@PatientDashboardActivity)
                        webInterface.printTicket(ticketJson)
                        updateTicketNumber(ticketNumber)
                    } else {
                        android.widget.Toast.makeText(this, "Failed to create ticket", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        } else {
            // Local mode - use JavaScript
            webView.evaluateJavascript("""
                (function() {
                    try {
                        const ticket = printQueueTicketForDoctor($selectedDoctorId, 'Patient');
                        Android.onTicketGenerated(JSON.stringify(ticket));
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

    fun updateAvailableDoctors(doctorsJson: String) {
        runOnUiThread {
            try {
                android.util.Log.d("PatientDashboard", "updateAvailableDoctors called with JSON: $doctorsJson")
                val jsonArray = org.json.JSONArray(doctorsJson)
                android.util.Log.d("PatientDashboard", "Parsed JSON array with ${jsonArray.length()} doctors")
                val doctors = mutableListOf<DoctorAvailableItem>()
                for (i in 0 until jsonArray.length()) {
                    val doctor = jsonArray.getJSONObject(i)
                    val status = doctor.getString("status")
                    android.util.Log.d("PatientDashboard", "Processing doctor: ${doctor.getString("name")}, Status: $status")
                    // Note: We already filter for "Available" in loadAvailableDoctors
                    // For debugging, we may show all doctors, so accept any status here
                    doctors.add(DoctorAvailableItem(
                        doctor.getInt("id"),
                        doctor.getString("name"),
                        doctor.getString("specialty"),
                        status
                    ))
                }
                android.util.Log.d("PatientDashboard", "Updating adapter with ${doctors.size} doctors")
                doctorAdapter.updateDoctors(doctors)
            } catch (e: Exception) {
                android.util.Log.e("PatientDashboard", "Error in updateAvailableDoctors", e)
                e.printStackTrace()
            }
        }
    }

    fun updateTicketNumber(ticketNumber: Int) {
        runOnUiThread {
            tvTicketNumber.text = "Queue Number: $ticketNumber"
            tvTicketNumber.visibility = android.view.View.VISIBLE
            selectedDoctorId = -1
            tvSelectedDoctor.text = "No doctor selected"
            btnPrintTicket.isEnabled = false
            loadAvailableDoctors()
            if (ticketNumber > 0) {
                printQueueTicket(formatQueueNumber(ticketNumber))
            }
        }
    }
}

data class DoctorAvailableItem(val id: Int, val name: String, val specialty: String, val status: String)

