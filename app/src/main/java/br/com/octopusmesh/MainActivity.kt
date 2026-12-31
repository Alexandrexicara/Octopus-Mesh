package br.com.octopusmesh

import android.Manifest
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MainActivity : AppCompatActivity() {
    companion object {
        private val SERVICE = UUID.fromString("8f6d2b10-7a41-4f3c-9d6e-2c7a4f0b1001")
        private val MESSAGE = UUID.fromString("8f6d2b10-7a41-4f3c-9d6e-2c7a4f0b1002")
        private const val REQUEST = 1001
        private const val MAX_HOPS = 8
    }

    private lateinit var status: TextView
    private lateinit var peersView: TextView
    private lateinit var log: TextView
    private lateinit var input: EditText
    private val nodeId = UUID.randomUUID().toString()
    private val seen = ConcurrentHashMap.newKeySet<String>()
    private val connected = ConcurrentHashMap<String, BluetoothGatt>()
    private val ready = ConcurrentHashMap.newKeySet<String>()
    private val discovered = ConcurrentHashMap.newKeySet<String>()
    private var server: BluetoothGattServer? = null
    private var characteristic: BluetoothGattCharacteristic? = null
    private var running = false

    private val adapter: BluetoothAdapter?
        get() = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onServiceAdded(statusCode: Int, service: BluetoothGattService) {
            if (statusCode == BluetoothGatt.GATT_SUCCESS && service.uuid == SERVICE) startRadioIo()
            else runOnUiThread { updateStatus("Falha ao registrar serviço BLE.") }
        }

        override fun onConnectionStateChange(device: BluetoothDevice, statusCode: Int, newState: Int) {
            runOnUiThread {
                appendLog(if (newState == BluetoothProfile.STATE_CONNECTED) "Nó conectado: ${device.address}"
                else "Nó desconectado: ${device.address}")
                updatePeers()
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice, requestId: Int, characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray
        ) {
            val accepted = characteristic.uuid == MESSAGE && offset == 0
            if (responseNeeded) server?.sendResponse(
                device, requestId, if (accepted) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_INVALID_OFFSET,
                0, null
            )
            if (accepted) handlePacket(value, device.address)
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice, requestId: Int, descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray
        ) {
            val ok = descriptor.uuid == CLIENT_CONFIG && offset == 0
            if (ok) descriptor.value = value
            if (responseNeeded) server?.sendResponse(
                device, requestId, if (ok) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_FAILURE,
                0, null
            )
        }
    }

    private val CLIENT_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            if (device.address == adapter?.address || !discovered.add(device.address)) return
            runOnUiThread { appendLog("Encontrado nó: ${device.address} (${result.rssi} dBm)") }
            try { device.connectGatt(this@MainActivity, false, clientCallback, BluetoothDevice.TRANSPORT_LE) }
            catch (e: SecurityException) { runOnUiThread { appendLog("Permissão de conexão negada.") } }
        }
        override fun onScanFailed(errorCode: Int) {
            runOnUiThread { appendLog("Busca BLE falhou: $errorCode") }
        }
    }

    private val clientCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, statusCode: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && statusCode == BluetoothGatt.GATT_SUCCESS) {
                connected[gatt.device.address] = gatt
                try { gatt.requestMtu(247) } catch (_: SecurityException) { try { gatt.discoverServices() } catch (_: Exception) {} }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                ready.remove(gatt.device.address)
                connected.remove(gatt.device.address)
                discovered.remove(gatt.device.address)
                gatt.close()
            }
            runOnUiThread { updatePeers() }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, statusCode: Int) {
            try { gatt.discoverServices() } catch (_: SecurityException) {}
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, statusCode: Int) {
            if (statusCode != BluetoothGatt.GATT_SUCCESS) return
            val ch = gatt.getService(SERVICE)?.getCharacteristic(MESSAGE) ?: return
            try {
                gatt.setCharacteristicNotification(ch, true)
                val cccd = ch.getDescriptor(CLIENT_CONFIG) ?: return
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                if (Build.VERSION.SDK_INT >= 33) {
                    gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
                ready.add(gatt.device.address)
                runOnUiThread { appendLog("Canal de mensagens pronto: ${gatt.device.address}"); updatePeers() }
            } catch (e: SecurityException) {
                runOnUiThread { appendLog("Permissão GATT negada.") }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray) {
            handlePacket(value, gatt.device.address)
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            ch.value?.let { handlePacket(it, gatt.device.address) }
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, ch: BluetoothGattCharacteristic, statusCode: Int) {
            if (statusCode != BluetoothGatt.GATT_SUCCESS) runOnUiThread {
                appendLog("Falha ao encaminhar para ${gatt.device.address}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        updateStatus("Desligado. Inicie a rede nos celulares.")
    }

    override fun onDestroy() {
        stopMesh()
        super.onDestroy()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(0xFF101018.toInt())
        }
        root.addView(TextView(this).apply {
            text = "OCTOPUS MESH"; textSize = 25f; gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
        }, matchWidth())
        root.addView(TextView(this).apply {
            text = "Rádio local entre celulares • sem internet e sem Wi-Fi"
            textSize = 14f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 18)
            setTextColor(0xFFB8B4C8.toInt())
        }, matchWidth())
        status = TextView(this).apply {
            textSize = 15f; setTextColor(0xFFB9F6CA.toInt()); setPadding(12, 12, 12, 12)
            setBackgroundColor(0xFF20202B.toInt())
        }
        root.addView(status, matchWidth())
        peersView = TextView(this).apply {
            textSize = 15f; setTextColor(0xFFFFFFFF.toInt()); setPadding(2, 12, 2, 12)
        }
        root.addView(peersView, matchWidth())
        root.addView(Button(this).apply {
            text = "LIGAR REDE"; isAllCaps = false
            setOnClickListener { checkPermissionsAndStart() }
        }, matchWidth())
        root.addView(Button(this).apply {
            text = "DESLIGAR REDE"; isAllCaps = false
            setOnClickListener { stopMesh() }
        }, matchWidth())
        input = EditText(this).apply {
            hint = "Digite sua mensagem (até 120 caracteres)"; setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9994A8.toInt())
            filters = arrayOf(android.text.InputFilter.LengthFilter(120))
        }
        root.addView(input, matchWidth())
        root.addView(Button(this).apply {
            text = "ENVIAR PARA A REDE"; isAllCaps = false
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    val packet = JSONObject().put("id", UUID.randomUUID().toString())
                        .put("from", nodeId).put("text", message).put("hops", 0).toString()
                    handlePacket(packet.toByteArray(Charsets.UTF_8), null)
                    input.text.clear()
                }
            }
        }, matchWidth())
        root.addView(TextView(this).apply {
            text = "Mensagens e atividade"; textSize = 17f; setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 14, 0, 6)
        }, matchWidth())
        log = TextView(this).apply {
            text = "Aguardando início."; textSize = 14f; setTextColor(0xFFE5E1EF.toInt())
            setPadding(10, 10, 10, 10); setBackgroundColor(0xFF20202B.toInt())
        }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        updatePeers()
    }

    private fun checkPermissionsAndStart() {
        val required = if (Build.VERSION.SDK_INT >= 31) listOf(
            Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT
        ) else listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQUEST)
        else startMesh()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST && grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) startMesh()
        else if (requestCode == REQUEST) updateStatus("Permissões Bluetooth necessárias não concedidas.")
    }

    @Suppress("MissingPermission")
    private fun startMesh() {
        if (running) return
        val a = adapter
        if (a == null || !a.isEnabled) { updateStatus("Ative o Bluetooth do celular."); return }
        try {
            val service = BluetoothGattService(SERVICE, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val ch = BluetoothGattCharacteristic(
                MESSAGE,
                BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_WRITE or BluetoothGattCharacteristic.PERMISSION_READ
            )
            ch.addDescriptor(BluetoothGattDescriptor(CLIENT_CONFIG, BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE))
            service.addCharacteristic(ch)
            characteristic = ch
            server = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).openGattServer(this, serverCallback)
            running = true
            if (server?.addService(service) != true) {
                running = false
                updateStatus("Não foi possível registrar o serviço BLE.")
                return
            }
            updateStatus("Preparando rádio local...")
        } catch (e: Exception) {
            updateStatus("Erro ao iniciar BLE: ${e.message}")
            appendLog("Confira Bluetooth e permissões.")
        }
    }

    @Suppress("MissingPermission")
    private fun startRadioIo() {
        if (!running) return
        val a = adapter ?: return
        try {
            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true).build()
            val data = AdvertiseData.Builder().addServiceUuid(ParcelUuid(SERVICE))
                .setIncludeDeviceName(false).build()
            val advertiser = a.bluetoothLeAdvertiser
            val scanner = a.bluetoothLeScanner
            if (advertiser == null || scanner == null) {
                updateStatus("Bluetooth LE não disponível neste celular.")
                return
            }
            advertiser.startAdvertising(settings, data, advertiseCallback)
            val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE)).build()
            val scan = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
            scanner.startScan(listOf(filter), scan, scanCallback)
            updateStatus("Ativo: anunciando e procurando outros celulares.")
            appendLog("Rádio BLE iniciado. Enlace e retransmissão são locais, sem internet.")
        } catch (e: Exception) {
            updateStatus("Erro ao ativar rádio: ${e.message}")
        }
    }

    private fun handlePacket(bytes: ByteArray, incomingAddress: String?) {
        val packet = try { JSONObject(String(bytes, Charsets.UTF_8)) } catch (_: Exception) { return }
        val id = packet.optString("id")
        if (id.isBlank() || !seen.add(id)) return
        val hops = packet.optInt("hops", 0)
        val from = packet.optString("from")
        val text = packet.optString("text")
        runOnUiThread { appendLog("[$from] $text (salto ${hops})") }
        if (hops >= MAX_HOPS || !running) return
        packet.put("hops", hops + 1)
        val outgoing = packet.toString().toByteArray(Charsets.UTF_8)
        connected.entries.forEach { (address, gatt) ->
            if (address != incomingAddress && ready.contains(address)) writePacket(gatt, outgoing)
        }
        val notify = characteristic ?: return
        try {
            notify.value = outgoing
            (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).getConnectedDevices(BluetoothProfile.GATT_SERVER)
                .filter { it.address != incomingAddress }.forEach { device ->
                if (Build.VERSION.SDK_INT >= 33) server?.notifyCharacteristicChanged(device, notify, false, outgoing)
                else {
                    @Suppress("DEPRECATION")
                    server?.notifyCharacteristicChanged(device, notify, false)
                }
            }
        } catch (_: Exception) { }
    }

    @Suppress("DEPRECATION", "MissingPermission")
    private fun writePacket(gatt: BluetoothGatt, bytes: ByteArray) {
        val ch = gatt.getService(SERVICE)?.getCharacteristic(MESSAGE) ?: return
        try {
            if (Build.VERSION.SDK_INT >= 33) gatt.writeCharacteristic(
                ch, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            ) else {
                ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                ch.value = bytes
                gatt.writeCharacteristic(ch)
            }
        } catch (_: Exception) { }
    }

    @Suppress("MissingPermission")
    private fun stopMesh() {
        try { adapter?.bluetoothLeScanner?.stopScan(scanCallback) } catch (_: Exception) {}
        try { adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback) } catch (_: Exception) {}
        connected.values.forEach { try { it.disconnect(); it.close() } catch (_: Exception) {} }
        connected.clear(); ready.clear(); discovered.clear()
        try { server?.close() } catch (_: Exception) {}
        server = null; running = false
        updateStatus("Rede desligada.")
        updatePeers()
    }

    private fun updatePeers() {
        peersView.text = "Conexões GATT prontas: ${ready.size} • Nós encontrados: ${discovered.size}"
    }

    private fun updateStatus(value: String) { status.text = "STATUS: $value" }
    private fun appendLog(value: String) { log.append("\n• $value") }
    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
