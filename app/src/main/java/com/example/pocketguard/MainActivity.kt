package com.example.pocketguard

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private var isArmed = false

    private lateinit var tvSecurityStatus: TextView
    private lateinit var tvSecurityMessage: TextView
    private lateinit var tvThreatScore: TextView
    private lateinit var tvThreatStatus: TextView
    private lateinit var btnArm: Button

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

        // Find UI elements
        tvSecurityStatus = findViewById(R.id.tvSecurityStatus)
        tvSecurityMessage = findViewById(R.id.tvSecurityMessage)
        tvThreatScore = findViewById(R.id.tvThreatScore)
        tvThreatStatus = findViewById(R.id.tvThreatStatus)
        btnArm = findViewById(R.id.btnArm)

        // Arm / Disarm button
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

        tvSecurityStatus.text = "● PROTECTED"
        tvSecurityMessage.text =
            "Your phone is actively being monitored."

        tvThreatScore.text = "0 / 100"
        tvThreatStatus.text = "SAFE"

        btnArm.text = "🔓  DISARM DEVICE"
    }

    private fun disarmDevice() {

        isArmed = false

        tvSecurityStatus.text = "● DISARMED"
        tvSecurityMessage.text =
            "Your phone is currently not being monitored."

        tvThreatScore.text = "0 / 100"
        tvThreatStatus.text = "SAFE"

        btnArm.text = "🛡  ARM DEVICE"
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}