// Main Application Logic
let queueManager;
let bluetoothPrinter;

// Initialize app
function initializeApp() {
    queueManager = new QueueManager();
    bluetoothPrinter = new BluetoothPrinter();
    
    // Initialize doctors
    queueManager.initializeDoctors();
    
    console.log("App initialized");
    
    // Notify Android that app is ready
    if (window.Android && window.Android.onAppReady) {
        window.Android.onAppReady();
    }
}

// Admin Module Functions
function createDoctorAccount(name, username, password, specialty) {
    return queueManager.createDoctorAccount(name, username, password, specialty);
}

function getAllDoctors() {
    return queueManager.getAllDoctors();
}

// Doctor Login Functions
function loginDoctor(username, password) {
    return queueManager.loginDoctor(username, password);
}

// Patient Module Functions
function getAvailableDoctors() {
    return queueManager.getAvailableDoctors();
}

function printQueueTicketForDoctor(doctorId, patientName) {
    try {
        const ticket = queueManager.generateQueueTicketForDoctor(doctorId, patientName);
        bluetoothPrinter.printTicket(ticket);
        return ticket;
    } catch (error) {
        console.error("Error printing ticket:", error);
        throw error;
    }
}

function printQueueTicket(patientName) {
    try {
        const ticket = queueManager.generateQueueTicket(patientName);
        bluetoothPrinter.printTicket(ticket);
        return ticket;
    } catch (error) {
        console.error("Error printing ticket:", error);
        throw error;
    }
}

function getCurrentQueueStatus() {
    const stats = queueManager.getQueueStatistics();
    const availability = queueManager.getDoctorAvailability();
    return {
        currentQueue: stats.waiting,
        totalTickets: stats.totalTickets,
        doctors: availability
    };
}

// Doctor Module Functions
function updateDoctorStatus(doctorId, status) {
    queueManager.updateDoctorStatus(doctorId, status);
    return queueManager.getDoctorAvailability();
}

function callNextPatient(doctorId) {
    const patient = queueManager.callNextPatient(doctorId);
    return patient;
}

function getQueueList() {
    return queueManager.getQueueList();
}

// Staff/Admin Module Functions
function assignPatientToDoctor(queueNumber, doctorId) {
    return queueManager.assignPatientToDoctor(queueNumber, doctorId);
}

function getAttendanceLogs(doctorId) {
    return queueManager.getAttendanceLogs(doctorId);
}

function getQueueStatistics() {
    return queueManager.getQueueStatistics();
}

// Queue Dashboard Functions
function getCurrentQueueInfo() {
    return queueManager.getCurrentQueueInfo();
}

function callNextQueue() {
    return queueManager.callNextQueue();
}

// Display Board Functions
function getDisplayData() {
    const stats = queueManager.getQueueStatistics();
    const doctors = queueManager.getDoctorAvailability();
    const currentQueue = queueManager.getQueueList();
    
    return {
        currentQueueNumber: stats.waiting > 0 ? currentQueue[0].number : null,
        doctors: doctors,
        statistics: stats
    };
}

// Bluetooth Functions
async function connectToPrinter(deviceAddress) {
    return await bluetoothPrinter.connect(deviceAddress);
}

async function scanForPrinters() {
    return await bluetoothPrinter.scanForPrinters();
}

// Initialize when DOM is ready
if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initializeApp);
} else {
    initializeApp();
}


