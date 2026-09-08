package com.example.pocketguard

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(),
    SensorMonitor.SensorMonitorListener {

    // =========================================================
    // SECURITY STATE
    // =========================================================

    private var isArmed = false
    private var isCalibrating = false
    private var isWarningActive = false

    private var selectedMode = SecurityMode.TABLE_SURFACE

    // =========================================================
    // CONTROLLERS
    // =========================================================

    private lateinit var sensorMonitor: SensorMonitor
    private lateinit var threatEngine: ThreatEngine
    private lateinit var alarmController: AlarmController

    private var calibrationTimer: CountDownTimer? = null
    private var countdownTimer: CountDownTimer? = null

    // =========================================================
    // ENVIRONMENT SENSOR SAMPLES
    // =========================================================

    private val proximitySamples = mutableListOf<Float>()
    private val lightSamples = mutableListOf<Float>()
    private val motionSamples = mutableListOf<Float>()

    // Latest readings
    private var latestProximity = 0f
    private var latestLight = 0f
    private var latestMotion = 0f

    // Sensor availability / received readings
    private var hasProximityReading = false
    private var hasLightReading = false
    private var hasMotionReading = false

    // =========================================================
    // MAIN UI
    // =========================================================

    private lateinit var tvSecurityStatus: TextView
    private lateinit var tvSecurityMessage: TextView
    private lateinit var tvThreatScore: TextView
    private lateinit var tvThreatStatus: TextView

    private lateinit var tvProximity: TextView
    private lateinit var tvLight: TextView
    private lateinit var tvMotion: TextView

    private lateinit var btnArm: Button

    // =========================================================
    // MODE SELECTION
    // =========================================================

    private lateinit var modeSelectionOverlay: View
    private lateinit var modeTable: View
    private lateinit var modePocket: View
    private lateinit var btnCancelMode: Button

    // =========================================================
    // THREAT WARNING
    // =========================================================

    private lateinit var threatWarningOverlay: View
    private lateinit var tvWarningTitle: TextView
    private lateinit var tvWarningMessage: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var btnCancelThreat: Button

    // =========================================================
    // ACTIVITY
    // =========================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        initializeViews()
        initializeControllers()
        setupClickListeners()
        updateInitialUI()
    }

    // =========================================================
    // INITIALIZE VIEWS
    // =========================================================

    private fun initializeViews() {

        tvSecurityStatus =
            findViewById(R.id.tvSecurityStatus)

        tvSecurityMessage =
            findViewById(R.id.tvSecurityMessage)

        tvThreatScore =
            findViewById(R.id.tvThreatScore)

        tvThreatStatus =
            findViewById(R.id.tvThreatStatus)

        tvProximity =
            findViewById(R.id.tvProximity)

        tvLight =
            findViewById(R.id.tvLight)

        tvMotion =
            findViewById(R.id.tvMotion)

        btnArm =
            findViewById(R.id.btnArm)

        modeSelectionOverlay =
            findViewById(R.id.modeSelectionOverlay)

        modeTable =
            findViewById(R.id.modeTable)

        modePocket =
            findViewById(R.id.modePocket)

        btnCancelMode =
            findViewById(R.id.btnCancelMode)

        threatWarningOverlay =
            findViewById(R.id.threatWarningOverlay)

        tvWarningTitle =
            findViewById(R.id.tvWarningTitle)

        tvWarningMessage =
            findViewById(R.id.tvWarningMessage)

        tvCountdown =
            findViewById(R.id.tvCountdown)

        btnCancelThreat =
            findViewById(R.id.btnCancelThreat)
    }

    // =========================================================
    // INITIALIZE CONTROLLERS
    // =========================================================

    private fun initializeControllers() {

        sensorMonitor =
            SensorMonitor(
                this,
                this
            )

        threatEngine =
            ThreatEngine()

        alarmController =
            AlarmController(this)
    }

    // =========================================================
    // CLICK LISTENERS
    // =========================================================

    private fun setupClickListeners() {

        btnArm.setOnClickListener {

            if (isArmed || isCalibrating) {
                disarmDevice()
            } else {
                showModeSelection()
            }
        }

        modeTable.setOnClickListener {

            selectedMode =
                SecurityMode.TABLE_SURFACE

            hideModeSelection()

            startProtectionSetup()
        }

        modePocket.setOnClickListener {

            selectedMode =
                SecurityMode.POCKET_BAG

            hideModeSelection()

            startProtectionSetup()
        }

        btnCancelMode.setOnClickListener {
            hideModeSelection()
        }

        btnCancelThreat.setOnClickListener {
            cancelThreatWarning()
        }
    }

    // =========================================================
    // INITIAL UI
    // =========================================================

    private fun updateInitialUI() {

        tvSecurityStatus.text =
            "Protection Off"

        tvSecurityMessage.text =
            "Your device is currently not protected."

        tvThreatScore.text =
            "0"

        tvThreatStatus.text =
            "SAFE"

        tvProximity.text =
            "--"

        tvLight.text =
            "--"

        tvMotion.text =
            "--"

        btnArm.text =
            "START PROTECTION"

        modeSelectionOverlay.visibility =
            View.GONE

        threatWarningOverlay.visibility =
            View.GONE
    }

    // =========================================================
    // MODE SELECTION
    // =========================================================

    private fun showModeSelection() {

        if (isArmed || isCalibrating) {
            return
        }

        modeSelectionOverlay.visibility =
            View.VISIBLE
    }

    private fun hideModeSelection() {

        modeSelectionOverlay.visibility =
            View.GONE
    }

    // =========================================================
    // START PROTECTION
    // =========================================================

    private fun startProtectionSetup() {

        if (isArmed || isCalibrating) {
            return
        }

        isCalibrating = true
        isWarningActive = false

        alarmController.stopAlarm()

        threatEngine.reset()

        threatEngine.startCalibration(
            selectedMode
        )

        proximitySamples.clear()
        lightSamples.clear()
        motionSamples.clear()

        latestProximity = 0f
        latestLight = 0f
        latestMotion = 0f

        hasProximityReading = false
        hasLightReading = false
        hasMotionReading = false

        updateSetupUI()

        sensorMonitor.startMonitoring()

        /*
         * -----------------------------------------------------
         * PHASE 1
         *
         * 4 seconds for the user to place the phone.
         * -----------------------------------------------------
         */

        calibrationTimer =
            object : CountDownTimer(
                4000L,
                1000L
            ) {

                override fun onTick(
                    millisUntilFinished: Long
                ) {

                    val seconds =
                        (millisUntilFinished / 1000L)
                            .toInt() + 1

                    tvSecurityStatus.text =
                        "Preparing Protection"

                    tvSecurityMessage.text =
                        when (selectedMode) {

                            SecurityMode.POCKET_BAG ->
                                "Place your phone in the pocket or bag and close it. Starting in ${seconds}s."

                            SecurityMode.TABLE_SURFACE ->
                                "Place your phone on the surface. Starting in ${seconds}s."
                        }

                    tvThreatStatus.text =
                        "CALIBRATING"

                    tvThreatScore.text =
                        "0"
                }

                override fun onFinish() {

                    startEnvironmentDetection()
                }
            }.start()
    }

    // =========================================================
    // ENVIRONMENT DETECTION
    // =========================================================

    private fun startEnvironmentDetection() {

        /*
         * IMPORTANT:
         *
         * The first 4 seconds were only setup time.
         *
         * Clear those samples.
         *
         * Now we start a fresh 5-second environment
         * observation period.
         */

        proximitySamples.clear()
        lightSamples.clear()
        motionSamples.clear()

        tvSecurityStatus.text =
            "Detecting Environment"

        tvSecurityMessage.text =
            "Keep the phone in position. Learning your protected environment..."

        tvThreatStatus.text =
            "DETECTING"

        tvThreatScore.text =
            "0"

        calibrationTimer =
            object : CountDownTimer(
                5000L,
                1000L
            ) {

                override fun onTick(
                    millisUntilFinished: Long
                ) {

                    val secondsLeft =
                        (millisUntilFinished / 1000L)
                            .toInt() + 1

                    tvSecurityStatus.text =
                        "Detecting Environment"

                    tvSecurityMessage.text =
                        "Keep the phone in position. Environment locks in ${secondsLeft}s."

                    tvThreatStatus.text =
                        "DETECTING"
                }

                override fun onFinish() {

                    finishEnvironmentDetection()
                }
            }.start()
    }

    // =========================================================
    // FINISH ENVIRONMENT DETECTION
    // =========================================================

    private fun finishEnvironmentDetection() {

        /*
         * -----------------------------------------------------
         * ROBUST SENSOR VALIDATION
         * -----------------------------------------------------
         *
         * We DON'T fail just because a sample list happens
         * to be empty.
         *
         * The screenshot already proved that the phone is
         * producing live sensor values.
         *
         * Therefore we use:
         *
         * 1. Average of collected samples, if available.
         * 2. Latest sensor value as fallback.
         */

        val baselineProximity =
            if (proximitySamples.isNotEmpty()) {
                proximitySamples.average().toFloat()
            } else {
                latestProximity
            }

        val baselineLight =
            if (lightSamples.isNotEmpty()) {
                lightSamples.average().toFloat()
            } else {
                latestLight
            }

        val baselineMotion =
            if (motionSamples.isNotEmpty()) {
                motionSamples.average().toFloat()
            } else {
                latestMotion
            }

        /*
         * At least one sensor must have produced a reading.
         *
         * We already know all three are working on the
         * user's phone, but this protects against a genuine
         * sensor failure.
         */
        val atLeastOneSensorAvailable =
            hasProximityReading ||
                    hasLightReading ||
                    hasMotionReading

        if (!atLeastOneSensorAvailable) {

            isCalibrating = false
            isArmed = false

            sensorMonitor.stopMonitoring()

            tvSecurityStatus.text =
                "Sensor Setup Failed"

            tvSecurityMessage.text =
                "PocketGuard could not receive any sensor readings. Please try again."

            tvThreatStatus.text =
                "SAFE"

            tvThreatScore.text =
                "0"

            btnArm.text =
                "START PROTECTION"

            return
        }

        /*
         * -----------------------------------------------------
         * ENVIRONMENT LOCK
         * -----------------------------------------------------
         */

        threatEngine.setBaseline(
            proximity = baselineProximity,
            light = baselineLight,
            motion = baselineMotion
        )

        /*
         * Environment is now permanently locked for
         * this protection session.
         *
         * It will NOT automatically adapt to the thief's
         * new environment.
         */

        isCalibrating = false
        isArmed = true

        tvSecurityStatus.text =
            "Protection Active"

        tvSecurityMessage.text =
            "Protected environment locked. PocketGuard is monitoring your device."

        tvThreatScore.text =
            "0"

        tvThreatStatus.text =
            "SAFE"

        btnArm.text =
            "STOP PROTECTION"

        updateSensorUI()
    }

    // =========================================================
    // SETUP UI
    // =========================================================

    private fun updateSetupUI() {

        tvSecurityStatus.text =
            "Preparing Protection"

        tvSecurityMessage.text =
            when (selectedMode) {

                SecurityMode.POCKET_BAG ->
                    "Place your phone in the pocket or bag and close it."

                SecurityMode.TABLE_SURFACE ->
                    "Place your phone on the surface."
            }

        tvThreatScore.text =
            "0"

        tvThreatStatus.text =
            "CALIBRATING"

        btnArm.text =
            "PREPARING..."
    }

    // =========================================================
    // PROXIMITY
    // =========================================================

    override fun onProximityChanged(
        value: Float
    ) {

        latestProximity = value
        hasProximityReading = true

        runOnUiThread {

            tvProximity.text =
                formatSensorValue(value)

            if (isCalibrating) {

                proximitySamples.add(value)

                return@runOnUiThread
            }

            if (!isArmed) {
                return@runOnUiThread
            }

            val result =
                threatEngine.updateProximity(value)

            updateThreatUI(result)
        }
    }

    // =========================================================
    // LIGHT
    // =========================================================

    override fun onLightChanged(
        value: Float
    ) {

        latestLight = value
        hasLightReading = true

        runOnUiThread {

            tvLight.text =
                "${formatSensorValue(value)} lx"

            if (isCalibrating) {

                lightSamples.add(value)

                return@runOnUiThread
            }

            if (!isArmed) {
                return@runOnUiThread
            }

            val result =
                threatEngine.updateLight(value)

            updateThreatUI(result)
        }
    }

    // =========================================================
    // MOTION
    // =========================================================

    override fun onMotionChanged(
        value: Float
    ) {

        latestMotion = value
        hasMotionReading = true

        runOnUiThread {

            tvMotion.text =
                formatSensorValue(value)

            if (isCalibrating) {

                motionSamples.add(value)

                return@runOnUiThread
            }

            if (!isArmed) {
                return@runOnUiThread
            }

            val result =
                threatEngine.updateMotion(value)

            updateThreatUI(result)
        }
    }

    // =========================================================
    // SENSOR UI
    // =========================================================

    private fun updateSensorUI() {

        tvProximity.text =
            formatSensorValue(latestProximity)

        tvLight.text =
            "${formatSensorValue(latestLight)} lx"

        tvMotion.text =
            formatSensorValue(latestMotion)
    }

    private fun formatSensorValue(
        value: Float
    ): String {

        return String.format(
            "%.1f",
            value
        )
    }

    // =========================================================
    // THREAT UI
    // =========================================================

    private fun updateThreatUI(
        result: ThreatEngine.ThreatResult
    ) {

        tvThreatScore.text =
            result.score.toString()

        tvThreatStatus.text =
            when (result.level) {

                ThreatEngine.ThreatLevel.SAFE ->
                    "SAFE"

                ThreatEngine.ThreatLevel.SUSPICIOUS ->
                    "SUSPICIOUS"

                ThreatEngine.ThreatLevel.HIGH_THREAT ->
                    "HIGH THREAT"
            }

        if (
            result.event ==
            ThreatEngine.DetectionEvent.REMOVAL_DETECTED
        ) {

            if (!isWarningActive) {

                startThreatWarning()
            }
        }
    }

    // =========================================================
    // THREAT WARNING
    // =========================================================

    private fun startThreatWarning() {

        if (isWarningActive) {
            return
        }

        isWarningActive = true

        tvWarningTitle.text =
            "Threat Detected"

        tvWarningMessage.text =
            "Unexpected environment change detected. Verify that you are the device owner."

        tvCountdown.text =
            "10"

        threatWarningOverlay.visibility =
            View.VISIBLE

        tvSecurityStatus.text =
            "Threat Detected"

        tvSecurityMessage.text =
            "Verification required. Alarm will activate if not verified."

        /*
         * 10-second verification period.
         */

        countdownTimer =
            object : CountDownTimer(
                10000L,
                1000L
            ) {

                override fun onTick(
                    millisUntilFinished: Long
                ) {

                    val seconds =
                        (millisUntilFinished / 1000L)
                            .coerceAtLeast(1L)

                    tvCountdown.text =
                        seconds.toString()
                }

                override fun onFinish() {

                    tvCountdown.text =
                        "0"

                    handleThreatConfirmed()
                }
            }.start()
    }

    // =========================================================
    // CONFIRMED THREAT
    // =========================================================

    private fun handleThreatConfirmed() {

        isWarningActive = false

        threatWarningOverlay.visibility =
            View.GONE

        tvSecurityStatus.text =
            "THEFT RESPONSE ACTIVE"

        tvSecurityMessage.text =
            "Unauthorized movement confirmed. Alarm activated."

        tvThreatStatus.text =
            "HIGH THREAT"

        /*
         * Alarm starts only after the complete
         * 10-second verification countdown.
         */

        alarmController.startAlarm()
    }

    // =========================================================
    // CANCEL / VERIFY
    // =========================================================

    private fun cancelThreatWarning() {

        countdownTimer?.cancel()
        countdownTimer = null

        isWarningActive = false

        alarmController.stopAlarm()

        threatWarningOverlay.visibility =
            View.GONE

        /*
         * Require a fresh environment detection.
         */
        disarmDevice()
    }

    // =========================================================
    // DISARM
    // =========================================================

    private fun disarmDevice() {

        calibrationTimer?.cancel()
        calibrationTimer = null

        countdownTimer?.cancel()
        countdownTimer = null

        alarmController.stopAlarm()

        sensorMonitor.stopMonitoring()

        threatEngine.reset()

        isArmed = false
        isCalibrating = false
        isWarningActive = false

        proximitySamples.clear()
        lightSamples.clear()
        motionSamples.clear()

        hasProximityReading = false
        hasLightReading = false
        hasMotionReading = false

        modeSelectionOverlay.visibility =
            View.GONE

        threatWarningOverlay.visibility =
            View.GONE

        tvSecurityStatus.text =
            "Protection Off"

        tvSecurityMessage.text =
            "Your device is currently not protected."

        tvThreatScore.text =
            "0"

        tvThreatStatus.text =
            "SAFE"

        tvProximity.text =
            "--"

        tvLight.text =
            "--"

        tvMotion.text =
            "--"

        btnArm.text =
            "START PROTECTION"
    }

    // =========================================================
    // DESTROY
    // =========================================================

    override fun onDestroy() {

        calibrationTimer?.cancel()
        countdownTimer?.cancel()

        alarmController.stopAlarm()

        sensorMonitor.stopMonitoring()

        super.onDestroy()
    }
}