package br.com.octopusmesh

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** First UI scaffold. Nearby discovery and multi-hop routing come in later milestones. */
class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        updateStatus("Pronto para configurar a rede local.")
        requestNearbyPermissionsIfNeeded()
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
            text = "Comunicação local • Rede colaborativa"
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

        root.addView(Button(this).apply {
            text = "Preparar descoberta de aparelhos"
            isAllCaps = false
            setOnClickListener {
                updateStatus("Base instalada. A descoberta Nearby será ativada na próxima etapa.")
                appendLog("Aguardando implementação da conexão local.")
            }
        }, matchWidth())

        val messageInput = EditText(this).apply {
            hint = "Mensagem de teste"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9994A8.toInt())
        }
        root.addView(messageInput, matchWidth())

        root.addView(Button(this).apply {
            text = "Enviar mensagem (próxima etapa)"
            isAllCaps = false
            setOnClickListener {
                val value = messageInput.text.toString().trim()
                if (value.isEmpty()) appendLog("Digite uma mensagem para preparar o teste.")
                else {
                    appendLog("Mensagem preparada: $value")
                    messageInput.text.clear()
                }
            }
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
            text = "O projeto está instalado. Ainda não há conexão ativa."
            setBackgroundColor(0xFF20202B.toInt())
        }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun updateStatus(value: String) {
        status.text = "STATUS: $value"
    }

    private fun appendLog(value: String) {
        log.append("\n• $value")
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun requestNearbyPermissionsIfNeeded() {
        val required = if (Build.VERSION.SDK_INT >= 33) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.NEARBY_WIFI_DEVICES
            )
        } else if (Build.VERSION.SDK_INT >= 31) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1001)
        }
    }
}
