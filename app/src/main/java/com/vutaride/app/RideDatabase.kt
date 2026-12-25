package com.vutaride.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/** Stable vehicle classification captured at ride creation; renaming a ride never changes its type. */
private fun vehicleTypeForName(name: String): String {
    val n = name.lowercase(java.util.Locale.ROOT)
    return when {
        n.contains("xe tải") || n.contains("xe tai") || n.contains("truck") -> "Xe tải"
        n.contains("ô tô") || n.contains("oto") || n.contains("ôto") || n.contains("car") -> "Ô tô"
        n.contains("xe máy") || n.contains("xe may") || n.contains("motor") || n.contains("moto") -> "Xe máy"
        n.contains("đạp xe") || n.contains("xe đạp") || n.contains("cycling") || n.contains("bicycle") || n.contains("bike") -> "Xe đạp"
        else -> "Khác"
    }
}

/** Local durable ride history. GPS samples are committed as they arrive, not only at ride end. */
class RideDatabase(context: Context) : SQLiteOpenHelper(context, "vutaride.db", null, 7) {
    init {
        // WAL improves reader/writer coexistence while a ride is being recorded.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }
    data class Ride(
        val id: Long, val name: String, val startedAt: Long, val endedAt: Long,
        val distanceM: Double, val movingSeconds: Long, val avgSpeedKmh: Double,
        val maxSpeedKmh: Double, val elevationGainM: Double, val calories: Int, val gpxPath: String?, val vehicleType: String = "Khác"
    )

    data class TrackPoint(
        val latitude: Double, val longitude: Double, val altitude: Double?,
        val speedMps: Double, val timestamp: Long, val vehicleType: String = "Khác"
    )

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE rides (
            id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, started_at INTEGER NOT NULL,
            ended_at INTEGER NOT NULL DEFAULT 0, distance_m REAL NOT NULL DEFAULT 0,
            moving_seconds INTEGER NOT NULL DEFAULT 0, avg_speed_kmh REAL NOT NULL DEFAULT 0,
            max_speed_kmh REAL NOT NULL DEFAULT 0, elevation_gain_m REAL NOT NULL DEFAULT 0,
            calories INTEGER NOT NULL DEFAULT 0, gpx_path TEXT, vehicle_type TEXT NOT NULL DEFAULT 'Khác')""")
        db.execSQL("""CREATE TABLE track_points (
            id INTEGER PRIMARY KEY AUTOINCREMENT, ride_id INTEGER NOT NULL,
            latitude REAL NOT NULL, longitude REAL NOT NULL, altitude REAL,
            speed_mps REAL NOT NULL DEFAULT 0, accuracy REAL, timestamp INTEGER NOT NULL,
            vehicle_type TEXT NOT NULL DEFAULT 'Khác',
            FOREIGN KEY(ride_id) REFERENCES rides(id) ON DELETE CASCADE)""")
        db.execSQL("CREATE INDEX idx_points_ride ON track_points(ride_id, timestamp)")
        db.execSQL("CREATE INDEX idx_rides_started ON rides(started_at DESC)")
        createSyncOutbox(db)
        createIntelligenceTables(db)
        createUltimateTables(db)
    }

    private fun createSyncOutbox(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS sync_outbox (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            entity_type TEXT NOT NULL,
            entity_id INTEGER NOT NULL,
            operation TEXT NOT NULL,
            payload TEXT NOT NULL DEFAULT '',
            created_at INTEGER NOT NULL,
            attempts INTEGER NOT NULL DEFAULT 0,
            last_error TEXT
        )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sync_outbox_created ON sync_outbox(created_at, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Existing v1 ride and track data is retained; add an index for history queries.
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_rides_started ON rides(started_at DESC)")
        }
        if (oldVersion < 3) createSyncOutbox(db)
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE rides ADD COLUMN vehicle_type TEXT NOT NULL DEFAULT 'Khác'")
            db.execSQL("UPDATE rides SET vehicle_type=CASE WHEN name LIKE '%Xe đạp%' OR name LIKE '%xe đạp%' OR name LIKE '%Đạp xe%' OR name LIKE '%đạp xe%' OR lower(name) LIKE '%bicycle%' OR lower(name) LIKE '%cycling%' OR lower(name) LIKE '%bike%' THEN 'Xe đạp' WHEN name LIKE '%Xe máy%' OR name LIKE '%xe máy%' OR name LIKE '%Xe Máy%' OR name LIKE '%xe may%' OR lower(name) LIKE '%motor%' OR lower(name) LIKE '%moto%' THEN 'Xe máy' WHEN name LIKE '%Ô tô%' OR name LIKE '%ô tô%' OR lower(name) LIKE '%oto%' OR lower(name) LIKE '%car%' THEN 'Ô tô' WHEN name LIKE '%Xe tải%' OR name LIKE '%xe tải%' OR name LIKE '%Xe tải%' OR lower(name) LIKE '%xe tai%' OR lower(name) LIKE '%truck%' THEN 'Xe tải' ELSE 'Khác' END")
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE track_points ADD COLUMN vehicle_type TEXT NOT NULL DEFAULT 'Khác'")
        }
        if (oldVersion < 6) createIntelligenceTables(db)
        if (oldVersion < 7) createUltimateTables(db)
    }

    /** Additive 6.0 schema. Existing rides and GPS samples are never rebuilt or dropped. */
    private fun createIntelligenceTables(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS vehicle_profiles (
            vehicle_id TEXT PRIMARY KEY, vehicle_type TEXT NOT NULL, display_name TEXT NOT NULL,
            speed_limit_kmh REAL NOT NULL DEFAULT 50, fuel_kind TEXT NOT NULL DEFAULT 'none',
            consumption_per_100 REAL NOT NULL DEFAULT 0, battery_kwh REAL NOT NULL DEFAULT 0,
            updated_at INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS ride_events (
            id INTEGER PRIMARY KEY AUTOINCREMENT, ride_id INTEGER NOT NULL, event_type TEXT NOT NULL,
            payload TEXT NOT NULL DEFAULT '', occurred_at INTEGER NOT NULL,
            FOREIGN KEY(ride_id) REFERENCES rides(id) ON DELETE CASCADE)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_ride_events_ride_time ON ride_events(ride_id, occurred_at)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS trip_expenses (
            id INTEGER PRIMARY KEY AUTOINCREMENT, ride_id INTEGER, vehicle_id TEXT,
            category TEXT NOT NULL, amount REAL NOT NULL, quantity REAL NOT NULL DEFAULT 0,
            unit TEXT NOT NULL DEFAULT '', note TEXT NOT NULL DEFAULT '', occurred_at INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_trip_expenses_time ON trip_expenses(occurred_at DESC)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS sport_metrics (
            id INTEGER PRIMARY KEY AUTOINCREMENT, ride_id INTEGER NOT NULL, metric_key TEXT NOT NULL,
            metric_value REAL NOT NULL, unit TEXT NOT NULL DEFAULT '', source TEXT NOT NULL DEFAULT 'gps',
            recorded_at INTEGER NOT NULL,
            FOREIGN KEY(ride_id) REFERENCES rides(id) ON DELETE CASCADE)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sport_metrics_ride_time ON sport_metrics(ride_id, recorded_at)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS ev_charge_sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT, vehicle_id TEXT NOT NULL, started_at INTEGER NOT NULL,
            ended_at INTEGER NOT NULL DEFAULT 0, start_percent REAL NOT NULL DEFAULT 0,
            end_percent REAL NOT NULL DEFAULT 0, energy_kwh REAL NOT NULL DEFAULT 0,
            cost REAL NOT NULL DEFAULT 0, station_name TEXT NOT NULL DEFAULT '')""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS road_reports (
            report_id TEXT PRIMARY KEY, report_type TEXT NOT NULL, latitude REAL NOT NULL,
            longitude REAL NOT NULL, note TEXT NOT NULL DEFAULT '', status TEXT NOT NULL DEFAULT 'pending',
            confirmations INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL, expires_at INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_road_reports_expiry ON road_reports(expires_at)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS cloud_sync_state (
            state_key TEXT PRIMARY KEY, state_value TEXT NOT NULL, updated_at INTEGER NOT NULL)""")
    }

    /** Additive 6.1 schema. No existing ride, track point, expense or sync row is rebuilt. */
    private fun createUltimateTables(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS vehicle_maintenance (
            id INTEGER PRIMARY KEY AUTOINCREMENT, vehicle_id TEXT NOT NULL, category TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '', odometer_km REAL NOT NULL DEFAULT 0,
            cost REAL NOT NULL DEFAULT 0, next_due_odometer_km REAL, next_due_at INTEGER,
            completed_at INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_vehicle_maintenance_vehicle ON vehicle_maintenance(vehicle_id, completed_at DESC)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS sport_personal_records (
            id INTEGER PRIMARY KEY AUTOINCREMENT, activity_type TEXT NOT NULL, record_key TEXT NOT NULL,
            record_value REAL NOT NULL, unit TEXT NOT NULL DEFAULT '', ride_id INTEGER,
            achieved_at INTEGER NOT NULL, UNIQUE(activity_type, record_key, record_value, achieved_at))""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sport_records_type_time ON sport_personal_records(activity_type, achieved_at DESC)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS charger_directory (
            charger_id TEXT PRIMARY KEY, name TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL,
            operator TEXT NOT NULL DEFAULT '', connector_types TEXT NOT NULL DEFAULT '', power_kw REAL NOT NULL DEFAULT 0,
            source TEXT NOT NULL, source_url TEXT NOT NULL DEFAULT '', observed_at INTEGER NOT NULL,
            expires_at INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_charger_directory_geo_expiry ON charger_directory(expires_at)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS safety_alert_history (
            event_key TEXT PRIMARY KEY, last_emitted_at INTEGER NOT NULL, emission_count INTEGER NOT NULL DEFAULT 1)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS cloud_sync_conflicts (
            id INTEGER PRIMARY KEY AUTOINCREMENT, entity_type TEXT NOT NULL, entity_id TEXT NOT NULL,
            local_payload TEXT NOT NULL, remote_payload TEXT NOT NULL, detected_at INTEGER NOT NULL,
            resolution TEXT NOT NULL DEFAULT 'pending')""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_conflicts_status ON cloud_sync_conflicts(resolution, detected_at DESC)")
    }

    data class SyncOperation(
        val id: Long, val entityType: String, val entityId: Long,
        val operation: String, val payload: String, val createdAt: Long, val attempts: Int
    )

    private fun enqueueSync(db: SQLiteDatabase, entityType: String, entityId: Long, operation: String, payload: String = "") {
        db.insert("sync_outbox", null, ContentValues().apply {
            put("entity_type", entityType); put("entity_id", entityId); put("operation", operation)
            put("payload", payload); put("created_at", System.currentTimeMillis())
        })
    }

    @Synchronized fun getPendingSyncOperations(limit: Int = 100): List<SyncOperation> {
        val result = mutableListOf<SyncOperation>()
        readableDatabase.query("sync_outbox", null, null, null, null, null, "created_at ASC, id ASC", limit.coerceIn(1, 500).toString()).use { c ->
            while (c.moveToNext()) result += SyncOperation(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("entity_type")),
                c.getLong(c.getColumnIndexOrThrow("entity_id")), c.getString(c.getColumnIndexOrThrow("operation")),
                c.getString(c.getColumnIndexOrThrow("payload")), c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getInt(c.getColumnIndexOrThrow("attempts")))
        }
        return result
    }

    @Synchronized fun markSyncOperationComplete(id: Long) {
        writableDatabase.delete("sync_outbox", "id=?", arrayOf(id.toString()))
    }

    @Synchronized fun markSyncOperationFailed(id: Long, error: String?) {
        writableDatabase.execSQL("UPDATE sync_outbox SET attempts=attempts+1, last_error=? WHERE id=?",
            arrayOf(error?.take(500), id))
    }


    @Synchronized fun createRide(startedAt: Long, activityName: String = "Đạp xe"): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("rides", null, ContentValues().apply {
                val safeName = activityName.trim().ifBlank { "Đạp xe" }.take(80)
                put("name", safeName); put("started_at", startedAt); put("vehicle_type", vehicleTypeForName(safeName))
            })
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
            return id
        } finally { db.endTransaction() }
    }

    /** Inserts cloud-restored rides without generating another sync-outbox event. */
    @Synchronized fun hasRide(startedAt: Long, name: String): Boolean {
        readableDatabase.query("rides", arrayOf("id"), "started_at=? AND name=?", arrayOf(startedAt.toString(), name), null, null, null, "1").use { return it.moveToFirst() }
    }

    @Synchronized fun importCloudRide(name: String, startedAt: Long, endedAt: Long, distanceM: Double,
        movingSeconds: Long, avgSpeedKmh: Double, maxSpeedKmh: Double, elevationGainM: Double, calories: Int): Long {
        return writableDatabase.insertOrThrow("rides", null, ContentValues().apply {
            put("name", name.take(80)); put("started_at", startedAt); put("ended_at", endedAt)
            put("distance_m", distanceM); put("moving_seconds", movingSeconds); put("avg_speed_kmh", avgSpeedKmh)
            put("max_speed_kmh", maxSpeedKmh); put("elevation_gain_m", elevationGainM); put("calories", calories)
            put("vehicle_type", vehicleTypeForName(name))
        })
    }

    @Synchronized fun importCloudPoint(rideId: Long, lat: Double, lon: Double, altitude: Double?, speed: Double, time: Long) {
        writableDatabase.insert("track_points", null, ContentValues().apply {
            put("ride_id", rideId); put("latitude", lat); put("longitude", lon)
            if (altitude != null) put("altitude", altitude) else putNull("altitude")
            put("speed_mps", speed); put("timestamp", time)
        })
    }

    @Synchronized fun addPoint(
        rideId: Long, lat: Double, lon: Double, altitude: Double?, speed: Float,
        accuracy: Float?, time: Long, vehicleType: String = "Khác"
    ) {
        writableDatabase.insert("track_points", null, ContentValues().apply {
            put("ride_id", rideId); put("latitude", lat); put("longitude", lon)
            if (altitude != null) put("altitude", altitude) else putNull("altitude")
            put("speed_mps", speed); if (accuracy != null) put("accuracy", accuracy) else putNull("accuracy")
            put("timestamp", time); put("vehicle_type", vehicleType.take(40))
        })
    }

    /** Mark a continuous ride as mixed-vehicle while each GPS sample retains its own vehicle type. */
    @Synchronized fun markRideMultiVehicle(rideId: Long) {
        if (rideId <= 0L) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("rides", ContentValues().apply { put("vehicle_type", "Nhiều phương tiện") },
                "id=?", arrayOf(rideId.toString()))
            enqueueSync(db, "ride", rideId, "upsert")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun finishRide(id: Long, endedAt: Long, distanceM: Double, movingSeconds: Long,
                                 avgSpeedKmh: Double, maxSpeedKmh: Double, elevationGainM: Double,
                                 calories: Int, gpxPath: String?) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("rides", ContentValues().apply {
                put("ended_at", endedAt); put("distance_m", distanceM); put("moving_seconds", movingSeconds)
                put("avg_speed_kmh", avgSpeedKmh); put("max_speed_kmh", maxSpeedKmh)
                put("elevation_gain_m", elevationGainM); put("calories", calories); put("gpx_path", gpxPath)
            }, "id=?", arrayOf(id.toString()))
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }


    @Synchronized fun getUnfinishedRide(): Ride? {
        readableDatabase.query("rides", null, "ended_at=0", null, null, null, "started_at DESC", "1").use { c ->
            if (!c.moveToFirst()) return null
            return Ride(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("name")),
                c.getLong(c.getColumnIndexOrThrow("started_at")), c.getLong(c.getColumnIndexOrThrow("ended_at")),
                c.getDouble(c.getColumnIndexOrThrow("distance_m")), c.getLong(c.getColumnIndexOrThrow("moving_seconds")),
                c.getDouble(c.getColumnIndexOrThrow("avg_speed_kmh")), c.getDouble(c.getColumnIndexOrThrow("max_speed_kmh")),
                c.getDouble(c.getColumnIndexOrThrow("elevation_gain_m")), c.getInt(c.getColumnIndexOrThrow("calories")),
                c.getString(c.getColumnIndexOrThrow("gpx_path")), c.getString(c.getColumnIndexOrThrow("vehicle_type")) ?: "Khác")
        }
    }

    @Synchronized fun getTrackLocations(rideId: Long): List<android.location.Location> {
        val result = mutableListOf<android.location.Location>()
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) {
                val loc = android.location.Location("vutaride-recovery")
                loc.latitude = c.getDouble(0); loc.longitude = c.getDouble(1)
                if (!c.isNull(2)) loc.altitude = c.getDouble(2)
                loc.speed = c.getDouble(3).toFloat(); loc.time = c.getLong(4)
                result += loc
            }
        }
        return result
    }

    @Synchronized fun listRides(): List<Ride> {
        val result = mutableListOf<Ride>()
        readableDatabase.query("rides", null, "ended_at>0", null, null, null, "started_at DESC").use { c ->
            while (c.moveToNext()) result += Ride(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("name")),
                c.getLong(c.getColumnIndexOrThrow("started_at")), c.getLong(c.getColumnIndexOrThrow("ended_at")),
                c.getDouble(c.getColumnIndexOrThrow("distance_m")), c.getLong(c.getColumnIndexOrThrow("moving_seconds")),
                c.getDouble(c.getColumnIndexOrThrow("avg_speed_kmh")), c.getDouble(c.getColumnIndexOrThrow("max_speed_kmh")),
                c.getDouble(c.getColumnIndexOrThrow("elevation_gain_m")), c.getInt(c.getColumnIndexOrThrow("calories")),
                c.getString(c.getColumnIndexOrThrow("gpx_path")), c.getString(c.getColumnIndexOrThrow("vehicle_type")) ?: "Khác")
        }
        return result
    }

    /** Streams persisted track points in timestamp order without materializing a long ride in RAM. */
    @Synchronized fun forEachTrackPoint(rideId: Long, visitor: (TrackPoint) -> Unit) {
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp", "vehicle_type"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) visitor(TrackPoint(
                c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2),
                c.getDouble(3), c.getLong(4), c.getString(5) ?: "Khác"
            ))
        }
    }

    @Synchronized fun getLastTrackPoint(rideId: Long): TrackPoint? {
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp", "vehicle_type"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp DESC", "1").use { c ->
            if (!c.moveToFirst()) return null
            return TrackPoint(c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2), c.getDouble(3), c.getLong(4), c.getString(5) ?: "Khác")
        }
    }

    @Synchronized fun getTrackPointCount(rideId: Long): Long {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM track_points WHERE ride_id=?", arrayOf(rideId.toString())).use { c ->
            return if (c.moveToFirst()) c.getLong(0) else 0L
        }
    }

    @Synchronized fun getTrackPoints(rideId: Long): List<TrackPoint> {
        val result = mutableListOf<TrackPoint>()
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp", "vehicle_type"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) result += TrackPoint(
                c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2),
                c.getDouble(3), c.getLong(4), c.getString(5) ?: "Khác"
            )
        }
        return result
    }

    @Synchronized fun renameRide(id: Long, name: String) {
        val safeName = name.trim().take(80)
        if (safeName.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("rides", ContentValues().apply { put("name", safeName) }, "id=?", arrayOf(id.toString()))
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun deleteRide(id: Long) {
        val db = writableDatabase
        var gpxPath: String? = null
        db.query("rides", arrayOf("gpx_path"), "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            if (c.moveToFirst()) gpxPath = c.getString(0)
        }
        db.beginTransaction()
        try {
            enqueueSync(db, "ride", id, "delete")
            db.delete("track_points", "ride_id=?", arrayOf(id.toString()))
            db.delete("rides", "id=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        // Remove the exported GPX only after the database deletion succeeds.
        gpxPath?.takeIf { it.isNotBlank() }?.let { path ->
            try { File(path).delete() } catch (_: SecurityException) { }
        }
    }

    data class ExpenseRecord(
        val id: Long, val rideId: Long?, val vehicleId: String?, val category: String,
        val amount: Double, val quantity: Double, val unit: String, val note: String, val occurredAt: Long
    )

    @Synchronized fun saveVehicleProfile(profile: VutaIntelligenceEngine.VehicleProfile) {
        require(profile.id.isNotBlank() && profile.displayName.isNotBlank())
        val db = writableDatabase
        db.insertWithOnConflict("vehicle_profiles", null, ContentValues().apply {
            put("vehicle_id", profile.id.take(100))
            put("vehicle_type", VutaIntelligenceEngine.normalizeVehicleType(profile.type))
            put("display_name", profile.displayName.take(100))
            put("speed_limit_kmh", VutaIntelligenceEngine.speedLimitFor(profile, 50.0))
            put("fuel_kind", profile.fuelKind.take(30))
            put("consumption_per_100", profile.consumptionPer100Km.coerceAtLeast(0.0))
            put("battery_kwh", profile.batteryKwh.coerceAtLeast(0.0))
            put("updated_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
        enqueueSync(db, "vehicle_profile", profile.id.hashCode().toLong(), "upsert", profile.displayName.take(100))
    }

    @Synchronized fun recordRideEvent(rideId: Long, eventType: String, payload: String = "", occurredAt: Long = System.currentTimeMillis()): Long {
        require(rideId > 0L && eventType.isNotBlank())
        val values = ContentValues().apply {
            put("ride_id", rideId); put("event_type", eventType.take(60))
            put("payload", payload.take(2000)); put("occurred_at", occurredAt)
        }
        val db = writableDatabase
        val id = db.insertOrThrow("ride_events", null, values)
        enqueueSync(db, "ride_event", id, "upsert", eventType.take(60))
        return id
    }

    @Synchronized fun addTripExpense(rideId: Long?, vehicleId: String?, category: String,
                                     amount: Double, quantity: Double = 0.0, unit: String = "",
                                     note: String = "", occurredAt: Long = System.currentTimeMillis()): Long {
        require(category.isNotBlank() && amount.isFinite() && amount >= 0.0)
        require(quantity.isFinite() && quantity >= 0.0)
        val db = writableDatabase
        val id = db.insertOrThrow("trip_expenses", null, ContentValues().apply {
            if (rideId != null && rideId > 0L) put("ride_id", rideId) else putNull("ride_id")
            put("vehicle_id", vehicleId?.take(100)); put("category", category.take(50))
            put("amount", amount); put("quantity", quantity); put("unit", unit.take(20))
            put("note", note.take(500)); put("occurred_at", occurredAt)
        })
        enqueueSync(db, "trip_expense", id, "upsert")
        return id
    }

    @Synchronized fun listTripExpenses(limit: Int = 500): List<ExpenseRecord> {
        val rows = mutableListOf<ExpenseRecord>()
        readableDatabase.query("trip_expenses", null, null, null, null, null,
            "occurred_at DESC, id DESC", limit.coerceIn(1, 2000).toString()).use { c ->
            while (c.moveToNext()) rows += ExpenseRecord(
                c.getLong(c.getColumnIndexOrThrow("id")),
                if (c.isNull(c.getColumnIndexOrThrow("ride_id"))) null else c.getLong(c.getColumnIndexOrThrow("ride_id")),
                c.getString(c.getColumnIndexOrThrow("vehicle_id")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getDouble(c.getColumnIndexOrThrow("quantity")),
                c.getString(c.getColumnIndexOrThrow("unit")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getLong(c.getColumnIndexOrThrow("occurred_at")))
        }
        return rows
    }

    @Synchronized fun addSportMetric(rideId: Long, key: String, value: Double, unit: String,
                                     source: String = "gps", recordedAt: Long = System.currentTimeMillis()): Long {
        require(rideId > 0L && key.isNotBlank() && value.isFinite())
        val db = writableDatabase
        val id = db.insertOrThrow("sport_metrics", null, ContentValues().apply {
            put("ride_id", rideId); put("metric_key", key.take(60)); put("metric_value", value)
            put("unit", unit.take(20)); put("source", source.take(30)); put("recorded_at", recordedAt)
        })
        enqueueSync(db, "sport_metric", id, "upsert")
        return id
    }

    @Synchronized fun addEvChargeSession(vehicleId: String, startedAt: Long, endedAt: Long,
                                         startPercent: Double, endPercent: Double, energyKwh: Double,
                                         cost: Double, stationName: String = ""): Long {
        require(vehicleId.isNotBlank() && startedAt > 0L && endedAt >= startedAt)
        require(startPercent in 0.0..100.0 && endPercent in 0.0..100.0)
        require(energyKwh.isFinite() && energyKwh >= 0.0 && cost.isFinite() && cost >= 0.0)
        val db = writableDatabase
        val id = db.insertOrThrow("ev_charge_sessions", null, ContentValues().apply {
            put("vehicle_id", vehicleId.take(100)); put("started_at", startedAt); put("ended_at", endedAt)
            put("start_percent", startPercent); put("end_percent", endPercent)
            put("energy_kwh", energyKwh); put("cost", cost); put("station_name", stationName.take(160))
        })
        enqueueSync(db, "ev_charge_session", id, "upsert")
        return id
    }

    @Synchronized fun saveRoadReport(reportId: String, reportType: String, latitude: Double, longitude: Double,
                                     note: String, createdAt: Long, expiresAt: Long) {
        require(reportId.isNotBlank() && reportType.isNotBlank())
        require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0)
        require(createdAt > 0L && expiresAt > createdAt)
        writableDatabase.insertWithOnConflict("road_reports", null, ContentValues().apply {
            put("report_id", reportId.take(100)); put("report_type", reportType.take(50))
            put("latitude", latitude); put("longitude", longitude); put("note", note.take(500))
            put("status", "pending"); put("confirmations", 0); put("created_at", createdAt); put("expires_at", expiresAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized fun setCloudSyncState(key: String, value: String) {
        require(key.isNotBlank())
        writableDatabase.insertWithOnConflict("cloud_sync_state", null, ContentValues().apply {
            put("state_key", key.take(100)); put("state_value", value.take(2000)); put("updated_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized fun getCloudSyncState(key: String): String? {
        readableDatabase.query("cloud_sync_state", arrayOf("state_value"), "state_key=?",
            arrayOf(key), null, null, null, "1").use { c -> return if (c.moveToFirst()) c.getString(0) else null }
    }

    data class MaintenanceRecord(
        val id: Long, val vehicleId: String, val category: String, val description: String,
        val odometerKm: Double, val cost: Double, val nextDueOdometerKm: Double?,
        val nextDueAt: Long?, val completedAt: Long
    )

    @Synchronized fun addMaintenanceRecord(vehicleId: String, category: String, description: String,
        odometerKm: Double, cost: Double, nextDueOdometerKm: Double? = null, nextDueAt: Long? = null,
        completedAt: Long = System.currentTimeMillis()): Long {
        require(vehicleId.isNotBlank() && category.isNotBlank())
        require(odometerKm.isFinite() && odometerKm >= 0.0 && cost.isFinite() && cost >= 0.0)
        require(nextDueOdometerKm == null || (nextDueOdometerKm.isFinite() && nextDueOdometerKm >= odometerKm))
        val db = writableDatabase
        val id = db.insertOrThrow("vehicle_maintenance", null, ContentValues().apply {
            put("vehicle_id", vehicleId.take(100)); put("category", category.take(60)); put("description", description.take(500))
            put("odometer_km", odometerKm); put("cost", cost)
            if (nextDueOdometerKm == null) putNull("next_due_odometer_km") else put("next_due_odometer_km", nextDueOdometerKm)
            if (nextDueAt == null) putNull("next_due_at") else put("next_due_at", nextDueAt)
            put("completed_at", completedAt)
        })
        enqueueSync(db, "maintenance", id, "upsert")
        return id
    }

    @Synchronized fun listMaintenanceRecords(vehicleId: String, limit: Int = 100): List<MaintenanceRecord> {
        val result = mutableListOf<MaintenanceRecord>()
        readableDatabase.query("vehicle_maintenance", null, "vehicle_id=?", arrayOf(vehicleId), null, null,
            "completed_at DESC, id DESC", limit.coerceIn(1, 500).toString()).use { c ->
            while (c.moveToNext()) {
                val dueOdo = c.getColumnIndexOrThrow("next_due_odometer_km")
                val dueAt = c.getColumnIndexOrThrow("next_due_at")
                result += MaintenanceRecord(c.getLong(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("vehicle_id")), c.getString(c.getColumnIndexOrThrow("category")),
                    c.getString(c.getColumnIndexOrThrow("description")), c.getDouble(c.getColumnIndexOrThrow("odometer_km")),
                    c.getDouble(c.getColumnIndexOrThrow("cost")), if (c.isNull(dueOdo)) null else c.getDouble(dueOdo),
                    if (c.isNull(dueAt)) null else c.getLong(dueAt), c.getLong(c.getColumnIndexOrThrow("completed_at")))
            }
        }
        return result
    }

    @Synchronized fun recordPersonalBest(activityType: String, recordKey: String, value: Double,
        unit: String, rideId: Long?, achievedAt: Long = System.currentTimeMillis()): Long {
        require(activityType.isNotBlank() && recordKey.isNotBlank() && value.isFinite() && value >= 0.0)
        val db = writableDatabase
        val id = db.insertOrThrow("sport_personal_records", null, ContentValues().apply {
            put("activity_type", activityType.take(40)); put("record_key", recordKey.take(60)); put("record_value", value)
            put("unit", unit.take(20)); if (rideId == null) putNull("ride_id") else put("ride_id", rideId)
            put("achieved_at", achievedAt)
        })
        enqueueSync(db, "sport_record", id, "upsert")
        return id
    }

    @Synchronized fun recordSafetyAlert(eventKey: String, emittedAt: Long = System.currentTimeMillis()): Boolean {
        require(eventKey.isNotBlank() && emittedAt > 0L)
        val db = writableDatabase
        val existing = db.query("safety_alert_history", arrayOf("last_emitted_at", "emission_count"),
            "event_key=?", arrayOf(eventKey), null, null, null, "1")
        var last = 0L; var count = 0
        existing.use { if (it.moveToFirst()) { last = it.getLong(0); count = it.getInt(1) } }
        if (!VutaIntelligenceEngine.shouldEmitSafetyAlert(eventKey, emittedAt, last)) return false
        db.insertWithOnConflict("safety_alert_history", null, ContentValues().apply {
            put("event_key", eventKey.take(160)); put("last_emitted_at", emittedAt); put("emission_count", count + 1)
        }, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    @Synchronized fun cacheCharger(chargerId: String, name: String, latitude: Double, longitude: Double,
        operator: String, connectors: String, powerKw: Double, source: String, sourceUrl: String,
        observedAt: Long, expiresAt: Long) {
        require(chargerId.isNotBlank() && name.isNotBlank() && source.isNotBlank())
        require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0)
        require(powerKw.isFinite() && powerKw >= 0.0 && observedAt > 0L && expiresAt > observedAt)
        writableDatabase.insertWithOnConflict("charger_directory", null, ContentValues().apply {
            put("charger_id", chargerId.take(160)); put("name", name.take(160)); put("latitude", latitude); put("longitude", longitude)
            put("operator", operator.take(100)); put("connector_types", connectors.take(300)); put("power_kw", powerKw)
            put("source", source.take(60)); put("source_url", sourceUrl.take(500)); put("observed_at", observedAt); put("expires_at", expiresAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized fun purgeExpiredChargerCache(nowMs: Long = System.currentTimeMillis()): Int =
        writableDatabase.delete("charger_directory", "expires_at<=?", arrayOf(nowMs.toString()))

    @Synchronized fun recordSyncConflict(entityType: String, entityId: String, localPayload: String,
        remotePayload: String, detectedAt: Long = System.currentTimeMillis()): Long {
        require(entityType.isNotBlank() && entityId.isNotBlank() && detectedAt > 0L)
        return writableDatabase.insertOrThrow("cloud_sync_conflicts", null, ContentValues().apply {
            put("entity_type", entityType.take(60)); put("entity_id", entityId.take(160))
            put("local_payload", localPayload.take(8000)); put("remote_payload", remotePayload.take(8000))
            put("detected_at", detectedAt); put("resolution", "pending")
        })
    }

    @Synchronized fun resolveSyncConflict(conflictId: Long, resolution: String): Boolean {
        require(conflictId > 0L && resolution in setOf("local", "remote", "merged", "dismissed"))
        val changed = writableDatabase.update("cloud_sync_conflicts", ContentValues().apply {
            put("resolution", resolution)
        }, "id=? AND resolution='pending'", arrayOf(conflictId.toString()))
        return changed > 0
    }

}
