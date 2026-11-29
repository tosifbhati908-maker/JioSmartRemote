package com.tosif.jiosmartremote

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executor

/** First milestone: verify whether this handset can register as a Bluetooth HID peripheral. */
class MainActivity : Activity() {
    private var hid: BluetoothHidDevice? = null
    private var connectedHost: BluetoothDevice? = null
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var registerButton: Button
    private val adapter: BluetoothAdapter? by lazy {
        (getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter
    }
    private val mainExecutor: Executor by lazy { Executor { runOnUiThread(it) } }

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(device: BluetoothDevice?, registered: Boolean) {
            runOnUiThread {
                append("HID app registration: ${if (registered) "SUCCESS" else "NOT REGISTERED"}")
                status.text = if (registered) "HID READY — open Bluetooth settings on the Jio STB" else "HID not registered"
                registerButton.isEnabled = !registered
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            runOnUiThread {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connectedHost = device
                        status.text = "CONNECTED: ${safeName(device)}"
                        append("Connected to ${safeName(device)}")
                    }
                    BluetoothProfile.STATE_CONNECTING -> { status.text = "Connecting…"; append("Connecting to host") }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connectedHost = null
                        status.text = "Disconnected — HID remains available while app is open"
                        append("Host disconnected")
                    }
                    else -> append("Connection state: $state")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF090711.toInt()
        window.navigationBarColor = 0xFF090711.toInt()
        buildUi()
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
        } else {
            acquireHidProfile()
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF090711.toInt())
        }
        fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 8)
        }
        root.addView(text("JIO SMART REMOTE", 24f, 0xFFEDE7FF.toInt(), true))
        root.addView(text("Bluetooth HID compatibility test · v0.1", 13f, 0xFFB9A8D8.toInt()))
        status = text("Checking Bluetooth HID support…", 16f, 0xFFC6A2FF.toInt(), true)
        root.addView(status)
        registerButton = button("REGISTER HID DEVICE") { registerHid() }
        root.addView(registerButton)
        root.addView(text("PAIR WITH YOUR JIO STB", 16f, 0xFFEDE7FF.toInt(), true))
        root.addView(text("On the TV: Settings → Remote and Bluetooth → Add Bluetooth Accessories. Keep this app open and look for ‘Jio Smart Remote’. Select it and pair.", 14f, 0xFFD1CCDC.toInt()))
        root.addView(button("SEND TEST MOUSE CLICK") { sendMouseClick() })
        root.addView(button("MOVE CURSOR RIGHT") { sendMouse(18, 0, 0) })
        root.addView(button("MOVE CURSOR LEFT") { sendMouse(-18, 0, 0) })
        root.addView(button("SEND TEST KEY: ENTER") { sendKey(0x28) })
        root.addView(button("SEND TEST KEY: A") { sendKey(0x04) })
        root.addView(button("UNREGISTER HID") { unregisterHid() })
        root.addView(text("DIAGNOSTIC LOG", 15f, 0xFFEDE7FF.toInt(), true))
        log = text("Waiting for test…", 12f, 0xFFB9B2C8.toInt())
        val scroll = ScrollView(this).apply { addView(log) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 7 }
    }

    private fun acquireHidProfile() {
        val a = adapter
        if (a == null) { status.text = "Bluetooth adapter unavailable"; append("FAIL: no Bluetooth adapter"); return }
        if (!a.isEnabled) { status.text = "Turn Bluetooth ON, then reopen app"; append("Bluetooth is OFF"); return }
        append("Bluetooth enabled. Requesting HID_DEVICE profile proxy…")
        val ok = a.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hid = proxy as BluetoothHidDevice
                    status.text = "HID profile available — tap Register"
                    append("HID_DEVICE profile proxy acquired")
                    registerButton.isEnabled = true
                }
            }
            override fun onServiceDisconnected(profile: Int) {
                hid = null; status.text = "HID profile disconnected"; append("HID proxy disconnected")
            }
        }, BluetoothProfile.HID_DEVICE)
        append("getProfileProxy returned $ok (callback confirms actual availability)")
    }

    @Suppress("DEPRECATION")
    private fun registerHid() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10); return
        }
        val service = hid
        if (service == null) { append("HID service not available yet"); acquireHidProfile(); return }
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "Jio Smart Remote", "Phone keyboard and mouse", "Tosif", BluetoothHidDevice.SUBCLASS1_COMBO, REPORT_DESCRIPTOR
        )
        val accepted = service.registerApp(sdp, null, null, mainExecutor, callback)
        append("registerApp() request accepted=$accepted; wait for onAppStatusChanged callback")
        status.text = "Registering HID…"
    }

    private fun sendMouse(dx: Int, dy: Int, wheel: Int) {
        val host = connectedHost ?: return notConnected()
        val report = byteArrayOf(0, dx.coerceIn(-127, 127).toByte(), dy.coerceIn(-127, 127).toByte(), wheel.coerceIn(-127, 127).toByte())
        val sent = hid?.sendReport(host, 1, report) == true
        append("Mouse movement report sent=$sent")
    }

    private fun sendMouseClick() {
        val host = connectedHost ?: return notConnected()
        val press = hid?.sendReport(host, 1, byteArrayOf(1, 0, 0, 0)) == true
        hid?.sendReport(host, 1, byteArrayOf(0, 0, 0, 0))
        append("Left click press sent=$press")
    }

    private fun sendKey(keyCode: Int) {
        val host = connectedHost ?: return notConnected()
        val press = byteArrayOf(0, 0, keyCode.toByte(), 0, 0, 0, 0, 0)
        val release = ByteArray(8)
        val first = hid?.sendReport(host, 2, press) == true
        hid?.sendReport(host, 2, release)
        append("Keyboard keycode 0x${keyCode.toString(16)} sent=$first")
    }

    private fun unregisterHid() {
        val ok = hid?.unregisterApp() ?: false
        connectedHost = null
        append("unregisterApp() requested=$ok")
        status.text = "HID unregistered"
    }

    private fun notConnected() { Toast.makeText(this, "Pair the phone with the STB first", Toast.LENGTH_SHORT).show(); append("No connected HID host") }
    private fun safeName(device: BluetoothDevice?): String = try { device?.name ?: "Jio STB" } catch (_: SecurityException) { "Bluetooth host" }
    private fun append(message: String) { log.append("\n• $message") }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) acquireHidProfile()
        else { status.text = "Bluetooth permission required"; append("BLUETOOTH_CONNECT permission denied") }
    }

    override fun onDestroy() {
        try { hid?.unregisterApp() } catch (_: Exception) { }
        try { hid?.let { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, it) } } catch (_: Exception) { }
        hid = null
        super.onDestroy()
    }

    companion object {
        // Report ID 1 = mouse (buttons, X, Y, wheel); Report ID 2 = boot-style keyboard.
        private val REPORT_DESCRIPTOR = byteArrayOf(
            0x05,0x01,0x09,0x02,0xA1.toByte(),0x01,0x85.toByte(),0x01,0x09,0x01,0xA1.toByte(),0x00,
            0x05,0x09,0x19,0x01,0x29,0x03,0x15,0x00,0x25,0x01,0x95.toByte(),0x03,0x75,0x01,0x81.toByte(),0x02,
            0x95.toByte(),0x01,0x75,0x05,0x81.toByte(),0x01,0x05,0x01,0x09,0x30,0x09,0x31,0x09,0x38,
            0x15,0x81.toByte(),0x25,0x7F,0x75,0x08,0x95.toByte(),0x03,0x81.toByte(),0x06,0xC0.toByte(),0xC0.toByte(),
            0x05,0x01,0x09,0x06,0xA1.toByte(),0x01,0x85.toByte(),0x02,0x05,0x07,0x19,0xE0.toByte(),0x29,0xE7.toByte(),
            0x15,0x00,0x25,0x01,0x75,0x01,0x95.toByte(),0x08,0x81.toByte(),0x02,0x95.toByte(),0x01,0x75,0x08,0x81.toByte(),0x01,
            0x95.toByte(),0x06,0x75,0x08,0x15,0x00,0x25,0x65,0x05,0x07,0x19,0x00,0x29,0x65,0x81.toByte(),0x00,0xC0.toByte()
        )
    }
}
