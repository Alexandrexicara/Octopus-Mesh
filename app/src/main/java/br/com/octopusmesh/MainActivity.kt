package br.com.octopusmesh

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var peers: TextView
    private lateinit var log: TextView
    private val seenPeers = linkedMapOf<String, Int>()
    private var running = false

    private val serviceUuid = ParcelUuid.fromString("8f6d2b10-7a41-4f3c-9d6e-2c7a4f0b1001")
    private val bluetoothAdapter: BluetoothAdapter?
        get() = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val key = result.device.address
            seenPeers[key] = result.rssi
            runOnUiThread {
                peers.text = "Aparelhos Octopus detectados: ${seenPeers.size}"
                appendLog("Sinal de um nó próximo: RSSI ${result.rssi} dBm")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            runOnUiThread { appendLog("Falha na busca Bluetooth LE: código $errorCode") }
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            runOnUiThread { appendLog("Este celular está anunciando o nó Octopus.") }
        }

        override fun onStartFailure(errorCode: Int) {
            runOnUiThread { appendLog("Não foi possível anunciar. Código $errorCode") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        updateStatus("Desligado. Toque em Iniciar rede local.")
    }

    override fun onDestroy() {
        stopMeshDiscovery()
        super.onDestroy()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFF101018.toInt())
        }
        root.addView(TextView(this).apply {
            text = "OCTOPUS MESH"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }, matchWidth())

        root.addView(TextView(this).apply {
            text = "Rede local por rádio Bluetooth LE • sem internet"
            textSize = 14f
            setTextColor(0xFFB8B4C8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }, matchWidth())

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFB9F6CA.toInt())
            setPadding(14, 14, 14, 14)
            setBackgroundColor(0xFF20202B.toInt())
        }
        root.addView(status, matchWidth())

        peers = TextView(this).apply {
            text = "Aparelhos Octopus detectados: 0"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(4, 18, 4, 18)
        }
        root.addView(peers, matchWidth())

        root.addView(Button(this).apply {
            text = "Iniciar rede local"
            isAllCaps = false
            setOnClickListener { ensurePermissionsAndStart() }
        }, matchWidth())

        root.addView(Button(this).apply {
            text = "Parar rede"
            isAllCaps = false
            setOnClickListener { stopMeshDiscovery() }
        }, matchWidth())

        root.addView(TextView(this).apply {
            text = "Atividade"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 18, 0, 8)
        }, matchWidth())

        log = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFE5E1EF.toInt())
            setPadding(12, 12, 12, 12)
            text = "Aguardando início da rede."
            setBackgroundColor(0xFF20202B.toInt())
        }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun ensurePermissionsAndStart() {
        val required = if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1001)
        } else {
            startMeshDiscovery()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.isNotEmpty() &&
            grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startMeshDiscovery()
        } else if (requestCode == 1001) {
            updateStatus("Permissões necessárias não foram concedidas.")
        }
    }

    @Suppress("MissingPermission")
    private fun startMeshDiscovery() {
        if (running) return
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            updateStatus("Ative o Bluetooth do celular para usar o rádio local.")
            return
        }
        val scanner = adapter.bluetoothLeScanner
        val advertiser = adapter.bluetoothLeAdvertiser
        if (scanner == null || advertiser == null) {
            updateStatus("Este celular não oferece busca e anúncio Bluetooth LE.")
            return
        }

        seenPeers.clear()
        val filter = ScanFilter.Builder().setServiceUuid(serviceUuid).build()
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val advertiseSettings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .build()
        val advertiseData = AdvertiseData.Builder()
            .addServiceUuid(serviceUuid)
            .setIncludeDeviceName(false)
            .build()

        try {
            scanner.startScan(listOf(filter), scanSettings, scanCallback)
            advertiser.startAdvertising(advertiseSettings, advertiseData, advertiseCallback)
            running = true
            updateStatus("Buscando outros nós e anunciando este celular.")
            appendLog("Rede local iniciada. Nenhuma internet ou roteador é usado.")
        } catch (e: SecurityException) {
            updateStatus("Permissão de rádio negada pelo Android.")
        } catch (e: Exception) {
            updateStatus("Não foi possível iniciar o rádio: ${e.message}")
        }
    }

    @Suppress("MissingPermission")
    private fun stopMeshDiscovery() {
        val adapter = bluetoothAdapter
        try {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
            adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
        } catch (_: Exception) { }
        running = false
        updateStatus("Rede local parada.")
        appendLog("Busca e anúncio interrompidos.")
    }

    private fun updateStatus(value: String) {
        status.text = "STATUS: $value"
    }

    private fun appendLog(value: String) {
        log.append("\n• $value")
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
