package com.example.ecuremap

import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.GridLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.ecuremap.databinding.ActivityTableEditorBinding
import java.io.File
import java.io.FileOutputStream

class TableEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTableEditorBinding
    private var currentTable: XdfTable? = null
    private val cellEditTexts = mutableMapOf<Pair<Int, Int>, EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTableEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tableNames = AppState.tables.map { it.title }
        binding.spinnerTables.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, tableNames
        )
        binding.spinnerTables.setOnItemClickListener { _, _, position, _ ->
            renderTable(AppState.tables[position])
        }
        // Dropdown via item selected listener (lebih andal daripada onItemClick untuk Spinner)
        binding.spinnerTables.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                if (AppState.tables.isNotEmpty()) renderTable(AppState.tables[position])
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        binding.btnSaveBin.setOnClickListener { saveBinToDownloads() }
        binding.btnFlash.setOnClickListener { flashToEcu() }

        if (AppState.tables.isNotEmpty()) renderTable(AppState.tables[0])
    }

    private fun renderTable(table: XdfTable) {
        currentTable = table
        cellEditTexts.clear()
        binding.gridTable.removeAllViews()
        binding.gridTable.columnCount = table.cols
        binding.gridTable.rowCount = table.rows

        val bin = AppState.binFile ?: return

        for (row in 0 until table.rows) {
            for (col in 0 until table.cols) {
                val value = bin.getCellValue(table, row, col)
                val editText = EditText(this).apply {
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                    setText(formatValue(value))
                    layoutParams = ViewGroup.MarginLayoutParams(140, ViewGroup.LayoutParams.WRAP_CONTENT).let {
                        GridLayout.LayoutParams(it).apply {
                            setMargins(2, 2, 2, 2)
                        }
                    }
                }
                cellEditTexts[row to col] = editText
                binding.gridTable.addView(editText)
            }
        }
        binding.tvEditorStatus.text = "Tabel: ${table.title} (${table.rows}x${table.cols}, satuan: ${table.units})"
    }

    private fun formatValue(v: Double): String {
        return if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
    }

    /** Membaca semua nilai dari grid yang mungkin sudah diubah pengguna, lalu menulis balik ke BinFile. */
    private fun applyEditsToBin() {
        val table = currentTable ?: return
        val bin = AppState.binFile ?: return
        for ((pos, editText) in cellEditTexts) {
            val value = editText.text.toString().toDoubleOrNull() ?: continue
            bin.setCellValue(table, pos.first, pos.second, value)
        }
    }

    private fun saveBinToDownloads() {
        applyEditsToBin()
        val bin = AppState.binFile ?: return
        val outFile = File(getExternalFilesDir(null), "remap_edited.bin")
        FileOutputStream(outFile).use { bin.save(it) }
        binding.tvEditorStatus.text = "Disimpan ke: ${outFile.absolutePath}"
    }

    private fun flashToEcu() {
        applyEditsToBin()
        val bin = AppState.binFile ?: return
        val usb = AppState.usbHelper
        if (usb == null || !usb.isConnected()) {
            binding.tvEditorStatus.text = "USB belum terhubung. Kembali ke menu utama dan hubungkan dulu."
            return
        }
        val flashManager = FlashManager(usb)
        binding.tvEditorStatus.text = "Mengirim data ke ECU..."
        flashManager.flash(
            binData = bin.rawBytes(),
            onProgress = { done, total ->
                runOnUiThread { binding.tvEditorStatus.text = "Flashing blok $done/$total..." }
            },
            onDone = { success ->
                runOnUiThread {
                    binding.tvEditorStatus.text = if (success) "Flash selesai." else "Flash gagal / tidak ada respons ACK."
                }
            }
        )
    }
}
