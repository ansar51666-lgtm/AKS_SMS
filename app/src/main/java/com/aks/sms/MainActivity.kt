

package com.aks.sms

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity() {

    private lateinit var numbers: EditText
    private lateinit var message: EditText
    private lateinit var delay: EditText
    private lateinit var sim: Spinner
    private lateinit var report: TextView
    private lateinit var progress: ProgressBar
    private lateinit var start: MaterialButton

    private val executor = Executors.newSingleThreadExecutor()
    private val stopped = AtomicBoolean(false)
    private var running = false
    private var simIds = emptyList<Int>()

    private val filePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let {
                try {
                    val text = contentResolver.openInputStream(it)
                        ?.bufferedReader()?.use { reader -> reader.readText() }
                    numbers.append("\n" + text.orEmpty())
                    report.text = "Numbers imported. Review before sending."
                } catch (_: Exception) {
                    report.text = "File import failed."
                }
            }
        }

    private val permissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (it[Manifest.permission.SEND_SMS] == true) {
                beginSending()
            } else {
                report.text = "SMS permission required."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createInterface()
        loadSims()
    }

    private fun createInterface() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(0xFF0A1530.toInt())

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 25, 24, 25)
        }

        scroll.addView(layout)
        setContentView(scroll)

        val heading = TextView(this).apply {
            text = "AKS SMS 3D\nCUSTOMER MESSAGING"
            textSize = 27f
            setTextColor(0xFF55D9FF.toInt())
            setTypeface(null, 1)
            setPadding(0, 0, 0, 25)
        }
        layout.addView(heading)

        layout.addView(label("ADD CUSTOMER NUMBERS"))

        numbers = edit("One number per line")
        numbers.minLines = 5
        layout.addView(numbers)

        val import = button("IMPORT TXT / CSV")
        layout.addView(import)
        import.setOnClickListener {
            filePicker.launch(
                arrayOf("text/plain", "text/csv", "text/comma-separated-values")
            )
        }

        layout.addView(label("TYPE YOUR SMS"))

        message = edit("Write your approved SMS here")
        message.minLines = 4
        layout.addView(message)

        layout.addView(label("SELECT SIM"))

        sim = Spinner(this)
        layout.addView(sim)

        layout.addView(label("SMS DELAY (SECONDS)"))

        delay = edit("Minimum 30 seconds")
        delay.setText("30")
        layout.addView(delay)

        layout.addView(label("LIVE SENDING REPORT"))

        report = label("Ready")
        layout.addView(report)

        progress = ProgressBar(
            this, null,
            android.R.attr.progressBarStyleHorizontal
        )
        progress.max = 100
        layout.addView(progress)

        start = button("START SENDING")
        layout.addView(start)

        val stop = button("STOP SENDING")
        layout.addView(stop)

        start.setOnClickListener {
            checkPermissions()
        }

        stop.setOnClickListener {
            stopped.set(true)
            report.text = "Stopping..."
        }

        layout.addView(
            label("AKS TECHNOLOGY • Use only opted-in customer numbers.")
        )
    }

    private fun edit(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            setHintTextColor(0xFF9EB5D5.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            setPadding(15, 15, 15, 15)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF203858.toInt())
                cornerRadius = 18f
            }
        }
    }

    private fun label(value: String): TextView {
        return TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 12, 0, 12)
        }
    }

    private fun button(value: String): MaterialButton {
        return MaterialButton(this).apply {
            text = value
            cornerRadius = 18
            setTextColor(0xFFFFFFFF.toInt())
        }
    }

    private fun loadSims() {
        try {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_PHONE_STATE
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                val manager =
                    getSystemService(TELEPHONY_SUBSCRIPTION_SERVICE)
                            as SubscriptionManager

                val active = manager.activeSubscriptionInfoList ?: emptyList()

                simIds = active.map { it.subscriptionId }

                val names = active.mapIndexed { index, info ->
                    "SIM ${index + 1} - ${info.carrierName}"
                }

                sim.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    if (names.isEmpty()) listOf("Default SIM") else names
                )
            } else {
                sim.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf("Default SIM")
                )
            }
        } catch (_: Exception) {
            sim.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("Default SIM")
            )
        }
    }

    private fun checkPermissions() {
        if (numbers.text.isNullOrBlank() ||
            message.text.isNullOrBlank()
        ) {
            report.text = "Add numbers and message first."
            return
        }

        val seconds = delay.text.toString().toLongOrNull() ?: 30L

        if (seconds < 30) {
            report.text = "Minimum delay is 30 seconds."
            return
        }

        val permissions = arrayOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE
        )

        if (permissions.any {
                ContextCompat.checkSelfPermission(this, it) !=
                        PackageManager.PERMISSION_GRANTED
            }) {
            permissionRequest.launch(permissions)
        } else {
            loadSims()
            beginSending()
        }
    }

    private fun beginSending() {
        if (running) return

        val list = numbers.text.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        if (list.isEmpty()) {
            report.text = "No numbers found."
            return
        }

        val sms = message.text.toString().trim()
        val seconds = (delay.text.toString().toLongOrNull() ?: 30L)
            .coerceAtLeast(30L)

        val subId = simIds.getOrNull(sim.selectedItemPosition)

        running = true
        stopped.set(false)
        start.isEnabled = false
        progress.progress = 0

        report.text = "Sending started..."

        executor.execute {
            var submitted = 0
            var failed = 0

            for ((index, raw) in list.withIndex()) {

                if (stopped.get()) break

                val number = raw.replace(Regex("[\\s()-]"), "")

                if (!number.matches(Regex("^\\+?[0-9]{8,15}$"))) {
                    failed++
                } else {
                    try {
                        if (ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.SEND_SMS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            throw SecurityException("SMS permission missing")
                        }

                        val manager = if (subId != null) {
                            SmsManager.getSmsManagerForSubscriptionId(subId)
                        } else {
                            SmsManager.getDefault()
                        }

                        val intent = Intent("com.aks.sms.SMS_SENT")

                        val pending = PendingIntent.getBroadcast(
                            this,
                            index,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or
                                    PendingIntent.FLAG_IMMUTABLE
                        )

                        manager.sendTextMessage(
                            number,
                            null,
                            sms,
                            pending,
                            null
                        )

                        submitted++

                    } catch (_: Exception) {
                        failed++
                    }
                }

                runOnUiThread {
                    progress.progress =
                        ((index + 1) * 100) / list.size

                    report.text =
                        "Processed: ${index + 1}/${list.size}\n" +
                        "Submitted: $submitted\n" +
                        "Failed: $failed"
                }

                if (index < list.lastIndex && !stopped.get()) {
                    try {
                        Thread.sleep(seconds * 1000L)
                    } catch (_: InterruptedException) {
                        stopped.set(true)
                        break
                    }
                }
            }

            runOnUiThread {
                running = false
                start.isEnabled = true

                report.text =
                    "Finished / Stopped\n" +
                    "Submitted: $submitted\n" +
                    "Failed: $failed"
            }
        }
    }

    override fun onDestroy() {
        stopped.set(true)
        executor.shutdownNow()
        super.onDestroy()
    }
}
