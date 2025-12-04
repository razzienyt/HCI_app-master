package com.example.hci_app

import android.content.Context

/**
 * Very small "network" abstraction so the rest of the app can compile.
 *
 * For now this does not perform real networking – it simply routes all
 * operations to the in‑memory QueueServer.dataStore. The network
 * configuration (server/client role and server IP) is stored in
 * SharedPreferences so it can be toggled from the UI.
 */
object NetworkManager {

    private const val PREFS_NAME = "network_config"
    private const val KEY_IS_SERVER = "is_server"
    private const val KEY_SERVER_IP = "server_ip"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isServer(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_IS_SERVER, false)
    }

    fun getServerIp(context: Context): String {
        return prefs(context).getString(KEY_SERVER_IP, "") ?: ""
    }

    /**
     * Convenience URL used by the Web layer.
     */
    fun getServerUrl(context: Context): String {
        val ip = getServerIp(context)
        return if (isServer(context) || ip.isEmpty()) {
            "http://127.0.0.1"
        } else {
            "http://$ip"
        }
    }

    /**
     * In a real implementation this would start a background HTTP server.
     * For the prototype we don't need to do anything here.
     */
    fun startServer() {
        // No-op placeholder
    }

    /**
     * Return a client that forwards calls to QueueServer.dataStore.
     * This keeps the rest of the code working without real networking.
     */
    fun getClient(context: Context): NetworkClient? {
        val ip = getServerIp(context)
        if (!isServer(context) && ip.isEmpty()) {
            // No server configured
            return null
        }
        return NetworkClient()
    }

    class NetworkClient {
        fun getDoctors(): List<Map<String, Any?>> {
            return QueueServer.dataStore.getAllDoctors()
        }

        fun getAvailableDoctors(): List<Map<String, Any?>> {
            return QueueServer.dataStore.getAvailableDoctors()
        }

        fun updateDoctorStatus(doctorId: Int, status: String): Boolean {
            return QueueServer.dataStore.updateDoctorStatus(doctorId, status)
        }

        fun createDoctor(
            name: String,
            username: String,
            password: String,
            specialty: String
        ): Map<String, Any?>? {
            return QueueServer.dataStore.createDoctor(name, username, password, specialty)
        }

        fun createTicket(doctorId: Int, patientName: String): Map<String, Any?>? {
            return QueueServer.dataStore.createTicket(doctorId, patientName)
        }

        fun callNextQueue(): Int {
            return QueueServer.dataStore.callNextQueue()
        }

        fun getQueueInfo(): Map<String, Any?> {
            return QueueServer.dataStore.getQueueInfo()
        }

        /**
         * Login by matching username/password against the current doctors list.
         */
        fun loginDoctor(username: String, password: String): Map<String, Any?>? {
            val allDoctors = QueueServer.dataStore.getAllDoctors()
            return allDoctors.find {
                it["username"] == username && it["password"] == password
            }
        }

        /**
         * Return all data in a shape that WebAppInterface.syncDataFromServer expects.
         */
        fun getAllData(): Map<String, Any?> {
            val doctors = QueueServer.dataStore.getAllDoctors()
            val queue = QueueServer.dataStore.getQueueInfo()
            val doctorsJson = org.json.JSONArray(doctors.map { org.json.JSONObject(it) })
            val queueJson = org.json.JSONObject(queue)
            return mapOf(
                "doctors" to doctorsJson,
                "queue" to queueJson
            )
        }
    }
}



