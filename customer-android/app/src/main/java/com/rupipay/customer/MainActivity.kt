package com.rupipay.customer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val navy = Color.rgb(8, 16, 30)
    private val gold = Color.rgb(246, 196, 69)
    private val white = Color.rgb(244, 248, 255)
    private val muted = Color.rgb(177, 194, 216)
    private lateinit var root: LinearLayout
    private var batteryStatusView: TextView? = null
    private var batteryRequestInFlight = false
    private var permissionStatusView: TextView? = null
    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        DiagnosticLog.record("SMS permission result: ${if (granted) "granted" else "denied"}")
        permissionStatusView?.text = if (granted)
            "SMS permission: Allowed ✓. Now tick consent and register device."
        else
            "SMS permission not granted. Tap Grant SMS Permission and choose Allow."
        if (granted) Toast.makeText(this, "SMS permission allowed.", Toast.LENGTH_SHORT).show()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panelBg() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.rgb(30, 48, 74), Color.rgb(13, 24, 41))
    ).apply { cornerRadius = dp(20).toFloat(); setStroke(dp(1), Color.rgb(55, 78, 108)) }
    private fun label(value: String, size: Float = 15f, color: Int = white, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(17), dp(18), dp(17))
        background = panelBg()
        elevation = dp(7).toFloat()
        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, dp(10), 0, dp(10))
        layoutParams = p
    }
    private fun field(hintText: String, password: Boolean = false) = EditText(this).apply {
        hint = hintText
        setHintTextColor(Color.rgb(137, 157, 184))
        setTextColor(white)
        textSize = 16f
        setSingleLine(true)
        if (password) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.rgb(8, 19, 35), Color.rgb(15, 30, 49))
        ).apply { cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.rgb(66, 91, 121)) }
        setPadding(dp(14), dp(10), dp(14), dp(10))
        val p = LinearLayout.LayoutParams(-1, dp(54))
        p.setMargins(0, dp(6), 0, dp(6))
        layoutParams = p
    }
    private fun actionButton(title: String, primary: Boolean = true, action: () -> Unit) =
        Button(this).apply {
            text = title
            textSize = 15f
            isAllCaps = false
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (primary) Color.rgb(25, 29, 35) else white)
            background = if (primary)
                GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(255, 229, 153), gold, Color.rgb(164, 109, 0)))
                    .apply { cornerRadius = dp(13).toFloat(); setStroke(dp(1), Color.rgb(255, 237, 184)) }
            else
                GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(51, 76, 108), Color.rgb(25, 42, 65)))
                    .apply { cornerRadius = dp(13).toFloat(); setStroke(dp(1), Color.rgb(78, 103, 135)) }
            elevation = dp(4).toFloat()
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { action() }
        }
    private fun addButton(parent: LinearLayout, title: String, primary: Boolean = true, action: () -> Unit) {
        val b = actionButton(title, primary, action)
        val p = LinearLayout.LayoutParams(-1, dp(52))
        p.setMargins(0, dp(6), 0, dp(6))
        parent.addView(b, p)
    }
    private fun hasValidatedInternet(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val n = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(n) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    private val heartbeatTask = object : Runnable {
        override fun run() {
            val p = getSharedPreferences("rupi", 0)
            val token = p.getString("access", null)
            val device = p.getString("device", null)
            if (token != null && device != null && p.getBoolean("consent", false)) {
                Thread {
                    try {
                        val smsOk = ContextCompat.checkSelfPermission(
                            this@MainActivity, Manifest.permission.RECEIVE_SMS
                        ) == PackageManager.PERMISSION_GRANTED
                        Api.heartbeat(token, device, hasValidatedInternet(), smsOk)
                    } catch (_: Exception) { }
                }.start()
            }
            handler.postDelayed(this, 45_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiagnosticLog.init(this)
        val previousCrashHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            DiagnosticLog.record("Uncaught app crash on thread ${thread.name}", error)
            if (previousCrashHandler != null) previousCrashHandler.uncaughtException(thread, error)
            else android.os.Process.killProcess(android.os.Process.myPid())
        }
        DiagnosticLog.record("MainActivity onCreate")
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.systemUiVisibility = 0
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 16, 30), Color.rgb(15, 29, 48), Color.rgb(7, 13, 24))
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        setContentView(scroll)
        val access = getSharedPreferences("rupi", 0).getString("access", null)
        if (access != null) showConsent(access) else showLogin()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private fun header(subtitle: String) {
        val brand = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mark = TextView(this).apply {
            text = "₹"
            textSize = 31f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(31, 39, 48))
            setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(255, 229, 153), gold, Color.rgb(164, 109, 0))
            ).apply { cornerRadius = dp(16).toFloat(); setStroke(dp(1), Color.rgb(255, 237, 184)) }
            elevation = dp(8).toFloat()
        }
        brand.addView(mark, LinearLayout.LayoutParams(dp(58), dp(58)))
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13), 0, 0, 0) }
        words.addView(label("RUPI PAY", 25f, white, true))
        words.addView(label(subtitle, 12f, muted, true))
        brand.addView(words)
        root.addView(brand)
        val divider = View(this).apply { setBackgroundColor(Color.rgb(66, 91, 121)) }
        val p = LinearLayout.LayoutParams(-1, dp(1)); p.setMargins(0, dp(18), 0, dp(12))
        root.addView(divider, p)
    }

    private fun showLogin() {
        root.removeAllViews()
        header("CUSTOMER ACCOUNT • SECURE ACCESS")
        val panel = card()
        root.addView(panel)
        panel.addView(label("Welcome Back", 23f, white, true))
        panel.addView(label("Sign in using the Customer ID and password provided by your RUPI PAY Admin.", 14f, muted))
        val customerId = field("Customer ID")
        val password = field("Password", true)
        panel.addView(customerId)
        panel.addView(password)
        val status = label("Your account details are verified securely.", 13f, muted)
        panel.addView(status)
        addButton(panel, "Login Securely") {
            val id = customerId.text.toString().trim().uppercase()
            val pass = password.text.toString()
            if (id.isBlank() || pass.isBlank()) { status.text = "Enter Customer ID and password."; return@addButton }
            status.text = "Signing in…"
            Thread {
                try {
                    val data = Api.login(id, pass)
                    runOnUiThread {
                        if (data.optBoolean("success")) {
                            Api.save(this, data.getString("access_token"), data.getString("refresh_token"), "")
                            showConsent(data.getString("access_token"))
                        } else status.text = data.optString("error", "Login failed")
                    }
                } catch (e: Exception) { runOnUiThread { status.text = e.message ?: "Login failed" } }
            }.start()
        }
        val footer = label("Protected customer access • RUPI PAY", 12f, muted)
        footer.gravity = Gravity.CENTER
        root.addView(footer)
    }

    private fun enableBackgroundProtection() {
        // SMS_RECEIVED is delivered directly to SmsReceiver by Android.
        // Avoid a persistent specialUse foreground service: the device's
        // Android 16 policy rejects this service and crashes the process.
        // The receiver forwards consented SMS independently.
        HeartbeatScheduler.schedule(this)
        HeartbeatScheduler.sendNow(this)
        DiagnosticLog.record("Background SMS receiver and periodic heartbeat scheduled")
        Toast.makeText(this, "Background SMS reception and heartbeat scheduled.", Toast.LENGTH_SHORT).show()
        updateBatteryStatus()
    }

    private fun updateBatteryStatus() {
        if (Build.VERSION.SDK_INT < 23) {
            batteryStatusView?.text = "Battery optimization: Not required on this Android version."
            return
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        batteryStatusView?.text = if (pm.isIgnoringBatteryOptimizations(packageName))
            "Battery protection: Allowed ✓"
        else
            "Battery protection: Not allowed yet. Tap the button below to open Android permission."
    }

    private fun requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT < 23) {
            updateBatteryStatus()
            return
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            updateBatteryStatus()
            Toast.makeText(this, "Battery permission is already allowed.", Toast.LENGTH_SHORT).show()
            return
        }
        if (batteryRequestInFlight) return
        batteryRequestInFlight = true
        val prefs = getSharedPreferences("rupi", 0)
        try {
            if (prefs.getBoolean("battery_request_attempted", false)) {
                // Android's one-time request was already shown; take the user to
                // the system battery-optimization list instead of repeating it.
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } else {
                prefs.edit().putBoolean("battery_request_attempted", true).apply()
                startActivity(Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                ))
            }
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        batteryRequestInFlight = false
        updateBatteryStatus()
    }

    @Deprecated("Deprecated in Android API; retained for compatibility with current permission flow")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 31) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECEIVE_SMS
            ) == PackageManager.PERMISSION_GRANTED
            permissionStatusView?.text = if (granted)
                "SMS permission: Allowed ✓. Now tick consent and register device."
            else
                "SMS permission not granted. Tap Grant SMS Permission and choose Allow."
            if (granted) Toast.makeText(this, "SMS permission allowed.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runConnectionTest(token: String, resultView: TextView, testButton: Button) {
        val prefs = getSharedPreferences("rupi", 0)
        val device = prefs.getString("device", null)
        val consentActive = prefs.getBoolean("consent", false)
        val smsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        if (device.isNullOrBlank() || !consentActive) { resultView.text = "TEST FAILED • Register device and give SMS consent first."; return }
        if (!smsGranted) { resultView.text = "TEST FAILED • SMS permission is not granted."; return }
        testButton.isEnabled = false
        resultView.text = "Testing server connection and SMS forwarding…"
        Thread {
            try {
                val heartbeat = Api.heartbeat(token, device, hasValidatedInternet(), smsGranted)
                if (!heartbeat.optBoolean("success", false)) {
                    runOnUiThread { resultView.text = "SERVER TEST FAILED • " + heartbeat.optString("error", "Server did not confirm connection."); testButton.isEnabled = true }
                    return@Thread
                }
                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).format(java.util.Date())
                val forwarded = Api.forward(token, device, "RUPI_PAY_TEST", "RUPI PAY TEST MESSAGE - synthetic test only", stamp)
                runOnUiThread {
                    resultView.text = if (forwarded.optBoolean("success", false)) "SUCCESS ✓ Server connected. Synthetic test message reached the SMS receive endpoint. Real SMS forwarding is ready while permission and consent remain enabled." else "SERVER CONNECTED ✓ but SMS FORWARD TEST FAILED • " + forwarded.optString("error", "Server did not confirm test message.")
                    testButton.isEnabled = true
                }
            } catch (e: Exception) { runOnUiThread { resultView.text = "TEST FAILED • " + (e.message ?: "Could not reach server."); testButton.isEnabled = true } }
        }.start()
    }
    private fun showConsent(token: String) {
        root.removeAllViews()
        header("CUSTOMER DEVICE • CONNECTION SETUP")
        val panel = card()
        root.addView(panel)
        panel.addView(label("Device Setup & Consent", 22f, white, true))
        panel.addView(label("SMS forwarding starts only after you grant SMS permission and explicitly agree. Sensitive codes must not be forwarded.", 14f, muted))
        val status = label("Device not registered yet.", 13f, gold, true)
        panel.addView(status)
        val existing = getSharedPreferences("rupi", 0).getBoolean("consent", false)
        if (existing) {
            HeartbeatScheduler.schedule(this)
            // Do not start a foreground service while rebuilding the screen.
            // On some Android/OEM builds this automatic launch can crash or
            // repeatedly kill the app when the customer reopens it.
            status.text = "Consent active • Tap Enable 24×7 Background Service when ready"
        }
        val consent = CheckBox(this).apply {
            text = "I consent to forwarding permitted SMS messages to my RUPI PAY account"
            textSize = 14f
            setTextColor(white)
            buttonTintList = android.content.res.ColorStateList.valueOf(gold)
            setPadding(0, dp(8), 0, dp(8))
        }
        panel.addView(consent)
        val permissionStatus = label(
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
                "SMS permission: Already allowed ✓"
            else "SMS permission: Required for forwarding",
            13f, gold, true
        )
        permissionStatusView = permissionStatus
        panel.addView(permissionStatus)
        addButton(panel, "Grant SMS Permission", false) {
            try {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED) {
                    permissionStatus.text = "SMS permission: Already allowed ✓"
                } else {
                    DiagnosticLog.record("SMS permission request launched")
                    smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                }
            } catch (e: Exception) {
                permissionStatus.text = "Could not open permission dialog. Please try again."
            }
        }
        addButton(panel, "Agree & Register This Device") {
            if (!consent.isChecked) { status.text = "Please tick the consent box first."; return@addButton }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
                status.text = "Grant SMS permission first."; return@addButton
            }
            status.text = "Registering device securely…"
            Thread {
                try {
                    val androidId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
                    val data = Api.enroll(token, androidId, Build.MODEL, Build.VERSION.RELEASE)
                    runOnUiThread {
                        if (data.optBoolean("success")) {
                            getSharedPreferences("rupi", 0).edit()
                                .putString("device", data.getString("device_id"))
                                .putBoolean("consent", true).apply()
                            status.text = "Device registered • SMS consent active"
                            enableBackgroundProtection()
                        } else status.text = data.toString()
                    }
                } catch (e: Exception) { runOnUiThread { status.text = e.message ?: "Device registration failed" } }
            }.start()
        }
        val batteryStatus = label("Battery protection status will appear here.", 13f, gold, true)
        batteryStatusView = batteryStatus
        panel.addView(batteryStatus)
        addButton(panel, "Allow Background Battery Access", false) {
            requestBatteryOptimization()
        }
        addButton(panel, "Enable Background SMS Reception", false) {
            enableBackgroundProtection()
            status.text = "SMS receiver is ready. Android delivers incoming SMS to the app when permitted."
        }
        val testResult = label("Connection test has not been run yet.", 13f, gold, true)
        panel.addView(testResult)
        lateinit var testButton: Button
        testButton = actionButton("TEST SERVER & SMS FORWARDING", true) { runConnectionTest(token, testResult, testButton) }
        val testParams = LinearLayout.LayoutParams(-1, dp(52))
        testParams.setMargins(0, dp(6), 0, dp(6))
        panel.addView(testButton, testParams)
        updateBatteryStatus()
        addButton(panel, "Copy Diagnostics (no SMS content)", false) {
            val report = "RUPI PAY diagnostics\nAndroid " + Build.VERSION.RELEASE +
                " / " + Build.MODEL + "\n" + DiagnosticLog.read(this)
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("RUPI PAY diagnostics", report))
            Toast.makeText(this, "Diagnostics copied. Paste them into this chat.", Toast.LENGTH_LONG).show()
        }
        addButton(panel, "Logout", false) {
            stopService(Intent(this, SmsForwardService::class.java))
            HeartbeatScheduler.cancel(this)
            getSharedPreferences("rupi", 0).edit().clear().apply()
            showLogin()
        }
        val note = card()
        root.addView(note)
        note.addView(label("Connection & Safety", 16f, gold, true))
        note.addView(label("Keep notifications enabled. Battery settings improve background reliability, but Android may still stop apps after Force Stop.", 13f, muted))
    }
}
