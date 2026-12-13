package com.example.ecuremap

/**
 * ======================================================================================
 * PENTING — BAGIAN INI HARUS DISESUAIKAN DENGAN PROTOKOL FLASHER KAMU
 * ======================================================================================
 * Setiap alat flasher ECU punya "bahasa" perintah sendiri yang berbeda-beda
 * (bisa berbasis K-Line/KWP2000, protokol vendor khusus, atau sekadar perintah
 * teks sederhana). Fungsi di bawah ini adalah KERANGKA UMUM: mengirim data per-blok
 * lewat UsbSerialHelper dan menunggu balasan ACK.
 *
 * Supaya benar-benar bisa menulis ke ECU, ganti bagian `buildWriteCommand()` dan
 * `isAck()` sesuai dokumentasi/spesifikasi protokol flasher yang kamu pakai.
 * ======================================================================================
 */
class FlashManager(private val usb: UsbSerialHelper) {

    fun flash(binData: ByteArray, blockSize: Int = 256, onProgress: (Int, Int) -> Unit, onDone: (Boolean) -> Unit) {
        var offset = 0
        val totalBlocks = (binData.size + blockSize - 1) / blockSize

        if (!usb.isConnected()) {
            onDone(false)
            return
        }

        var blockIndex = 0
        while (offset < binData.size) {
            val end = minOf(offset + blockSize, binData.size)
            val chunk = binData.copyOfRange(offset, end)

            val command = buildWriteCommand(address = offset, payload = chunk)
            usb.write(command)

            val response = usb.read()
            if (!isAck(response)) {
                onDone(false)
                return
            }

            blockIndex++
            onProgress(blockIndex, totalBlocks)
            offset = end
        }
        onDone(true)
    }

    /**
     * Placeholder: bentuk paket = [0xAA][address 4 byte big-endian][length 2 byte][payload][checksum 1 byte].
     * SESUAIKAN dengan format perintah flasher kamu yang sebenarnya.
     */
    private fun buildWriteCommand(address: Int, payload: ByteArray): ByteArray {
        val header = byteArrayOf(0xAA.toByte())
        val addressBytes = byteArrayOf(
            (address shr 24).toByte(), (address shr 16).toByte(),
            (address shr 8).toByte(), address.toByte()
        )
        val lengthBytes = byteArrayOf((payload.size shr 8).toByte(), payload.size.toByte())
        val withoutChecksum = header + addressBytes + lengthBytes + payload
        val checksum = withoutChecksum.fold(0) { acc, b -> acc + (b.toInt() and 0xFF) }.toByte()
        return withoutChecksum + checksum
    }

    /** Placeholder: anggap balasan "OK" (0x4F 0x4B) sebagai tanda sukses. Sesuaikan juga. */
    private fun isAck(response: ByteArray): Boolean {
        return response.size >= 2 && response[0] == 0x4F.toByte() && response[1] == 0x4B.toByte()
    }
}
