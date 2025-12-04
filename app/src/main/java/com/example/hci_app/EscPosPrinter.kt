package com.example.hci_app

import java.io.OutputStream
import java.nio.charset.Charset

/**
 * ESC/POS Command Helper Class
 * Provides methods to format and send ESC/POS commands to thermal printers
 */
class EscPosPrinter(private val outputStream: OutputStream) {
    
    companion object {
        // ESC/POS Command Constants
        private const val ESC = 0x1B.toByte()
        private const val GS = 0x1D.toByte()
        private const val LF = 0x0A.toByte()
        private const val CR = 0x0D.toByte()
        
        // Alignment
        private const val ALIGN_LEFT = 0x00.toByte()
        private const val ALIGN_CENTER = 0x01.toByte()
        private const val ALIGN_RIGHT = 0x02.toByte()
        
        // Font Size
        private const val FONT_NORMAL = 0x00.toByte()
        private const val FONT_DOUBLE_HEIGHT = 0x01.toByte()
        private const val FONT_DOUBLE_WIDTH = 0x10.toByte()
        private const val FONT_DOUBLE = 0x11.toByte()
        
        // Character Set
        private const val CHAR_SET_DEFAULT = 0x00.toByte()
    }
    
    /**
     * Initialize printer
     */
    fun initialize() {
        writeBytes(byteArrayOf(ESC, 0x40)) // ESC @
    }
    
    /**
     * Set alignment
     * @param align 0=left, 1=center, 2=right
     */
    fun setAlignment(align: Byte) {
        writeBytes(byteArrayOf(ESC, 0x61, align))
    }
    
    /**
     * Set character size
     * @param width 0=normal, 1=double width
     * @param height 0=normal, 1=double height
     */
    fun setCharacterSize(width: Int, height: Int) {
        val size = ((width shl 4) or height).toByte()
        writeBytes(byteArrayOf(GS, 0x21, size))
    }
    
    /**
     * Set bold text
     */
    fun setBold(enabled: Boolean) {
        writeBytes(byteArrayOf(ESC, 0x45, if (enabled) 0x01 else 0x00))
    }
    
    /**
     * Print text
     */
    fun printText(text: String) {
        val bytes = text.toByteArray(Charset.forName("UTF-8"))
        writeBytes(bytes)
    }
    
    /**
     * Print line (text + line feed)
     */
    fun printLine(text: String) {
        printText(text)
        lineFeed()
    }
    
    /**
     * Print centered line
     */
    fun printCenteredLine(text: String) {
        setAlignment(ALIGN_CENTER)
        printLine(text)
        setAlignment(ALIGN_LEFT)
    }
    
    /**
     * Print separator line
     */
    fun printSeparator(char: Char = '=') {
        val separator = char.toString().repeat(32)
        printLine(separator)
    }
    
    /**
     * Line feed
     */
    fun lineFeed(lines: Int = 1) {
        repeat(lines) {
            writeBytes(byteArrayOf(LF))
        }
    }
    
    /**
     * Cut paper
     * @param mode 0=full cut, 1=partial cut
     */
    fun cutPaper(mode: Int = 0) {
        writeBytes(byteArrayOf(GS, 0x56, mode.toByte()))
    }
    
    /**
     * Print test page
     */
    fun printTestPage() {
        try {
            initialize()
            setAlignment(ALIGN_CENTER)
            setCharacterSize(1, 1)
            setBold(true)
            printLine("")
            printLine("PRINTER TEST")
            setBold(false)
            setCharacterSize(0, 0)
            lineFeed(1)
            printSeparator('=')
            setAlignment(ALIGN_LEFT)
            printLine("If you can read this,")
            printLine("your printer is working!")
            lineFeed(2)
            cutPaper(0)
            outputStream.flush()
        } catch (e: Exception) {
            throw Exception("Test print error: ${e.message}", e)
        }
    }
    
    /**
     * Print queue ticket with proper formatting
     */
    fun printQueueTicket(ticketNumber: Int, patientName: String, date: String, time: String) {
        try {
            // Initialize printer
            initialize()
            
            // Print header
            setAlignment(ALIGN_CENTER)
            setCharacterSize(1, 1) // Double width and height
            setBold(true)
            printLine("")
            printLine("QUEUE TICKET")
            setBold(false)
            setCharacterSize(0, 0) // Normal size
            lineFeed(1)
            
            // Print separator
            printSeparator('=')
            
            // Print ticket details
            setAlignment(ALIGN_LEFT)
            lineFeed(1)
            printLine("Queue Number: $ticketNumber")
            printLine("Patient: $patientName")
            printLine("Date: $date")
            printLine("Time: $time")
            printLine("Status: Waiting")
            lineFeed(1)
            
            // Print separator
            printSeparator('=')
            
            // Print footer
            setAlignment(ALIGN_CENTER)
            lineFeed(1)
            printLine("Thank you for your patience!")
            lineFeed(2)
            
            // Cut paper
            cutPaper(0) // Full cut
            
            // Flush output
            outputStream.flush()
        } catch (e: Exception) {
            throw Exception("Print error: ${e.message}", e)
        }
    }
    
    /**
     * Write bytes to output stream
     */
    private fun writeBytes(bytes: ByteArray) {
        outputStream.write(bytes)
    }
}

