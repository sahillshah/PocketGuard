package com.example.pocketguard

class ThreatEngine {

    enum class ThreatLevel {
        SAFE,
        SUSPICIOUS,
        HIGH_THREAT
    }

    data class ThreatResult(
        val score: Int,
        val level: ThreatLevel
    )

    private var proximityScore = 0
    private var lightScore = 0
    private var motionScore = 0

    fun updateProximity(value: Float): ThreatResult {
        proximityScore = calculateProximityScore(value)
        return calculateThreat()
    }

    fun updateLight(value: Float): ThreatResult {
        lightScore = calculateLightScore(value)
        return calculateThreat()
    }

    fun updateMotion(value: Float): ThreatResult {
        motionScore = calculateMotionScore(value)
        return calculateThreat()
    }

    private fun calculateProximityScore(value: Float): Int {
        return if (value <= 3f) {
            30
        } else {
            0
        }
    }

    private fun calculateLightScore(value: Float): Int {
        return if (value < 10f) {
            25
        } else {
            0
        }
    }

    private fun calculateMotionScore(value: Float): Int {
        return if (value > 13f) {
            25
        } else {
            0
        }
    }

    private fun calculateThreat(): ThreatResult {

        val score = (
                proximityScore +
                        lightScore +
                        motionScore
                ).coerceIn(0, 100)

        val level = when {
            score <= 30 -> ThreatLevel.SAFE
            score <= 60 -> ThreatLevel.SUSPICIOUS
            else -> ThreatLevel.HIGH_THREAT
        }

        return ThreatResult(
            score = score,
            level = level
        )
    }

    fun reset() {
        proximityScore = 0
        lightScore = 0
        motionScore = 0
    }
}