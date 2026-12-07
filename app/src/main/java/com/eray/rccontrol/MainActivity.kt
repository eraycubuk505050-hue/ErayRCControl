package com.eray.rccontrol

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import java.io.OutputStream
import java.util.UUID

class MainActivity : ComponentActivity() {

    private val adapter: BluetoothAdapter? =
        BluetoothAdapter.getDefaultAdapter()

    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null

    private val uuid: UUID =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private lateinit var status: TextView
    private lateinit var speedText: TextView

    private fun send(command: String) {
        try {
            output?.write((command + "\n").toByteArray())
        } catch (_: Exception) {
            status.text = "Bağlantı kesildi"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 31 &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                10
            )
        }

        createScreen()
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 16)
        }

        status = TextView(this).apply {
            text = "Eray RC Control - Bağlı değil"
            textSize = 18f
            gravity = Gravity.CENTER
        }

        speedText = TextView(this).apply {
            text = "Hız: 50%"
            textSize = 18f
            gravity = Gravity.CENTER
        }

        val connect = Button(this).apply {
            text = "HC-05 BAĞLAN"
            setOnClickListener { connectBluetooth() }
        }

        val speed = SeekBar(this).apply {
            max = 99
            progress = 49
            setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        bar: SeekBar,
                        value: Int,
                        fromUser: Boolean
                    ) {
                        val percent = value + 1
                        speedText.text = "Hız: $percent%"
                        send(percent.toString())
                    }

                    override fun onStartTrackingTouch(bar: SeekBar) {}
                    override fun onStopTrackingTouch(bar: SeekBar) {}
                }
            )
        }

        root.addView(status)
        root.addView(connect)
        root.addView(speedText)
        root.addView(speed)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        fun movementButton(label: String, command: String): Button {
            return Button(this).apply {
                text = label
                textSize = 16f
                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> send(command)
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> send("S")
                    }
                    true
                }
            }
        }

        left.addView(movementButton("İLERİ", "F"))
        left.addView(movementButton("GERİ", "B"))

        center.addView(movementButton("SOL", "L"))
        center.addView(movementButton("SAĞ", "R"))

        right.addView(Button(this).apply {
            text = "DUR / FREN"
            setOnClickListener { send("S") }
        })

        right.addView(Button(this).apply {
            text = "KORNA"
            setOnClickListener { send("HORN") }
        })

        controls.addView(left)
        controls.addView(center)
        controls.addView(right)

        root.addView(controls)

        setContentView(root)
    }

    @SuppressLint("MissingPermission")
    private fun connectBluetooth() {
        if (Build.VERSION.SDK_INT >= 31 &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            status.text = "Bluetooth izni gerekli"
            return
        }

        val paired = adapter?.bondedDevices ?: emptySet<BluetoothDevice>()
        val device = paired.firstOrNull {
            it.name?.contains("HC-05", true) == true ||
            it.name?.contains("ERAY", true) == true
        }

        if (device == null) {
            status.text = "Önce HC-05'i telefonla eşleştir"
            return
        }

        Thread {
            try {
                socket = device.createRfcommSocketToServiceRecord(uuid)
                adapter?.cancelDiscovery()
                socket?.connect()
                output = socket?.outputStream

                runOnUiThread {
                    status.text = "Bağlandı: ${device.name}"
                }
            } catch (_: Exception) {
                runOnUiThread {
                    status.text = "Bağlantı başarısız"
                }
            }
        }.start()
    }

    override fun onDestroy() {
        send("S")
        try {
            socket?.close()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
