package com.example.pocketguard

import kotlin.math.abs

class ThreatEngine {

    // =========================================================
    // THREAT LEVEL
    // =========================================================

    enum class ThreatLevel {
        SAFE,
        SUSPICIOUS,
        HIGH_THREAT
    }

    // =========================================================
    // DETECTION EVENT
    // =========================================================

    enum class DetectionEvent {
        NONE,
        REMOVAL_DETECTED
    }

    // =========================================================
    // RESULT
    // =========================================================

    data class ThreatResult(
        val score: Int,
        val level: ThreatLevel,
        val event: DetectionEvent
    )

    // =========================================================
    // STATE
    // =========================================================

    private var isCalibrated = false

    private var securityMode =
        SecurityMode.TABLE_SURFACE

    // =========================================================
    // PROTECTED ENVIRONMENT BASELINE
    // =========================================================

    private var baselineProximity = 0f
    private var baselineLight = 0f
    private var baselineMotion = 0f

    // =========================================================
    // CURRENT SENSOR VALUES
    // =========================================================

    private var currentProximity = 0f
    private var currentLight = 0f
    private var currentMotion = 0f

    // =========================================================
    // TABLE MODE EVIDENCE
    // =========================================================

    private var proximityEvidence = false
    private var lightEvidence = false
    private var motionEvidence = false

    // =========================================================
    // BAG MODE
    // =========================================================

    private var lightThreatDetected = false

    // Prevent repeated triggering
    private var removalAlreadyDetected = false

    // =========================================================
    // START CALIBRATION
    // =========================================================

    fun startCalibration(
        mode: SecurityMode
    ) {

        securityMode = mode

        isCalibrated = false

        removalAlreadyDetected = false

        baselineProximity = 0f
        baselineLight = 0f
        baselineMotion = 0f

        currentProximity = 0f
        currentLight = 0f
        currentMotion = 0f

        proximityEvidence = false
        lightEvidence = false
        motionEvidence = false

        lightThreatDetected = false
    }

    // =========================================================
    // LOCK PROTECTED ENVIRONMENT
    // =========================================================

    fun setBaseline(
        proximity: Float,
        light: Float,
        motion: Float
    ) {

        baselineProximity = proximity
        baselineLight = light
        baselineMotion = motion

        currentProximity = proximity
        currentLight = light
        currentMotion = motion

        /*
         * Environment is now officially locked.
         */
        isCalibrated = true

        /*
         * Reset all threat evidence.
         */
        proximityEvidence = false
        lightEvidence = false
        motionEvidence = false

        lightThreatDetected = false

        removalAlreadyDetected = false
    }

    // =========================================================
    // CALIBRATION STATUS
    // =========================================================

    fun isCalibrated(): Boolean {
        return isCalibrated
    }

    // =========================================================
    // PROXIMITY UPDATE
    // =========================================================

    fun updateProximity(
        value: Float
    ): ThreatResult {

        currentProximity = value

        return evaluate()
    }

    // =========================================================
    // LIGHT UPDATE
    // =========================================================

    fun updateLight(
        value: Float
    ): ThreatResult {

        currentLight = value

        return evaluate()
    }

    // =========================================================
    // MOTION UPDATE
    // =========================================================

    fun updateMotion(
        value: Float
    ): ThreatResult {

        currentMotion = value

        return evaluate()
    }

    // =========================================================
    // MAIN EVALUATION
    // =========================================================

    private fun evaluate(): ThreatResult {

        /*
         * Before environment is locked:
         *
         * NO theft detection.
         */
        if (!isCalibrated) {

            return ThreatResult(
                score = 0,
                level = ThreatLevel.SAFE,
                event = DetectionEvent.NONE
            )
        }

        /*
         * -----------------------------------------------------
         * TABLE / SURFACE MODE
         * -----------------------------------------------------
         */

        if (
            securityMode ==
            SecurityMode.TABLE_SURFACE
        ) {

            return evaluateTableMode()
        }

        /*
         * -----------------------------------------------------
         * POCKET / BAG MODE
         * -----------------------------------------------------
         */

        return evaluateBagMode()
    }

    // =========================================================
    // TABLE / SURFACE MODE
    // =========================================================

    private fun evaluateTableMode(): ThreatResult {

        detectTableProximityChange()

        detectTableLightChange()

        detectTableMotionChange()

        val score =
            calculateTableScore()

        val evidenceCount =
            countTableEvidence()

        /*
         * At least TWO independent sensors must
         * indicate an unexpected change.
         */
        val removalDetected =
            evidenceCount >= 2

        val event =
            if (
                removalDetected &&
                !removalAlreadyDetected
            ) {

                removalAlreadyDetected = true

                DetectionEvent.REMOVAL_DETECTED

            } else {

                DetectionEvent.NONE
            }

        val level =
            when {

                event ==
                        DetectionEvent.REMOVAL_DETECTED ->
                    ThreatLevel.HIGH_THREAT

                score >= 40 ->
                    ThreatLevel.SUSPICIOUS

                else ->
                    ThreatLevel.SAFE
            }

        return ThreatResult(
            score = score,
            level = level,
            event = event
        )
    }

