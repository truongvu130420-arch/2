package com.vutaride.app

import org.junit.Assert.*
import org.junit.Test

class UltimateIntelligenceEngineTest {
    @Test fun sportReportBuildsLapsAndUsesOnlyValidSensorSamples() {
        val rows = listOf(
            UltimateIntelligenceEngine.TrackSample(10.0, 106.0, 1_000, 3.0, 2.0, 150, 80, 180),
            UltimateIntelligenceEngine.TrackSample(10.0, 106.009, 61_000, 3.0, 5.0, 155, 82, 190),
            UltimateIntelligenceEngine.TrackSample(10.0, 106.018, 121_000, 3.0, 7.0, 160, 84, 200),
            UltimateIntelligenceEngine.TrackSample(100.0, 500.0, 181_000, 3.0)
        )
        val report = UltimateIntelligenceEngine.sportReport(rows)
        assertTrue(report.distanceMeters in 1_900.0..2_100.0)
        assertEquals(2, report.laps.size)
        assertEquals(3, report.heartRateSamples)
        assertEquals(160, report.maxHeartRateBpm)
        assertTrue(report.averageCadenceRpm!! > 80)
    }

    @Test fun heartRateZonesRejectInvalidInputs() {
        assertEquals(1, UltimateIntelligenceEngine.heartRateZone(90, 30))
        assertNull(UltimateIntelligenceEngine.heartRateZone(20, 30))
        assertNull(UltimateIntelligenceEngine.heartRateZone(150, 5))
    }

    @Test fun hazardScoreRequiresDistanceFreshnessAndSourceConfidence() {
        assertFalse(UltimateIntelligenceEngine.assessRoadHazard(1_500.0, .9, 10, 1.0, true).shouldNotify)
        assertTrue(UltimateIntelligenceEngine.assessRoadHazard(80.0, .9, 0, 2.0, true).shouldNotify)
        assertFalse(UltimateIntelligenceEngine.assessRoadHazard(80.0, .2, 0, 2.0, false).shouldNotify)
    }

    @Test fun maintenanceAndOwnershipCostAreValidated() {
        assertTrue(UltimateIntelligenceEngine.maintenanceDue(10_000.0, 9_500.0, 100, null).overdue)
        val cost = UltimateIntelligenceEngine.ownershipCost(100.0, 200.0, 50.0, 25.0)!!
        assertEquals(275.0, cost.total, .001)
        assertEquals(2.75, cost.perKm!!, .001)
        assertNull(UltimateIntelligenceEngine.ownershipCost(-1.0, 0.0, 0.0, 0.0))
    }

    @Test fun evChargingEstimateCalculatesEnergyCostTimeAndRange() {
        val result = UltimateIntelligenceEngine.estimateCharge(20.0, 80.0, 60.0, 3_000.0, 30.0, 15.0)!!
        assertEquals(36.0, result.energyKwh, .001)
        assertEquals(108_000.0, result.cost, .001)
        assertEquals(72.0, result.durationMinutes, .001)
        assertEquals(240.0, result.addedRangeKm, .001)
        assertNull(UltimateIntelligenceEngine.estimateCharge(80.0, 20.0, 60.0, 1.0, 10.0, 10.0))
    }

    @Test fun communityReportCannotBeVerifiedByCrowdOnly() {
        assertFalse(UltimateIntelligenceEngine.communityReportCanBePromoted(10, 10, 1.0, false))
        assertTrue(UltimateIntelligenceEngine.communityReportCanBePromoted(3, 3, 2.0, true))
        assertFalse(UltimateIntelligenceEngine.communityReportCanBePromoted(3, 2, 2.0, true))
    }

    @Test fun syncBackoffCapsAndConflictResolutionIsDeterministic() {
        assertEquals(0L, UltimateIntelligenceEngine.syncRetryDelayMs(0))
        assertEquals(10_000L, UltimateIntelligenceEngine.syncRetryDelayMs(2))
        assertEquals(21_600_000L, UltimateIntelligenceEngine.syncRetryDelayMs(30))
        val local = UltimateIntelligenceEngine.VersionedValue("local", 10, 2)
        val remote = UltimateIntelligenceEngine.VersionedValue("remote", 20, 2)
        assertEquals("remote", UltimateIntelligenceEngine.resolveSyncConflict(local, remote).value)
    }
}
