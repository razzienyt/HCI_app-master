package com.example.hci_app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Simple screen to configure whether this device acts as the server
 * and, if it is a client, which server IP to connect to.
 */
class NetworkConfigActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_network_config)

        val switchIsServer: Switch = findViewById(R.id.switchIsServer)
        val etServerIp: EditText = findViewById(R.id.etServerIp)
        val btnSave: Button = findViewById(R.id.btnSaveNetworkConfig)

        // Load current values
        switchIsServer.isChecked = NetworkManager.isServer(this)
        etServerIp.setText(NetworkManager.getServerIp(this))

        // When device is server, server IP is not needed
        switchIsServer.setOnCheckedChangeListener { _, isChecked ->
            etServerIp.isEnabled = !isChecked
        }
        etServerIp.isEnabled = !switchIsServer.isChecked

        btnSave.setOnClickListener {
            val isServer = switchIsServer.isChecked
            val ip = etServerIp.text.toString().trim()

            if (!isServer && ip.isEmpty()) {
                Toast.makeText(this, "Please enter server IP for client mode", Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }

            val prefs = getSharedPreferences("network_config", MODE_PRIVATE)
            prefs.edit()
                .putBoolean("is_server", isServer)
                .putString("server_ip", if (isServer) "" else ip)
                .apply()

            Toast.makeText(this, "Network configuration saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}



