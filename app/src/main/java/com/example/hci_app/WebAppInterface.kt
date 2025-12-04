package com.example.hci_app

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.widget.Toast
import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.util.*

class WebAppInterface(private val context: Context) {
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private val handler = Handler(Looper.getMainLooper())

    init {
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
    }

    @JavascriptInterface
    fun onAppReady() {
        handler.post {
            // App is ready
        }
    }

    @JavascriptInterface
    fun onTicketGenerated(ticketJson: String) {
        handler.post {
            try {
                val ticket = JSONObject(ticketJson)
                val ticketNumber = ticket.getInt("number")
                if (context is PatientActivity) {
                    context.updateTicketNumber(ticketNumber)
                } else if (context is PatientDashboardActivity) {
                    context.updateTicketNumber(ticketNumber)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @JavascriptInterface
    fun onStatusUpdated(statusJson: String) {
        handler.post {
            try {
                val status = JSONObject(statusJson)
                val currentQueue = status.getInt("currentQueue")
                val doctors = status.getJSONArray("doctors")
                val doctorsText = StringBuilder()
                for (i in 0 until doctors.length()) {
                    val doctor = doctors.getJSONObject(i)
                    doctorsText.append("${doctor.getString("name")}: ${doctor.getString("status")} ")
                }
                if (context is PatientActivity) {
                    context.updateQueueStatus(currentQueue, doctorsText.toString())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @JavascriptInterface
    fun onStatusChanged(status: String) {
        handler.post {
            if (context is DoctorActivity) {
                context.updateStatusDisplay(status)
            } else if (context is DoctorDashboardActivity) {
                context.updateStatusDisplay(status)
            }
        }
    }

    @JavascriptInterface
    fun onQueueListUpdated(queueListJson: String) {
        handler.post {
            if (context is DoctorActivity) {
                context.updateQueueList(queueListJson)
            }
        }
    }

    @JavascriptInterface
    fun onPatientCalled(patientJson: String) {
        handler.post {
            Toast.makeText(context, "Patient Called", Toast.LENGTH_SHORT).show()
        }
    }

    @JavascriptInterface
    fun onDisplayDataUpdated(dataJson: String) {
        handler.post {
            if (context is DisplayActivity) {
                context.updateDisplayData(dataJson)
            }
        }
    }

    @JavascriptInterface
    fun onReportGenerated(type: String, dataJson: String) {
        handler.post {
            if (context is StaffActivity) {
                context.showReport(type, dataJson)
            }
        }
    }

    @JavascriptInterface
    fun onError(error: String) {
        handler.post {
            Toast.makeText(context, "Error: $error", Toast.LENGTH_SHORT).show()
        }
    }

    @JavascriptInterface
    fun onDoctorCreated() {
        handler.post {
            if (context is AdminActivity) {
                context.onDoctorCreated()
            }
        }
    }

    @JavascriptInterface
    fun onDoctorsLoaded(doctorsJson: String) {
        handler.post {
            if (context is AdminActivity) {
                context.updateDoctorsList(doctorsJson)
            }
        }
    }

    @JavascriptInterface
    fun onLoginSuccess(doctorJson: String) {
        handler.post {
            if (context is DoctorLoginActivity) {
                context.onLoginSuccess(doctorJson)
            }
        }
    }

    @JavascriptInterface
    fun onLoginFailed(message: String) {
        handler.post {
            if (context is DoctorLoginActivity) {
                context.onLoginFailed(message)
            }
        }
    }

    @JavascriptInterface
    fun onAvailableDoctorsLoaded(doctorsJson: String) {
        handler.post {
            if (context is PatientDashboardActivity) {
                context.updateAvailableDoctors(doctorsJson)
            }
        }
    }

    @JavascriptInterface
    fun onNextQueueCalled(queueNumber: Int) {
        handler.post {
            if (context is QueueDashboardActivity) {
                context.updateQueueDisplay(queueNumber, 0)
                // Refresh queue info after a short delay
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    context.updateQueue()
                }, 500)
            }
        }
    }

    @JavascriptInterface
    fun onQueueUpdated(queueJson: String) {
        handler.post {
            if (context is QueueDashboardActivity) {
                try {
                    val queue = JSONObject(queueJson)
                    val current = queue.getInt("current")
                    val next = queue.getInt("next")
                    context.updateQueueDisplay(current, next)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }


    @JavascriptInterface
    fun printTicket(ticketJson: String): Boolean {
        return try {
            if (bluetoothSocket?.isConnected == true && outputStream != null) {
                val ticket = JSONObject(ticketJson)
                val ticketNumber = ticket.getInt("number")
                val patientName = ticket.optString("patientName", "Patient")
                
                // Parse timestamp
                val timestamp = ticket.optString("timestamp", "")
                val date = if (timestamp.isNotEmpty()) {
                    try {
                        val dateObj = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault()).parse(timestamp)
                        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(dateObj)
                    } catch (e: Exception) {
                        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                    }
                } else {
                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                }
                
                val time = if (timestamp.isNotEmpty()) {
                    try {
                        val dateObj = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault()).parse(timestamp)
                        java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(dateObj)
                    } catch (e: Exception) {
                        java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                    }
                } else {
                    java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                }
                
                // Use ESC/POS printer
                val printer = EscPosPrinter(outputStream!!)
                printer.printQueueTicket(ticketNumber, patientName, date, time)
                
                handler.post {
                    Toast.makeText(context, "Ticket printed successfully", Toast.LENGTH_SHORT).show()
                }
                true
            } else {
                handler.post {
                    Toast.makeText(context, "Printer not connected", Toast.LENGTH_SHORT).show()
                }
                false
            }
        } catch (e: Exception) {
            handler.post {
                Toast.makeText(context, "Print error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            false
        }
    }

    @JavascriptInterface
    fun connectBluetooth(deviceAddress: String): Boolean {
        return try {
            if (bluetoothAdapter == null) {
                handler.post {
                    Toast.makeText(context, "Bluetooth not supported", Toast.LENGTH_SHORT).show()
                }
                return false
            }

            if (!bluetoothAdapter!!.isEnabled) {
                handler.post {
                    Toast.makeText(context, "Please enable Bluetooth", Toast.LENGTH_SHORT).show()
                }
                return false
            }

            val device: BluetoothDevice? = bluetoothAdapter!!.getRemoteDevice(deviceAddress)
            if (device == null) {
                handler.post {
                    Toast.makeText(context, "Device not found", Toast.LENGTH_SHORT).show()
                }
                return false
            }

            // Standard Serial Port Profile UUID
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            bluetoothSocket = device.createRfcommSocketToServiceRecord(uuid)
            bluetoothSocket?.connect()
            outputStream = bluetoothSocket?.outputStream

            handler.post {
                Toast.makeText(context, "Connected to printer", Toast.LENGTH_SHORT).show()
            }
            true
        } catch (e: Exception) {
            handler.post {
                Toast.makeText(context, "Connection failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            false
        }
    }

    @JavascriptInterface
    fun disconnectBluetooth() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
            outputStream = null
            bluetoothSocket = null
            handler.post {
                Toast.makeText(context, "Disconnected", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JavascriptInterface
    fun testPrinter(): Boolean {
        return try {
            if (bluetoothSocket?.isConnected == true && outputStream != null) {
                val printer = EscPosPrinter(outputStream!!)
                printer.printTestPage()
                handler.post {
                    Toast.makeText(context, "Test page printed", Toast.LENGTH_SHORT).show()
                }
                true
            } else {
                handler.post {
                    Toast.makeText(context, "Printer not connected", Toast.LENGTH_SHORT).show()
                }
                false
            }
        } catch (e: Exception) {
            handler.post {
                Toast.makeText(context, "Test print error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            false
        }
    }

    @JavascriptInterface
    fun scanBluetoothDevices(): String {
        // This is a simplified version - in production, use proper Bluetooth scanning
        return """[
            {"name": "Thermal Printer 001", "address": "00:11:22:33:44:55"},
            {"name": "Thermal Printer 002", "address": "00:11:22:33:44:56"}
        ]"""
    }

    // Network Sync Methods
    @JavascriptInterface
    fun isNetworkServer(): Boolean {
        return NetworkManager.isServer(context)
    }

    @JavascriptInterface
    fun getNetworkServerUrl(): String {
        return NetworkManager.getServerUrl(context)
    }

    @JavascriptInterface
    fun syncDoctorsToServer(doctorsJson: String): Boolean {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - data is already stored
                true
            } else {
                // Client mode - send to server
                val client = NetworkManager.getClient(context) ?: return false
                // For now, just return true - server handles its own data
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun syncDataFromServer(): String {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - return server's data store
                val dataStore = QueueServer.dataStore
                val doctors = dataStore.getAllDoctors()
                val queueInfo = dataStore.getQueueInfo()
                
                val doctorsJson = org.json.JSONArray(doctors.map { org.json.JSONObject(it) })
                val queueJson = org.json.JSONObject(queueInfo)
                
                """{"doctors": ${doctorsJson.toString()}, "queue": ${queueJson.toString()}}"""
            } else {
                // Client mode - fetch from server
                val client = NetworkManager.getClient(context) ?: return """{"doctors": [], "queue": {}}"""
                val data = client.getAllData() ?: return """{"doctors": [], "queue": {}}"""
                
                // Convert to JSON
                val doctors = data["doctors"] as? org.json.JSONArray ?: org.json.JSONArray()
                val queue = data["queue"] as? org.json.JSONArray ?: org.json.JSONArray()
                
                """{"doctors": ${doctors.toString()}, "queue": ${queue.toString()}}"""
            }
        } catch (e: Exception) {
            """{"doctors": [], "queue": {}}"""
        }
    }
    
    @JavascriptInterface
    fun createDoctorOnServer(name: String, username: String, password: String, specialty: String): String {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - use server's data store
                val doctor = QueueServer.dataStore.createDoctor(name, username, password, specialty)
                org.json.JSONObject(doctor).toString()
            } else {
                // Client mode - send to server
                val client = NetworkManager.getClient(context) ?: return """{"error": "No client"}"""
                val doctor = client.createDoctor(name, username, password, specialty)
                if (doctor != null) {
                    org.json.JSONObject(doctor).toString()
                } else {
                    """{"error": "Failed to create"}"""
                }
            }
        } catch (e: Exception) {
            """{"error": "${e.message}"}"""
        }
    }
    
    @JavascriptInterface
    fun updateDoctorStatusOnServer(doctorId: Int, status: String): Boolean {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - update server's data store
                QueueServer.dataStore.updateDoctorStatus(doctorId, status)
                true
            } else {
                // Client mode - send to server
                val client = NetworkManager.getClient(context) ?: return false
                client.updateDoctorStatus(doctorId, status)
            }
        } catch (e: Exception) {
            false
        }
    }
    
    @JavascriptInterface
    fun createTicketOnServer(doctorId: Int, patientName: String): String {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - use server's data store
                val ticket = QueueServer.dataStore.createTicket(doctorId, patientName)
                org.json.JSONObject(ticket).toString()
            } else {
                // Client mode - send to server
                val client = NetworkManager.getClient(context) ?: return """{"error": "No client"}"""
                val ticket = client.createTicket(doctorId, patientName)
                if (ticket != null) {
                    org.json.JSONObject(ticket).toString()
                } else {
                    """{"error": "Failed to create"}"""
                }
            }
        } catch (e: Exception) {
            """{"error": "${e.message}"}"""
        }
    }
    
    @JavascriptInterface
    fun callNextQueueOnServer(): Int {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - use server's data store
                QueueServer.dataStore.callNextQueue()
            } else {
                // Client mode - send to server
                val client = NetworkManager.getClient(context) ?: return 0
                client.callNextQueue()
            }
        } catch (e: Exception) {
            0
        }
    }
    
    @JavascriptInterface
    fun getQueueInfoFromServer(): String {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - use server's data store
                val info = QueueServer.dataStore.getQueueInfo()
                org.json.JSONObject(info).toString()
            } else {
                // Client mode - fetch from server
                val client = NetworkManager.getClient(context) ?: return """{"current": 0, "next": 0, "waiting": 0}"""
                val info = client.getQueueInfo()
                if (info != null) {
                    org.json.JSONObject(info).toString()
                } else {
                    """{"current": 0, "next": 0, "waiting": 0}"""
                }
            }
        } catch (e: Exception) {
            """{"current": 0, "next": 0, "waiting": 0}"""
        }
    }
    
    @JavascriptInterface
    fun getAvailableDoctorsFromServer(): String {
        return try {
            if (NetworkManager.isServer(context)) {
                // Server mode - use server's data store
                val doctors = QueueServer.dataStore.getAvailableDoctors()
                org.json.JSONArray(doctors.map { org.json.JSONObject(it) }).toString()
            } else {
                // Client mode - fetch from server
                val client = NetworkManager.getClient(context) ?: return "[]"
                val doctors = client.getAvailableDoctors()
                org.json.JSONArray(doctors.map { org.json.JSONObject(it) }).toString()
            }
        } catch (e: Exception) {
            "[]"
        }
    }
}

