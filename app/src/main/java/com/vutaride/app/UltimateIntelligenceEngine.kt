package com.vutaride.app

import kotlin.math.*

/** Offline-first 6.1 domain policies. External services and sensor data are never fabricated. */
object UltimateIntelligenceEngine {
    data class TrackSample(
        val latitude: Double, val longitude: Double, val timestampMs: Long,
        val speedMps: Double = 0.0, val altitudeM: Double? = null,
        val heartRateBpm: Int? = null, val cadenceRpm: Int? = null, val powerWatts: Int? = null
    )

    data class Lap(val index: Int, val distanceMeters: Double, val movingSeconds: Long,
                   val averageSpeedKmh: Double, val startAtMs: Long, val endAtMs: Long)

    data class SportReport(
        val distanceMeters: Double, val elapsedSeconds: Long, val movingSeconds: Long,
        val restSeconds: Long, val averageMovingSpeedKmh: Double, val paceSecondsPerKm: Double,
        val elevationGainMeters: Double, val laps: List<Lap>, val heartRateSamples: Int,
        val averageHeartRateBpm: Double?, val maxHeartRateBpm: Int?, val averageCadenceRpm: Double?,
        val averagePowerWatts: Double?
    )

    /** Splits GPS samples into exact 1 km laps plus a final partial lap. Bad/out-of-order points are skipped. */
    fun sportReport(samples: List<TrackSample>, movingThresholdMps: Double = 0.8): SportReport {
        val valid = samples.filter {
            it.latitude.isFinite() && it.latitude in -90.0..90.0 &&
                it.longitude.isFinite() && it.longitude in -180.0..180.0 && it.timestampMs > 0L &&
                it.speedMps.isFinite() && it.speedMps in 0.0..100.0
        }.sortedBy { it.timestampMs }.distinctBy { it.timestampMs }
        if (valid.isEmpty()) return SportReport(0.0, 0, 0, 0, 0.0, 0.0, 0.0, emptyList(), 0, null, null, null, null)
        var totalDistance = 0.0
        var movingMs = 0L
        var elevation = 0.0
        var lapDistance = 0.0
        var lapMovingMs = 0L
        var lapStart = valid.first().timestampMs
        var lapIndex = 1
        val laps = mutableListOf<Lap>()
        for (i in 1 until valid.size) {
            val a = valid[i - 1]; val b = valid[i]
            val dt = (b.timestampMs - a.timestampMs).coerceAtLeast(0L)
            if (dt > 120_000L) continue
            val segment = distanceMeters(a.latitude, a.longitude, b.latitude, b.longitude)
            if (!segment.isFinite() || segment <= 0.0 || segment > 2_000.0) continue
            val moving = (a.speedMps >= movingThresholdMps || b.speedMps >= movingThresholdMps) && dt <= 30_000L
            totalDistance += segment
            if (moving) movingMs += dt
            val gain = (b.altitudeM ?: 0.0) - (a.altitudeM ?: 0.0)
            if (a.altitudeM != null && b.altitudeM != null && gain in 0.8..100.0) elevation += gain
            var remaining = segment
            var consumedFraction = 0.0
            while (remaining > 0.001) {
                val portion = minOf(remaining, 1_000.0 - lapDistance)
                val fraction = portion / segment
                if (moving) lapMovingMs += (dt * fraction).toLong()
                lapDistance += portion
                remaining -= portion
                consumedFraction += fraction
                if (lapDistance >= 999.999) {
                    val lapEnd = a.timestampMs + (dt * consumedFraction).toLong()
                    val seconds = lapMovingMs / 1000L
                    laps += Lap(lapIndex++, 1_000.0, seconds, if (seconds > 0) 3_600.0 / seconds else 0.0, lapStart, lapEnd)
                    lapDistance = 0.0; lapMovingMs = 0L; lapStart = lapEnd
                }
            }
        }
        if (lapDistance > 1.0) {
            val seconds = lapMovingMs / 1000L
            laps += Lap(lapIndex, lapDistance, seconds,
                if (seconds > 0) lapDistance / seconds * 3.6 else 0.0, lapStart, valid.last().timestampMs)
        }
        val elapsed = ((valid.last().timestampMs - valid.first().timestampMs) / 1000L).coerceAtLeast(0L)
        val hr = valid.mapNotNull { it.heartRateBpm?.takeIf { value -> value in 30..240 } }
        val cadence = valid.mapNotNull { it.cadenceRpm?.takeIf { value -> value in 1..250 } }
        val power = valid.mapNotNull { it.powerWatts?.takeIf { value -> value in 0..3000 } }
        val km = totalDistance / 1000.0
        val movingSeconds = movingMs / 1000L
        return SportReport(totalDistance, elapsed, movingSeconds, (elapsed - movingSeconds).coerceAtLeast(0L),
            if (movingSeconds > 0) km * 3600.0 / movingSeconds else 0.0,
            if (km > 0 && movingSeconds > 0) movingSeconds / km else 0.0,
            elevation, laps, hr.size, hr.takeIf { it.isNotEmpty() }?.average(), hr.maxOrNull(),
            cadence.takeIf { it.isNotEmpty() }?.average(), power.takeIf { it.isNotEmpty() }?.average())
    }

