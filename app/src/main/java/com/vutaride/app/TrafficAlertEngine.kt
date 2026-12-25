package com.vutaride.app

import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

/** Conservative map-data parser. OSM tags are mapped observations, not legal verification. */
data class TrafficAlertPoint(
    val id: String,
    val kind: Kind,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val detail: String,
    val confidence: Confidence = Confidence.MAPPED
) {
    enum class Kind { SPEED_CAMERA, TRAFFIC_SIGN, TRAFFIC_SIGNAL, INTERSECTION, ONE_WAY, HAZARD, COMMUNITY }
    enum class Confidence { MAPPED, COMMUNITY_REPORTED, INFERRED }
}

object TrafficAlertEngine {
    fun overpassQuery(lat: Double, lon: Double, radiusMeters: Int = 300): String {
        val r = radiusMeters.coerceIn(100, 500)
        return """[out:json][timeout:20];(
          node(around:$r,$lat,$lon)["highway"="speed_camera"];
          node(around:$r,$lat,$lon)["enforcement"="maxspeed"];
          node(around:$r,$lat,$lon)["camera:type"="speed"];
          node(around:$r,$lat,$lon)["traffic_sign"];
          node(around:$r,$lat,$lon)["highway"="traffic_signals"];
          node(around:$r,$lat,$lon)["enforcement"="traffic_signals"];
          node(around:$r,$lat,$lon)["traffic_signals"];
          node(around:$r,$lat,$lon)["highway"="stop"];
          node(around:$r,$lat,$lon)["highway"="give_way"];
          node(around:$r,$lat,$lon)["highway"="crossing"];
          node(around:$r,$lat,$lon)["hazard"];
          node(around:$r,$lat,$lon)["railway"="level_crossing"];
          way(around:$r,$lat,$lon)["oneway"];
          way(around:$r,$lat,$lon)["junction"="roundabout"];
          way(around:$r,$lat,$lon)["hazard"];
        );out center tags;""".trimIndent()
    }

    fun parse(json: String): List<TrafficAlertPoint> {
        val elements = JSONObject(json).optJSONArray("elements") ?: JSONArray()
        val result = ArrayList<TrafficAlertPoint>()
        for (i in 0 until elements.length()) {
            val e = elements.optJSONObject(i) ?: continue
            val tags = e.optJSONObject("tags") ?: continue
            val center = e.optJSONObject("center")
            val lat = e.optDouble("lat", center?.optDouble("lat", Double.NaN) ?: Double.NaN)
            val lon = e.optDouble("lon", center?.optDouble("lon", Double.NaN) ?: Double.NaN)
            if (!lat.isFinite() || !lon.isFinite()) continue
            val highway = tags.optString("highway", "")
            val enforcement = tags.optString("enforcement", "")
            val hazard = tags.optString("hazard", "")
            val railway = tags.optString("railway", "")
            val sign = tags.optString("traffic_sign", "")
            val cameraType = tags.optString("camera:type", "")
            val oneWay = tags.optString("oneway", "")
            val junction = tags.optString("junction", "")
            val id = "${e.optString("type", "node")}/${e.optLong("id", i.toLong())}"
            val name = tags.optString("name", "").takeIf { it.isNotBlank() }
            val point = when {
                highway == "speed_camera" || enforcement == "maxspeed" || cameraType == "speed" -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.SPEED_CAMERA, "Có camera giám sát được ghi nhận", lat, lon, name ?: "Dữ liệu bản đồ OpenStreetMap")
                highway == "traffic_signals" || enforcement == "traffic_signals" || tags.has("traffic_signals") -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.TRAFFIC_SIGNAL, "Phía trước có đèn tín hiệu giao thông", lat, lon, name ?: "Vị trí đèn tín hiệu trên bản đồ")
                oneWay.isNotBlank() -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.ONE_WAY, "Phía trước có đường một chiều", lat, lon, if (oneWay == "-1") "Chiều một chiều ngược hướng số hóa bản đồ" else "Đường một chiều theo dữ liệu bản đồ")
                junction == "roundabout" || highway == "stop" || highway == "give_way" || highway == "crossing" -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.INTERSECTION, "Phía trước có điểm giao nhau", lat, lon, name ?: junction.ifBlank { highway })
                hazard.isNotBlank() || railway == "level_crossing" -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.HAZARD, "Cảnh báo điểm nguy hiểm phía trước", lat, lon, name ?: hazard.ifBlank { "Giao cắt đường sắt" })
                sign.isNotBlank() -> TrafficAlertPoint(id, TrafficAlertPoint.Kind.TRAFFIC_SIGN, "Có biển báo giao thông được ghi nhận", lat, lon, name ?: sign)
                else -> null
            }
            if (point != null) result += point
        }
        return result.distinctBy { it.id }
    }

    fun distanceMeters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val earth = 6371000.0
        val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val x = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).pow(2)
        return earth * 2 * atan2(sqrt(x), sqrt(1 - x))
    }
}
