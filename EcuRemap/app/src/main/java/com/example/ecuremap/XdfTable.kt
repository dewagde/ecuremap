package com.example.ecuremap

/**
 * Representasi satu tabel (misalnya tabel pengapian / AFR) yang didefinisikan di file .xdf.
 * XDF adalah format definisi terbuka yang dipakai banyak tool tuning (TunerPro, EcuFlash, dll)
 * untuk menjelaskan "di alamat mana di file .bin suatu tabel/nilai berada, berapa ukurannya,
 * dan rumus konversi raw byte -> nilai fisik (misalnya derajat, AFR, dsb)".
 */
data class XdfTable(
    val title: String,
    val addressHex: Long,       // alamat awal data tabel di dalam file .bin
    val rows: Int,
    val cols: Int,
    val elementSizeBytes: Int,  // 1 atau 2 byte per sel, paling umum
    val bigEndian: Boolean,
    val scale: Double,          // nilai_fisik = raw * scale + offset
    val offset: Double,
    val units: String
) {
    val cellCount: Int get() = rows * cols
    val totalBytes: Int get() = cellCount * elementSizeBytes
}
