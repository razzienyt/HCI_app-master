package com.example.hci_app

import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections

/**
 * Helper for printing simple queue tickets using the DantSu ESC/POS library.
 *
 * Usage:
 *   TicketPrinter.printQueueTicket("A001")
 */
object TicketPrinter {

    fun printQueueTicket(queueNumber: String) {
        Thread {
            try {
                val connection = BluetoothPrintersConnections.selectFirstPaired()
                if (connection == null) {
                    // No paired printer found
                    return@Thread
                }

                val printer = EscPosPrinter(connection, 203, 48f, 32)

                val text = """
                    [C]<b>RURAL HEALTH CENTER</b>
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
            }
        }.start()
    }
}


