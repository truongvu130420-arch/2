package com.vutaride.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Local-first road reports. Server moderation/synchronization requires a configured backend. */
class CommunityRoadReportStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("vutaride_community_road_reports", Context.MODE_PRIVATE)

    fun add(kind: TrafficAlertPoint.Kind, latitude: Double, longitude: Double, note: String = ""): String {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        val id = UUID.randomUUID().toString()
        val rows = readArray()
        val createdAt = System.currentTimeMillis()
        rows.put(JSONObject().put("id", id).put("kind", kind.name).put("lat", latitude)
            .put("lon", longitude).put("note", note.take(240)).put("created_at", createdAt)
            .put("expires_at", createdAt + DEFAULT_REPORT_TTL_MS).put("confirmations", 0)
            .put("verified", false))
        // Keep local-first storage bounded; newest reports are retained.
        val bounded = JSONArray()
        val start = (rows.length() - 500).coerceAtLeast(0)
        for (i in start until rows.length()) bounded.put(rows.optJSONObject(i))
        prefs.edit().putString("reports", bounded.toString()).apply()
        return id
    }

    fun list(nowMs: Long = System.currentTimeMillis()): List<JSONObject> {
        val rows = readArray()
        return (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val created = row.optLong("created_at", 0L)
            // Older reports did not have expiry; give them a bounded 24-hour legacy lifetime.
            val expiry = row.optLong("expires_at", created + DEFAULT_REPORT_TTL_MS)
            val policy = VutaIntelligenceEngine.RoadReport(
                row.optString("kind", "HAZARD"),
                row.optDouble("lat", Double.NaN), row.optDouble("lon", Double.NaN),
                created, expiry, row.optInt("confirmations", 0)
            )
            row.takeIf { VutaIntelligenceEngine.isRoadReportUsable(policy, nowMs) }
        }
    }

    fun confirm(reportId: String): Boolean {
        if (reportId.isBlank()) return false
        val rows = readArray()
        var changed = false
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            if (row.optString("id") == reportId) {
                row.put("confirmations", (row.optInt("confirmations", 0) + 1).coerceAtMost(10_000))
                changed = true
                break
            }
        }
        if (changed) prefs.edit().putString("reports", rows.toString()).apply()
        return changed
    }

    companion object {
        private const val DEFAULT_REPORT_TTL_MS = 24L * 60L * 60L * 1000L
    }

    private fun readArray(): JSONArray = try { JSONArray(prefs.getString("reports", "[]")) } catch (_: Exception) { JSONArray() }
}
