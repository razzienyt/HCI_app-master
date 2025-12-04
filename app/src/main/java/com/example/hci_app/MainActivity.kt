package com.example.hci_app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

private val BT_PERMISSIONS = arrayOf(
    Manifest.permission.BLUETOOTH_CONNECT,
    Manifest.permission.BLUETOOTH_SCAN
)

private const val BT_PERMISSION_REQUEST = 1001

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ensureBluetoothPermissions()

        findViewById<Button>(R.id.btnPatient).setOnClickListener {
            startActivity(Intent(this, PatientDashboardActivity::class.java))
        }

        findViewById<Button>(R.id.btnDoctor).setOnClickListener {
            startActivity(Intent(this, DoctorLoginActivity::class.java))
        }

        findViewById<Button>(R.id.btnStaff).setOnClickListener {
            startActivity(Intent(this, AdminActivity::class.java))
        }

        findViewById<Button>(R.id.btnDisplay).setOnClickListener {
            startActivity(Intent(this, DisplayActivity::class.java))
        }

        findViewById<Button>(R.id.btnNetworkConfig).setOnClickListener {
            startActivity(Intent(this, NetworkConfigActivity::class.java))
        }
    }

    private fun ensureBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val missing = BT_PERMISSIONS.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) {
                ActivityCompat.requestPermissions(
                    this,
                    missing.toTypedArray(),
                    BT_PERMISSION_REQUEST
                )
            }
        }
    }
}

