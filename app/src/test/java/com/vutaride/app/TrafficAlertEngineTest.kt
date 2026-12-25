package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficAlertEngineTest {
    @Test fun parsesMappedCameraAndSignalWithoutCallingThemVerified() {
        val json = """{"elements":[
          {"type":"node","id":1,"lat":10.1,"lon":106.1,"tags":{"highway":"speed_camera"}},
          {"type":"node","id":2,"lat":10.2,"lon":106.2,"tags":{"highway":"traffic_signals"}}
        ]}"""
        val points = TrafficAlertEngine.parse(json)
        assertEquals(2, points.size)
        assertEquals(TrafficAlertPoint.Kind.SPEED_CAMERA, points[0].kind)
        assertEquals(TrafficAlertPoint.Confidence.MAPPED, points[0].confidence)
        assertEquals(TrafficAlertPoint.Kind.TRAFFIC_SIGNAL, points[1].kind)
    }

    @Test fun queryRadiusIsBounded() {
        assertTrue(TrafficAlertEngine.overpassQuery(10.0, 106.0, 1).contains("around:100"))
        assertTrue(TrafficAlertEngine.overpassQuery(10.0, 106.0, 5000).contains("around:500"))
    }
}
