// Bluetooth Thermal Printer Interface
class BluetoothPrinter {
    constructor() {
        this.isConnected = false;
        this.deviceAddress = null;
    }

    // Format ticket for printing
    formatTicket(ticket) {
        const date = new Date(ticket.timestamp);
        const formattedDate = date.toLocaleDateString();
        const formattedTime = date.toLocaleTimeString();
        
        return `
================================
    QUEUE TICKET
================================
Queue Number: ${ticket.number}
Patient: ${ticket.patientName}
Date: ${formattedDate}
Time: ${formattedTime}
Status: ${ticket.status}
================================
Thank you for your patience!
================================
        `.trim();
    }

    // Print queue ticket using ESC/POS commands
    async printTicket(ticket) {
        if (!this.isConnected) {
            throw new Error("Bluetooth printer not connected");
        }

        // Pass ticket data as JSON for ESC/POS formatting
        if (window.Android && window.Android.printTicket) {
            const ticketJson = JSON.stringify(ticket);
            const result = window.Android.printTicket(ticketJson);
            return result;
        }
        
        // Fallback for testing
        console.log("Printing ticket (ESC/POS):", ticket);
        return true;
    }

    // Connect to printer
    async connect(deviceAddress) {
        if (window.Android && window.Android.connectBluetooth) {
            const result = await window.Android.connectBluetooth(deviceAddress);
            if (result) {
                this.isConnected = true;
                this.deviceAddress = deviceAddress;
            }
            return result;
        }
        // Fallback for testing
        this.isConnected = true;
        this.deviceAddress = deviceAddress;
        return true;
    }

    // Disconnect from printer
    disconnect() {
        if (window.Android && window.Android.disconnectBluetooth) {
            window.Android.disconnectBluetooth();
        }
        this.isConnected = false;
        this.deviceAddress = null;
    }

    // Scan for available printers
    async scanForPrinters() {
        if (window.Android && window.Android.scanBluetoothDevices) {
            return await window.Android.scanBluetoothDevices();
        }
        // Fallback for testing
        return [
            { name: "Thermal Printer 001", address: "00:11:22:33:44:55" },
            { name: "Thermal Printer 002", address: "00:11:22:33:44:56" }
        ];
    }
}

// Export for use in Android WebView
if (typeof module !== 'undefined' && module.exports) {
    module.exports = BluetoothPrinter;
}

