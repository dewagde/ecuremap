package com.example.ecuremap

import java.io.InputStream
import java.io.OutputStream

/**
 * Representasi isi file .bin (dump ECU) sebagai array byte di memori,
 * dengan fungsi bantu untuk membaca/menulis nilai sebuah tabel sesuai definisi XdfTable.
 */
class BinFile(private var data: ByteArray) {

    val size: Int get() = data.size

    companion object {
        fun load(input: InputStream): BinFile = BinFile(input.readBytes())
    }

    fun save(output: OutputStream) {
        output.write(data)
    }

    /** Mengambil nilai fisik (sudah dikonversi scale/offset) untuk sel (row, col) suatu tabel. */
    fun getCellValue(table: XdfTable, row: Int, col: Int): Double {
        val raw = getRawCell(table, row, col)
        return raw * table.scale + table.offset
    }

    /** Menulis nilai fisik ke sel (row, col); otomatis dikonversi balik ke raw dan ditulis ke byte array. */
    fun setCellValue(table: XdfTable, row: Int, col: Int, physicalValue: Double) {
        val raw = ((physicalValue - table.offset) / table.scale).toLong()
        setRawCell(table, row, col, raw)
    }

    private fun cellOffset(table: XdfTable, row: Int, col: Int): Int {
        val index = row * table.cols + col
        return (table.addressHex + index.toLong() * table.elementSizeBytes).toInt()
    }

    private fun getRawCell(table: XdfTable, row: Int, col: Int): Long {
        val off = cellOffset(table, row, col)
        if (off < 0 || off + table.elementSizeBytes > data.size) return 0L
        var value = 0L
        for (i in 0 until table.elementSizeBytes) {
            val byteIndex = if (table.bigEndian) off + i else off + (table.elementSizeBytes - 1 - i)
            value = (value shl 8) or (data[byteIndex].toLong() and 0xFF)
        }
        return value
    }

    private fun setRawCell(table: XdfTable, row: Int, col: Int, value: Long) {
        val off = cellOffset(table, row, col)
        if (off < 0 || off + table.elementSizeBytes > data.size) return
        var v = value
        for (i in (table.elementSizeBytes - 1) downTo 0) {
            val b = (v and 0xFF).toByte()
            val byteIndex = if (table.bigEndian) off + i else off + (table.elementSizeBytes - 1 - i)
            data[byteIndex] = b
            v = v shr 8
        }
    }

    /** Mengambil salinan seluruh isi file (misalnya untuk dikirim saat flashing). */
    fun rawBytes(): ByteArray = data.copyOf()
}
