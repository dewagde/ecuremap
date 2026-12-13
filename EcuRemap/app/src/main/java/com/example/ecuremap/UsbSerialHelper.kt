package com.example.ecuremap

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber

/**
 * Pembungkus koneksi USB-serial ke perangkat flasher memakai library usb-serial-for-android.
 * Menangani: minta izin USB, buka port, baca/tulis byte.
 */
class UsbSerialHelper(private val context: Context) {

    companion object {
        private const val ACTION_USB_PERMISSION = "com.example.ecuremap.USB_PERMISSION"
        const val DEFAULT_BAUD_RATE = 115200
    }

    private var port: UsbSerialPort? = null
    var onStatus: ((String) -> Unit)? = null

    /** Mencari driver USB-serial yang tersedia dan meminta izin ke pengguna sebelum membuka port. */
    fun connect(baudRate: Int = DEFAULT_BAUD_RATE) {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val availableDrivers: List<UsbSerialDriver> = UsbSerialProber.getDefaultProber().findAllDrivers(manager)

        if (availableDrivers.isEmpty()) {
            onStatus?.invoke("Tidak ada perangkat USB-serial terdeteksi. Pastikan kabel/flasher tercolok.")
            return
        }

        val driver = availableDrivers[0]
        val connection = manager.openDevice(driver.device)
        if (connection == null) {
            // Perlu izin pengguna dulu
            val permissionIntent = PendingIntent.getBroadcast(
                context, 0, Intent(ACTION_USB_PERMISSION),
                PendingIntent.FLAG_MUTABLE
            )
            val filter = IntentFilter(ACTION_USB_PERMISSION)
            context.registerReceiver(object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    if (intent.action == ACTION_USB_PERMISSION) {
                        context.unregisterReceiver(this)
                        if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                            connect(baudRate) // coba lagi setelah izin diberikan
                        } else {
                            onStatus?.invoke("Izin USB ditolak oleh pengguna.")
                        }
                    }
                }
            }, filter)
            manager.requestPermission(driver.device, permissionIntent)
            return
        }

        val serialPort = driver.ports[0]
        serialPort.open(connection)
        serialPort.setParameters(
            baudRate, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE
        )
        port = serialPort
        onStatus?.invoke("Terhubung ke ${driver.device.deviceName} @ $baudRate baud.")
    }

    fun write(bytes: ByteArray, timeoutMs: Int = 2000) {
        port?.write(bytes, timeoutMs)
            ?: onStatus?.invoke("Belum terhubung ke perangkat USB.")
    }

    fun read(bufferSize: Int = 256, timeoutMs: Int = 2000): ByteArray {
        val buffer = ByteArray(bufferSize)
        val p = port ?: return ByteArray(0)
        val len = p.read(buffer, timeoutMs)
        return buffer.copyOf(len)
    }

    fun isConnected(): Boolean = port != null

    fun disconnect() {
        port?.close()
        port = null
    }
}
