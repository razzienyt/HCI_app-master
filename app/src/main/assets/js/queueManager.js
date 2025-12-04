// Queue Management System
class QueueManager {
    constructor() {
        this.queue = [];
        this.currentQueueNumber = 0;
        this.currentServingQueue = 0;
        this.doctors = [];
        this.doctorAccounts = []; // { id, name, username, password, specialty }
        this.attendanceLogs = [];
        this.nextDoctorId = 1;
    }

    // Initialize doctors
    initializeDoctors(doctorsData) {
        this.doctors = doctorsData || [];
    }

    // Create doctor account
    createDoctorAccount(name, username, password, specialty) {
        const doctor = {
            id: this.nextDoctorId++,
            name: name,
            username: username,
            password: password,
            specialty: specialty,
            status: "Not Available"
        };
        this.doctorAccounts.push(doctor);
        this.doctors.push({
            id: doctor.id,
            name: doctor.name,
            specialty: doctor.specialty,
            status: doctor.status
        });
        return doctor;
    }

    // Login doctor
    loginDoctor(username, password) {
        const doctor = this.doctorAccounts.find(d => 
            d.username === username && d.password === password
        );
        if (doctor) {
            return {
                success: true,
                doctor: {
                    id: doctor.id,
                    name: doctor.name,
                    specialty: doctor.specialty,
                    status: doctor.status
                }
            };
        }
        return {
            success: false,
            message: "Invalid username or password"
        };
    }

    // Get all doctors (for admin)
    getAllDoctors() {
        return this.doctorAccounts.map(d => ({
            id: d.id,
            name: d.name,
            username: d.username,
            specialty: d.specialty,
            status: d.status
        }));
    }

    // Get available doctors only
    getAvailableDoctors() {
        return this.doctors.filter(d => d.status === "Available").map(doctor => ({
            id: doctor.id,
            name: doctor.name,
            specialty: doctor.specialty || "General",
            status: doctor.status
        }));
    }

    // Generate new queue ticket
    generateQueueTicket(patientName = "Patient") {
        this.currentQueueNumber++;
        const ticket = {
            id: this.currentQueueNumber,
            number: this.currentQueueNumber,
            patientName: patientName,
            timestamp: new Date().toISOString(),
            status: "Waiting",
            assignedDoctor: null
        };
        this.queue.push(ticket);
        return ticket;
    }

    // Generate queue ticket for specific doctor
    generateQueueTicketForDoctor(doctorId, patientName = "Patient") {
        const ticket = this.generateQueueTicket(patientName);
        ticket.assignedDoctor = doctorId;
        return ticket;
    }

    // Get current queue info (for queue dashboard)
    getCurrentQueueInfo() {
        const waitingQueue = this.queue.filter(q => q.status === "Waiting");
        return {
            current: this.currentServingQueue,
            next: waitingQueue.length > 0 ? waitingQueue[0].number : 0,
            waiting: waitingQueue.length
        };
    }

    // Call next queue (for staff)
    callNextQueue() {
        const waitingQueue = this.queue.filter(q => q.status === "Waiting");
        if (waitingQueue.length > 0) {
            const nextTicket = waitingQueue[0];
            this.currentServingQueue = nextTicket.number;
            nextTicket.status = "In Progress";
            return nextTicket.number;
        }
        return 0;
    }

    // Get current queue number
    getCurrentQueueNumber() {
        return this.currentQueueNumber;
    }

    // Get queue list
    getQueueList() {
        return this.queue.filter(q => q.status === "Waiting");
    }

    // Call next patient
    callNextPatient(doctorId) {
        const waitingPatients = this.queue.filter(q => q.status === "Waiting");
        if (waitingPatients.length > 0) {
            const nextPatient = waitingPatients[0];
            nextPatient.status = "In Progress";
            nextPatient.assignedDoctor = doctorId;
            this.logAttendance(doctorId, "Call Patient", nextPatient.number);
            return nextPatient;
        }
        return null;
    }

    // Update doctor status
    updateDoctorStatus(doctorId, status) {
        const doctor = this.doctors.find(d => d.id === doctorId);
        const account = this.doctorAccounts.find(d => d.id === doctorId);
        if (doctor) {
            doctor.status = status;
        }
        if (account) {
            account.status = status;
        }
        this.logAttendance(doctorId, status, null);
    }

    // Get doctor availability
    getDoctorAvailability() {
        return this.doctors.map(doctor => ({
            id: doctor.id,
            name: doctor.name,
            specialty: doctor.specialty || "General",
            status: doctor.status
        }));
    }

    // Log attendance
    logAttendance(doctorId, action, queueNumber) {
        const log = {
            doctorId: doctorId,
            action: action,
            queueNumber: queueNumber,
            timestamp: new Date().toISOString()
        };
        this.attendanceLogs.push(log);
    }

    // Get attendance logs
    getAttendanceLogs(doctorId = null) {
        if (doctorId) {
            return this.attendanceLogs.filter(log => log.doctorId === doctorId);
        }
        return this.attendanceLogs;
    }

    // Get queue statistics
    getQueueStatistics() {
        return {
            totalTickets: this.currentQueueNumber,
            waiting: this.queue.filter(q => q.status === "Waiting").length,
            inProgress: this.queue.filter(q => q.status === "In Progress").length,
            completed: this.queue.filter(q => q.status === "Completed").length
        };
    }

    // Assign patient to doctor
    assignPatientToDoctor(queueNumber, doctorId) {
        const ticket = this.queue.find(q => q.number === queueNumber);
        if (ticket) {
            ticket.assignedDoctor = doctorId;
            return true;
        }
        return false;
    }

    // Complete patient visit
    completeVisit(queueNumber) {
        const ticket = this.queue.find(q => q.number === queueNumber);
        if (ticket) {
            ticket.status = "Completed";
            if (ticket.assignedDoctor) {
                this.logAttendance(ticket.assignedDoctor, "Complete Visit", queueNumber);
            }
            return true;
        }
        return false;
    }
}

// Export for use in Android WebView
if (typeof module !== 'undefined' && module.exports) {
    module.exports = QueueManager;
}


