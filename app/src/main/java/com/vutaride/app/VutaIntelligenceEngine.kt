package com.vutaride.app

import java.text.Normalizer
import kotlin.math.*

/**
 * Deterministic, offline-first policies shared by the 6.0 mobility modules.
 * Network services, maps and sensors remain optional data providers; this file
 * never fabricates a GPS fix, road report, charger or AI answer.
 */
object VutaIntelligenceEngine {
    data class VehicleProfile(
        val id: String,
        val type: String,
        val displayName: String,
        val speedLimitKmh: Double,
        val fuelKind: String = "none",
        val consumptionPer100Km: Double = 0.0,
        val batteryKwh: Double = 0.0
    )

    fun normalizeVehicleType(raw: String?): String = when (
        normalizeText(raw.orEmpty())
    ) {
        "xe dap", "dap xe", "bicycle", "bike", "cycling" -> "Xe đạp"
        "xe may", "motorbike", "motorcycle", "moto" -> "Xe máy"
        "o to", "o to con", "car", "automobile" -> "Ô tô con"
        "xe tai", "xe lon", "truck", "bus" -> "Xe lớn"
        else -> "Khác"
    }

    fun speedLimitFor(profile: VehicleProfile?, fallbackKmh: Double): Double {
        val safeFallback = fallbackKmh.takeIf { it.isFinite() && it in 5.0..180.0 } ?: 50.0
        val configured = profile?.speedLimitKmh ?: safeFallback
        return configured.takeIf { it.isFinite() && it in 5.0..180.0 } ?: safeFallback
    }

    data class GpsFix(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
        val speedMetersPerSecond: Double,
        val timestampMs: Long
    )

    enum class GpsDecision { ACCEPT, INVALID_COORDINATE, POOR_ACCURACY, INVALID_SPEED, OUT_OF_ORDER }

    fun evaluateGpsFix(fix: GpsFix, previousTimestampMs: Long = 0L,
                       maxAccuracyMeters: Double = 50.0): GpsDecision {
        if (!fix.latitude.isFinite() || fix.latitude !in -90.0..90.0 ||
            !fix.longitude.isFinite() || fix.longitude !in -180.0..180.0 ||
            fix.timestampMs <= 0L) return GpsDecision.INVALID_COORDINATE
        if (!fix.accuracyMeters.isFinite() || fix.accuracyMeters < 0.0 ||
            fix.accuracyMeters > maxAccuracyMeters.coerceIn(5.0, 200.0)) return GpsDecision.POOR_ACCURACY
        if (!fix.speedMetersPerSecond.isFinite() || fix.speedMetersPerSecond !in 0.0..100.0)
            return GpsDecision.INVALID_SPEED
        if (previousTimestampMs > 0L && fix.timestampMs <= previousTimestampMs)
            return GpsDecision.OUT_OF_ORDER
        return GpsDecision.ACCEPT
    }

    fun distanceMeters(a: GpsFix, b: GpsFix): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2.0 * earthRadius * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    data class TripCost(
        val distanceKm: Double,
        val consumptionPer100Km: Double,
        val unitPrice: Double
    ) {
        val quantity: Double
            get() = safeNonNegative(distanceKm) * safeNonNegative(consumptionPer100Km) / 100.0
        val estimatedCost: Double
            get() = quantity * safeNonNegative(unitPrice)
    }

    data class SportSummary(
        val distanceKm: Double,
        val movingSeconds: Long,
        val averageSpeedKmh: Double,
        val paceSecondsPerKm: Double
    )

    fun sportSummary(distanceMeters: Double, movingSeconds: Long): SportSummary {
        val km = distanceMeters.coerceAtLeast(0.0) / 1000.0
        val seconds = movingSeconds.coerceAtLeast(0L)
        val speed = if (seconds > 0L) km * 3600.0 / seconds else 0.0
        val pace = if (km > 0.0 && seconds > 0L) seconds / km else 0.0
        return SportSummary(km, seconds, speed, pace)
    }

    fun estimateEvRangeKm(batteryCapacityKwh: Double, stateOfChargePercent: Double,
                          consumptionKwhPer100Km: Double): Double? {
        if (!batteryCapacityKwh.isFinite() || batteryCapacityKwh <= 0.0 ||
            !stateOfChargePercent.isFinite() || stateOfChargePercent !in 0.0..100.0 ||
            !consumptionKwhPer100Km.isFinite() || consumptionKwhPer100Km <= 0.0) return null
        return batteryCapacityKwh * stateOfChargePercent / 100.0 /
            consumptionKwhPer100Km * 100.0
    }

    data class RoadReport(
        val kind: String,
        val latitude: Double,
        val longitude: Double,
        val createdAtMs: Long,
        val expiresAtMs: Long,
        val confirmations: Int = 0
    )

    fun isRoadReportUsable(report: RoadReport, nowMs: Long): Boolean =
        report.latitude.isFinite() && report.latitude in -90.0..90.0 &&
            report.longitude.isFinite() && report.longitude in -180.0..180.0 &&
            report.createdAtMs > 0L && report.expiresAtMs > nowMs &&
            report.createdAtMs <= nowMs && report.confirmations >= 0

    /** Deduplicates repeated alerts without suppressing a new, distinct event. */
    fun shouldEmitSafetyAlert(eventKey: String, nowMs: Long, lastEmittedAtMs: Long,
                              cooldownMs: Long = 30_000L): Boolean {
        if (eventKey.isBlank() || nowMs <= 0L) return false
        if (lastEmittedAtMs <= 0L) return true
        return nowMs - lastEmittedAtMs >= cooldownMs.coerceAtLeast(0L)
    }

    enum class AssistantIntent {
        OPEN_RIDE, OPEN_MAP, OPEN_SAFETY, OPEN_GARAGE, OPEN_ANALYTICS,
        READ_TRIP_SUMMARY, READ_VEHICLE_STATUS, UNKNOWN
    }

    fun resolveAssistantIntent(transcript: String): AssistantIntent {
        val value = normalizeText(transcript)
        if (value.isBlank()) return AssistantIntent.UNKNOWN
        return when {
            listOf("mo ban do", "dieu huong", "chi duong").any(value::contains) -> AssistantIntent.OPEN_MAP
            listOf("mo hanh trinh", "bat dau hanh trinh", "chuyen di").any(value::contains) -> AssistantIntent.OPEN_RIDE
            listOf("mo an toan", "canh bao", "sos", "khan cap").any(value::contains) -> AssistantIntent.OPEN_SAFETY
            listOf("mo gara", "bao duong", "xe cua toi").any(value::contains) -> AssistantIntent.OPEN_GARAGE
            listOf("mo phan tich", "thong ke").any(value::contains) -> AssistantIntent.OPEN_ANALYTICS
            listOf("tom tat hanh trinh", "bao cao chuyen di").any(value::contains) -> AssistantIntent.READ_TRIP_SUMMARY
            listOf("trang thai xe", "xe dang chon").any(value::contains) -> AssistantIntent.READ_VEHICLE_STATUS
            else -> AssistantIntent.UNKNOWN
        }
    }

    private fun safeNonNegative(value: Double): Double =
        if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0

    private fun normalizeText(value: String): String =
        Normalizer.normalize(value.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
