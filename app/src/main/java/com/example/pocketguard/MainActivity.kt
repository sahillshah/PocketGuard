package com.example.pocketguard

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity(),
    SensorMonitor.SensorMonitorListener {

    private var isArmed = false

    private lateinit var tvSecurityStatus: TextView
    private lateinit var tvSecurityMessage: TextView
    private lateinit var tvThreatScore: TextView
    private lateinit var tvThreatStatus: TextView

    private lateinit var tvProximity: TextView
    private lateinit var tvLight: TextView
    private lateinit var tvMotion: TextView

    private lateinit var btnArm: Button
    private lateinit var threatProgress: ProgressBar

    private lateinit var sensorMonitor: SensorMonitor
    private lateinit var threatEngine: ThreatEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val mainView = findViewById<android.view.View>(R.id.main)

        ViewCompat.setOnApplyWindowInsetsListener(mainView) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                dpToPx(20) + systemBars.left,
                dpToPx(20) + systemBars.top,
                dpToPx(20) + systemBars.right,
                dpToPx(20) + systemBars.bottom
            )

            insets
        }

        tvSecurityStatus = findViewById(R.id.tvSecurityStatus)
        tvSecurityMessage = findViewById(R.id.tvSecurityMessage)

        tvThreatScore = findViewById(R.id.tvThreatScore)
        tvThreatStatus = findViewById(R.id.tvThreatStatus)

        tvProximity = findViewById(R.id.tvProximity)
        tvLight = findViewById(R.id.tvLight)
        tvMotion = findViewById(R.id.tvMotion)

        btnArm = findViewById(R.id.btnArm)
        threatProgress = findViewById(R.id.threatProgress)

        sensorMonitor = SensorMonitor(
            this,
            this
        )

        threatEngine = ThreatEngine()

        btnArm.setOnClickListener {
            if (isArmed) {
                disarmDevice()
            } else {
                armDevice()
            }
        }
    }

    private fun armDevice() {
        isArmed = true

        threatEngine.reset()

        tvSecurityStatus.text = "● PROTECTED"
        tvSecurityStatus.setTextColor(
            Color.rgb(53, 208, 127)
        )

        tvSecurityMessage.text =
            "Your phone is actively being monitored."

        tvThreatScore.text = "0 / 100"

        tvThreatStatus.text = "SAFE"
        tvThreatStatus.setTextColor(
            Color.rgb(53, 208, 127)
        )

        threatProgress.progress = 0

        btnArm.text = "🔓  STOP PROTECTION"

        sensorMonitor.startMonitoring()

        tvProximity.text = "ACTIVE"
        tvLight.text = "ACTIVE"
        tvMotion.text = "ACTIVE"
    }

    private fun disarmDevice() {
        isArmed = false

        sensorMonitor.stopMonitoring()
        threatEngine.reset()

        tvSecurityStatus.text = "● DISARMED"
        tvSecurityStatus.setTextColor(
            Color.rgb(245, 247, 250)
        )

        tvSecurityMessage.text =
            "Your device is not currently being monitored."

        tvThreatScore.text = "0 / 100"

        tvThreatStatus.text = "SAFE"
        tvThreatStatus.setTextColor(
            Color.rgb(53, 208, 127)
        )

        threatProgress.progress = 0

        btnArm.text = "🛡  START PROTECTION"

        tvProximity.text = "READY"
        tvLight.text = "READY"
        tvMotion.text = "READY"
    }

    override fun onProximityChanged(value: Float) {

        runOnUiThread {

            tvProximity.text =
                String.format("%.1f cm", value)

            if (isArmed) {

                val result =
                    threatEngine.updateProximity(value)

                updateThreatUI(
                    result.score,
                    result.level
                )
            }
        }
    }

    override fun onLightChanged(value: Float) {

        runOnUiThread {

            tvLight.text =
                String.format("%.0f lux", value)

            if (isArmed) {

                val result =
                    threatEngine.updateLight(value)

                updateThreatUI(
                    result.score,
                    result.level
                )
            }
        }
    }

    override fun onMotionChanged(value: Float) {

        runOnUiThread {

            tvMotion.text =
                String.format("%.1f m/s²", value)

            if (isArmed) {

                val result =
                    threatEngine.updateMotion(value)

                updateThreatUI(
                    result.score,
                    result.level
                )
            }
        }
    }

    private fun updateThreatUI(
        score: Int,
        level: ThreatEngine.ThreatLevel
    ) {

        tvThreatScore.text =
            "$score / 100"

        threatProgress.progress = score

        when (level) {

            ThreatEngine.ThreatLevel.SAFE -> {

                tvThreatStatus.text = "SAFE"

                tvThreatStatus.setTextColor(
                    Color.rgb(53, 208, 127)
                )
            }

            ThreatEngine.ThreatLevel.SUSPICIOUS -> {

                tvThreatStatus.text = "SUSPICIOUS"

                tvThreatStatus.setTextColor(
                    Color.rgb(255, 184, 77)
                )
            }

            ThreatEngine.ThreatLevel.HIGH_THREAT -> {

                tvThreatStatus.text = "HIGH THREAT"

                tvThreatStatus.setTextColor(
                    Color.rgb(255, 92, 108)
                )
            }
        }
    }

    override fun onDestroy() {

        sensorMonitor.stopMonitoring()

        super.onDestroy()
    }

    private fun dpToPx(dp: Int): Int {

        return (
                dp * resources.displayMetrics.density
                ).toInt()
    }
}