    fun heartRateZone(bpm: Int, ageYears: Int): Int? {
        if (bpm !in 30..240 || ageYears !in 10..100) return null
        val maxHr = (208.0 - 0.7 * ageYears).roundToInt().coerceAtLeast(100)
        val ratio = bpm.toDouble() / maxHr
        return when { ratio < .60 -> 1; ratio < .70 -> 2; ratio < .80 -> 3; ratio < .90 -> 4; else -> 5 }
    }

    data class SafetyAssessment(val severity: Int, val shouldNotify: Boolean, val reason: String)
    fun assessRoadHazard(distanceMeters: Double, confidence: Double, confirmations: Int,
                         ageMinutes: Double, isVerified: Boolean): SafetyAssessment {
        if (!distanceMeters.isFinite() || distanceMeters < 0 || !confidence.isFinite() ||
            !ageMinutes.isFinite() || confirmations < 0) return SafetyAssessment(0, false, "Dữ liệu không hợp lệ")
        if (distanceMeters > 1_000.0 || ageMinutes > 24 * 60) return SafetyAssessment(0, false, "Ngoài phạm vi cảnh báo")
        val source = if (isVerified) 45 else 0
        val proximity = when { distanceMeters <= 100 -> 35; distanceMeters <= 300 -> 25; distanceMeters <= 600 -> 12; else -> 0 }
        val freshness = when { ageMinutes <= 10 -> 20; ageMinutes <= 60 -> 12; else -> 3 }
        val score = (source + proximity + freshness + (confidence.coerceIn(0.0, 1.0) * 10).roundToInt()).coerceIn(0, 100)
        return SafetyAssessment(score, score >= 65, when { score >= 75 -> "Nguy cơ cao"; score >= 65 -> "Cần chú ý"; else -> "Thông tin tham khảo" })
    }

    data class MaintenanceDue(val dueByDistance: Boolean, val dueByDate: Boolean, val overdue: Boolean)
    fun maintenanceDue(currentOdometerKm: Double, dueOdometerKm: Double?, nowMs: Long, dueAtMs: Long?): MaintenanceDue {
        val validOdo = currentOdometerKm.isFinite() && currentOdometerKm >= 0.0
        val distanceDue = validOdo && dueOdometerKm != null && dueOdometerKm.isFinite() && dueOdometerKm > 0 && currentOdometerKm >= dueOdometerKm
        val dateDue = dueAtMs != null && dueAtMs > 0 && nowMs >= dueAtMs
        return MaintenanceDue(distanceDue, dateDue, distanceDue || dateDue)
    }

    data class OwnershipCost(val fuel: Double, val maintenance: Double, val other: Double, val total: Double, val perKm: Double?)
    fun ownershipCost(distanceKm: Double, fuel: Double, maintenance: Double, other: Double): OwnershipCost? {
        val values = listOf(distanceKm, fuel, maintenance, other)
        if (values.any { !it.isFinite() || it < 0.0 }) return null
        val total = fuel + maintenance + other
        return OwnershipCost(fuel, maintenance, other, total, if (distanceKm > 0) total / distanceKm else null)
    }

    data class EvChargeEstimate(val energyKwh: Double, val cost: Double, val durationMinutes: Double, val addedRangeKm: Double)
    fun estimateCharge(startSoc: Double, endSoc: Double, capacityKwh: Double, pricePerKwh: Double,
                       chargerKw: Double, consumptionKwhPer100Km: Double): EvChargeEstimate? {
        if (listOf(startSoc, endSoc, capacityKwh, pricePerKwh, chargerKw, consumptionKwhPer100Km).any { !it.isFinite() }) return null
        if (startSoc !in 0.0..100.0 || endSoc !in startSoc..100.0 || capacityKwh <= 0 ||
            pricePerKwh < 0 || chargerKw <= 0 || consumptionKwhPer100Km <= 0) return null
        val energy = capacityKwh * (endSoc - startSoc) / 100.0
        return EvChargeEstimate(energy, energy * pricePerKwh, energy / chargerKw * 60.0,
            energy / consumptionKwhPer100Km * 100.0)
    }

    /** Reports stay untrusted until server moderation; local confirmations alone never verify a report. */
    fun communityReportCanBePromoted(confirmations: Int, distinctConfirmers: Int, ageHours: Double,
                                     hasModeratorApproval: Boolean): Boolean =
        hasModeratorApproval && confirmations >= 3 && distinctConfirmers >= 3 && ageHours in 0.0..24.0

    fun syncRetryDelayMs(attempt: Int, baseMs: Long = 5_000L, maxMs: Long = 6 * 60 * 60 * 1000L): Long {
        if (attempt <= 0) return 0L
        val cap = maxMs.coerceAtLeast(1L)
        var delay = baseMs.coerceAtLeast(1L).coerceAtMost(cap)
        repeat((attempt - 1).coerceAtMost(20)) { delay = (delay * 2).coerceAtMost(maxMs) }
        return delay.coerceAtMost(cap)
    }

    data class VersionedValue<T>(val value: T, val modifiedAtMs: Long, val revision: Long)
    /** Deterministic last-writer-wins tie-break; callers should surface conflicts for user-owned records. */
    fun <T> resolveSyncConflict(local: VersionedValue<T>, remote: VersionedValue<T>): VersionedValue<T> = when {
        local.revision > remote.revision -> local
        remote.revision > local.revision -> remote
        local.modifiedAtMs > remote.modifiedAtMs -> local
        remote.modifiedAtMs > local.modifiedAtMs -> remote
        else -> remote
    }

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 6_371_000.0 * 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
    }
}
