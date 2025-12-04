package com.example.hci_app

/**
 * Simple in-memory queue/server data store used by the prototype.
 *
 * This replaces the missing backend with a local implementation so the
 * Android app can compile and run without a separate server process.
 */
object QueueServer {

    val dataStore: DataStore = DataStore()

    class DataStore {
        private val doctors = mutableListOf<MutableMap<String, Any?>>()
        private val tickets = mutableListOf<MutableMap<String, Any?>>()

        private var nextDoctorId = 1
        private var nextTicketNumber = 1

        @Synchronized
        fun createDoctor(
            name: String,
            username: String,
            password: String,
            specialty: String
        ): Map<String, Any?> {
            val doctor = mutableMapOf<String, Any?>(
                "id" to nextDoctorId++,
                "name" to name,
                "username" to username,
                "password" to password,
                "specialty" to specialty,
                "status" to "Available"
            )
            doctors.add(doctor)
            return doctor.toMap()
        }

        @Synchronized
        fun getAllDoctors(): List<Map<String, Any?>> {
            return doctors.map { it.toMap() }
        }

        @Synchronized
        fun getAvailableDoctors(): List<Map<String, Any?>> {
            return doctors.filter { it["status"] == "Available" }.map { it.toMap() }
        }

        @Synchronized
        fun updateDoctorStatus(doctorId: Int, status: String): Boolean {
            val doctor = doctors.find { it["id"] == doctorId }
            if (doctor != null) {
                doctor["status"] = status
                return true
            }
            return false
        }

        @Synchronized
        fun createTicket(doctorId: Int, patientName: String): Map<String, Any?> {
            val ticket = mutableMapOf<String, Any?>(
                "number" to nextTicketNumber++,
                "doctorId" to doctorId,
                "patientName" to patientName,
                "timestamp" to java.text.SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss",
                    java.util.Locale.getDefault()
                ).format(java.util.Date())
            )
            tickets.add(ticket)
            return ticket.toMap()
        }

        /**
         * Advance the queue and return the new current ticket number.
         */
        @Synchronized
        fun callNextQueue(): Int {
            if (tickets.isEmpty()) return 0
            // For a simple prototype, just return the first ticket number and remove it
            val next = tickets.removeAt(0)
            return (next["number"] as? Int) ?: 0
        }

        /**
         * Return basic queue info used by several screens.
         *
         * - current: ticket being served (front of the list, 0 if none)
         * - next: upcoming ticket (second in list, 0 if none)
         * - waiting: number of tickets waiting (including current and next)
         */
        @Synchronized
        fun getQueueInfo(): Map<String, Any?> {
            val current = (tickets.getOrNull(0)?.get("number") as? Int) ?: 0
            val next = (tickets.getOrNull(1)?.get("number") as? Int) ?: 0
            val waiting = tickets.size
            return mapOf(
                "current" to current,
                "next" to next,
                "waiting" to waiting
            )
        }
    }
}



