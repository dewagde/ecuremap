package com.example.ecuremap

/**
 * Penampung state sederhana yang dipakai bersama antar Activity
 * (menghindari perlu serialisasi file besar lewat Intent extras).
 */
object AppState {
    var binFile: BinFile? = null
    var tables: List<XdfTable> = emptyList()
    var usbHelper: UsbSerialHelper? = null
}
