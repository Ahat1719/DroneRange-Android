package com.dronerange.app.data

data class RangeEstimate(
    val oneWayKm: Double,
    val returnSafeRadiusKm: Double,
    val usableMinutes: Double
)

/**
 * Simplified planning estimate only.
 * Endurance is split into outbound + return flight, with a configurable reserve.
 * This is not a guarantee of link range, battery performance, or legal permission.
 */
object RangeCalculator {
    fun estimate(
        enduranceMinutes: Int,
        speedKmh: Double,
        reservePercent: Int = 30,
        windPenaltyPercent: Int = 0
    ): RangeEstimate {
        val reserve = reservePercent.coerceIn(10, 70) / 100.0
        val windPenalty = windPenaltyPercent.coerceIn(0, 60) / 100.0
        val usableMinutes = enduranceMinutes * (1.0 - reserve)
        val effectiveSpeed = speedKmh * (1.0 - windPenalty)
        val oneWay = effectiveSpeed * (usableMinutes / 60.0) / 2.0
        return RangeEstimate(
            oneWayKm = oneWay.coerceAtLeast(0.0),
            returnSafeRadiusKm = oneWay.coerceAtLeast(0.0),
            usableMinutes = usableMinutes
        )
    }
}
