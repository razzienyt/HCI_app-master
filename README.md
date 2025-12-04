# Queue Doctor Availability System

An Android application for managing doctor queue availability in OPD (Outpatient Department) with Bluetooth thermal printer support.

## Features

### Patient Module
- Print and receive queue tickets via Bluetooth thermal printer
- View current queue numbers and doctor availability
- Real-time status updates

### Doctor Module
- Automatic status updates based on attendance logs
- Manual status control (Available, On Break, Off Duty)
- Call next patient functionality
- View queue list

### Staff/Admin Module
- Manage queue order and patient assignments
- Edit doctor profiles and schedules
- Generate attendance and queue log reports
- Control system access for different users

### Display Board Module
- Real-time queue progress display
- Doctor availability with color codes:
  - **Green**: Available
  - **Red**: Busy/On Break
  - **Gray**: Off Duty
- Auto-refresh every 5 seconds

## Technology Stack

- **UI**: XML layouts (Android)
- **Logic**: JavaScript (executed via WebView)
- **Bridge**: Kotlin (Android Activities)
- **Bluetooth**: Native Android Bluetooth API

## Project Structure

```
app/src/main/
├── assets/js/
│   ├── app.js              # Main application logic
│   ├── queueManager.js     # Queue management system
│   └── bluetoothPrinter.js # Bluetooth printer interface
├── java/com/example/hci_app/
│   ├── MainActivity.kt           # Main menu
│   ├── PatientActivity.kt        # Patient module
│   ├── DoctorActivity.kt         # Doctor module
│   ├── StaffActivity.kt          # Staff/Admin module
│   ├── DisplayActivity.kt        # Display board
│   ├── DoctorDisplayAdapter.kt   # RecyclerView adapter
│   └── WebAppInterface.kt        # JavaScript bridge
└── res/
    ├── layout/            # XML layouts
    └── drawable/          # Status indicators
```

## Setup Instructions

1. **Open in Android Studio**
   - Open the project in Android Studio
   - Sync Gradle files

2. **Bluetooth Permissions**
   - The app requests Bluetooth permissions at runtime (Android 12+)
   - Ensure Bluetooth is enabled on the device

3. **Connect Thermal Printer**
   - Pair your Bluetooth thermal printer with the Android device
   - The app will scan for available printers
   - Select and connect to your printer

## Usage

### For Patients
1. Open the app and select "Patient Module"
2. Tap "Print Queue Ticket" to generate and print a ticket
3. View current queue status and doctor availability
4. Refresh status to see updates

### For Doctors
1. Select "Doctor Module"
2. Change status using the buttons (Available/On Break/Off Duty)
3. Tap "Call Next Patient" to call the next patient in queue
4. View the current queue list

### For Staff/Admin
1. Select "Staff/Admin Module"
2. Use the various management options:
   - Manage queue order
   - Assign patients to doctors
   - Edit doctor profiles and schedules
   - Generate reports

### Display Board
1. Select "Display Board"
2. The screen will show:
   - Current queue number
   - Doctor availability with color-coded status
   - Auto-updates every 5 seconds

## Bluetooth Printer Setup

The app uses **ESC/POS** protocol for thermal printer communication, which is the standard for most thermal receipt printers.

1. **Pair Printer**
   - Go to Android Settings > Bluetooth
   - Pair your thermal printer
   - Note the printer's MAC address if needed

2. **Connect in App**
   - The app will automatically scan for Bluetooth devices
   - Select your thermal printer from the list
   - Connection status will be displayed

3. **Print Test**
   - Generate a queue ticket to test printing
   - Ensure printer is powered on and in range
   - The app uses ESC/POS commands for proper formatting:
     - Centered header with double-size text
     - Formatted ticket details
     - Automatic paper cutting after printing

### ESC/POS Features
- **Text Formatting**: Bold, double-width, double-height text
- **Alignment**: Left, center, right alignment
- **Paper Cutting**: Automatic full cut after printing
- **Character Encoding**: UTF-8 support

## Requirements

- Android 7.0 (API 24) or higher
- Bluetooth enabled device
- Bluetooth thermal printer (for printing functionality)

## Dependencies

- AndroidX AppCompat
- Material Design Components
- RecyclerView
- CardView
- Kotlin Standard Library

## Notes

- The app uses a hybrid approach: XML for UI, JavaScript for business logic
- JavaScript files are loaded from assets and executed in WebView
- Kotlin bridge code connects JavaScript with native Android features
- Queue data is stored in memory (consider adding database for production)

## Future Enhancements

- Database integration for persistent storage
- User authentication system
- Cloud sync for multi-device support
- Enhanced Bluetooth scanning with device selection UI
- Print preview functionality
- Export reports to PDF/Excel