    // =========================================================
    // TABLE PROXIMITY
    // =========================================================

    private fun detectTableProximityChange() {

        val difference =
            abs(
                currentProximity -
                        baselineProximity
            )

        /*
         * Significant proximity change.
         */
        if (difference >= 2f) {

            proximityEvidence = true
        }
    }

    // =========================================================
    // TABLE LIGHT
    // =========================================================

    private fun detectTableLightChange() {

        /*
         * If the original environment was very dark,
         * a large increase is suspicious.
         */
        if (baselineLight <= 1f) {

            if (currentLight > 20f) {

                lightEvidence = true
            }

            return
        }

        val ratio =
            currentLight /
                    baselineLight

        /*
         * Significant light transition.
         */
        if (
            ratio >= 2.5f ||
            ratio <= 0.4f
        ) {

            lightEvidence = true
        }
    }

    // =========================================================
    // TABLE MOTION
    // =========================================================

    private fun detectTableMotionChange() {

        val difference =
            abs(
                currentMotion -
                        baselineMotion
            )

        /*
         * Sudden movement from a normally stable
         * table position.
         */
        if (difference >= 3.0f) {

            motionEvidence = true
        }
    }

    // =========================================================
    // TABLE SCORE
    // =========================================================

    private fun calculateTableScore(): Int {

        var score = 0

        if (proximityEvidence) {

            score += 40
        }

        if (lightEvidence) {

            score += 30
        }

        if (motionEvidence) {

            score += 30
        }

        return score.coerceIn(
            0,
            100
        )
    }

    // =========================================================
    // TABLE EVIDENCE COUNT
    // =========================================================

    private fun countTableEvidence(): Int {

        var count = 0

        if (proximityEvidence) {
            count++
        }

        if (lightEvidence) {
            count++
        }

        if (motionEvidence) {
            count++
        }

        return count
    }

    // =========================================================
    // POCKET / BAG MODE
    // =========================================================

    private fun evaluateBagMode(): ThreatResult {

        /*
         * IMPORTANT:
         *
         * In Bag Mode we DO NOT use motion as
         * theft evidence.
         *
         * Bus movement
         * Walking
         * Running
         * Bag swinging
         * Phone rotation
         *
         * should NOT automatically trigger theft.
         */

        val lightChange =
            detectBagLightChange()

        /*
         * Light is the PRIMARY detection signal.
         *
         * Motion and proximity are deliberately
         * ignored for the final theft decision.
         */

        val score =
            if (lightChange) {
                100
            } else {
                0
            }

        val event =
            if (
                lightChange &&
                !removalAlreadyDetected
            ) {

                removalAlreadyDetected = true

                DetectionEvent.REMOVAL_DETECTED

            } else {

                DetectionEvent.NONE
            }

        val level =
            when {

                event ==
                        DetectionEvent.REMOVAL_DETECTED ->
                    ThreatLevel.HIGH_THREAT

                lightChange ->
                    ThreatLevel.SUSPICIOUS

                else ->
                    ThreatLevel.SAFE
            }

        return ThreatResult(
            score = score,
            level = level,
            event = event
        )
    }

    // =========================================================
    // BAG LIGHT DETECTION
    // =========================================================

    private fun detectBagLightChange(): Boolean {

        /*
         * Protected environment light.
         *
         * Example:
         *
         * Bag closed:
         * 3 - 10 lux
         *
         * Bag opened / phone exposed:
         * significantly higher light
         */

        if (baselineLight <= 1f) {

            /*
             * Very dark protected environment.
             *
             * A jump above 20 lux is considered
             * significant.
             */
            if (currentLight >= 20f) {

                lightThreatDetected = true
            }

            return lightThreatDetected
        }

        val ratio =
            currentLight /
                    baselineLight

        /*
         * Light must become substantially brighter
         * than the protected environment.
         *
         * 2.5x or more = suspicious exposure.
         */
        if (ratio >= 2.5f) {

            lightThreatDetected = true
        }

        return lightThreatDetected
    }

    // =========================================================
    // RESET
    // =========================================================

    fun reset() {

        isCalibrated = false

        removalAlreadyDetected = false

        baselineProximity = 0f
        baselineLight = 0f
        baselineMotion = 0f

        currentProximity = 0f
        currentLight = 0f
        currentMotion = 0f

        proximityEvidence = false
        lightEvidence = false
        motionEvidence = false

        lightThreatDetected = false
    }
}