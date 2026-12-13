package com.example.ecuremap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.ecuremap.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var binLoaded = false
    private var xdfLoaded = false

    private val pickBinLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { loadBinFile(it) }
    }
    private val pickXdfLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { loadXdfFile(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        AppState.usbHelper = UsbSerialHelper(this).apply {
            onStatus = { msg -> runOnUiThread { binding.tvStatus.text = "Status: $msg" } }
        }

        binding.btnPickBin.setOnClickListener {
            pickBinLauncher.launch(arrayOf("application/octet-stream", "*/*"))
        }
        binding.btnPickXdf.setOnClickListener {
            pickXdfLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
        }
        binding.btnConnectUsb.setOnClickListener {
            AppState.usbHelper?.connect()
        }
        binding.btnOpenEditor.setOnClickListener {
            startActivity(Intent(this, TableEditorActivity::class.java))
        }
    }

    private fun loadBinFile(uri: Uri) {
        contentResolver.openInputStream(uri)?.use { input ->
            AppState.binFile = BinFile.load(input)
            binLoaded = true
            updateStatus("File .bin dimuat (${AppState.binFile?.size} byte).")
            checkReady()
        }
    }

    private fun loadXdfFile(uri: Uri) {
        contentResolver.openInputStream(uri)?.use { input ->
            val tables = XdfParser.parse(input)
            AppState.tables = tables
            xdfLoaded = true
            updateStatus("File .xdf dimuat (${tables.size} tabel ditemukan).")
            checkReady()
        }
    }

    private fun checkReady() {
        binding.btnOpenEditor.isEnabled = binLoaded && xdfLoaded
    }

    private fun updateStatus(msg: String) {
        binding.tvStatus.text = "Status: $msg"
    }
}
