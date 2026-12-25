package com.vutaride.app

import org.junit.Assert.*
import org.junit.Test

class VutaIntelligenceEngineTest {
    @Test fun vehicleNamesNormalizeAcrossTabs() {
        assertEquals("Xe đạp", VutaIntelligenceEngine.normalizeVehicleType("Cycling"))
        assertEquals("Xe máy", VutaIntelligenceEngine.normalizeVehicleType("Xe máy"))
        assertEquals("Ô tô con", VutaIntelligenceEngine.normalizeVehicleType("Ô tô"))
        assertEquals("Xe lớn", VutaIntelligenceEngine.normalizeVehicleType("Xe tải"))
    }

    @Test fun speedLimitUsesValidVehicleProfileAndSafeFallback() {
        val car = VutaIntelligenceEngine.VehicleProfile("car-1", "Ô tô", "Sedan", 80.0)
        assertEquals(80.0, VutaIntelligenceEngine.speedLimitFor(car, 50.0), 0.001)
        val invalid = car.copy(speedLimitKmh = 500.0)
        assertEquals(50.0, VutaIntelligenceEngine.speedLimitFor(invalid, 50.0), 0.001)
    }

    @Test fun gpsPolicyRejectsBadCoordinatesAccuracySpeedAndOldSamples() {
        fun fix(lat: Double = 10.0, accuracy: Double = 5.0, speed: Double = 4.0, time: Long = 1000L) =
            VutaIntelligenceEngine.GpsFix(lat, 106.0, accuracy, speed, time)
        assertEquals(VutaIntelligenceEngine.GpsDecision.ACCEPT,
            VutaIntelligenceEngine.evaluateGpsFix(fix()))
        assertEquals(VutaIntelligenceEngine.GpsDecision.INVALID_COORDINATE,
            VutaIntelligenceEngine.evaluateGpsFix(fix(lat = 91.0)))
        assertEquals(VutaIntelligenceEngine.GpsDecision.POOR_ACCURACY,
            VutaIntelligenceEngine.evaluateGpsFix(fix(accuracy = 100.0)))
        assertEquals(VutaIntelligenceEngine.GpsDecision.INVALID_SPEED,
            VutaIntelligenceEngine.evaluateGpsFix(fix(speed = 101.0)))
        assertEquals(VutaIntelligenceEngine.GpsDecision.OUT_OF_ORDER,
            VutaIntelligenceEngine.evaluateGpsFix(fix(time = 999L), 1000L))
    }

    @Test fun tripCostAndSportSummaryAreDeterministic() {
        val cost = VutaIntelligenceEngine.TripCost(100.0, 6.0, 25_000.0)
        assertEquals(6.0, cost.quantity, 0.001)
        assertEquals(150_000.0, cost.estimatedCost, 0.001)
        val sport = VutaIntelligenceEngine.sportSummary(10_000.0, 1800L)
        assertEquals(10.0, sport.distanceKm, 0.001)
        assertEquals(20.0, sport.averageSpeedKmh, 0.001)
        assertEquals(180.0, sport.paceSecondsPerKm, 0.001)
    }

    @Test fun evRangeRejectsMissingOrInvalidSensorValues() {
        assertEquals(300.0,
            VutaIntelligenceEngine.estimateEvRangeKm(60.0, 50.0, 10.0)!!, 0.001)
        assertNull(VutaIntelligenceEngine.estimateEvRangeKm(0.0, 50.0, 10.0))
        assertNull(VutaIntelligenceEngine.estimateEvRangeKm(60.0, 150.0, 10.0))
    }

    @Test fun assistantUnderstandsVietnameseWithoutNetwork() {
        assertEquals(VutaIntelligenceEngine.AssistantIntent.OPEN_MAP,
            VutaIntelligenceEngine.resolveAssistantIntent("Mở bản đồ"))
        assertEquals(VutaIntelligenceEngine.AssistantIntent.READ_TRIP_SUMMARY,
            VutaIntelligenceEngine.resolveAssistantIntent("Tóm tắt hành trình"))
        assertEquals(VutaIntelligenceEngine.AssistantIntent.UNKNOWN,
            VutaIntelligenceEngine.resolveAssistantIntent("một câu không hỗ trợ"))
    }

    @Test fun safetyCooldownAndRoadReportExpiryAreBounded() {
        assertTrue(VutaIntelligenceEngine.shouldEmitSafetyAlert("gps_lost", 60_000L, 0L))
        assertFalse(VutaIntelligenceEngine.shouldEmitSafetyAlert("gps_lost", 70_000L, 60_000L))
        val report = VutaIntelligenceEngine.RoadReport("pothole", 10.0, 106.0, 1_000L, 10_000L)
        assertTrue(VutaIntelligenceEngine.isRoadReportUsable(report, 5_000L))
        assertFalse(VutaIntelligenceEngine.isRoadReportUsable(report, 10_000L))
    }
}
