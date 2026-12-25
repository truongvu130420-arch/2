package com.vutaride.app

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val FuelVehicles = listOf("Xe máy", "Ô tô con", "Xe tải", "Xe đạp")
private val FuelKinds = listOf("Xăng", "Dầu diesel", "Điện", "Không dùng nhiên liệu")
private val FuelPanel = Color(0xFF111C28)
private val FuelAccent = Color(0xFFE7C98E)

private data class FuelEntry(
    val id: String, val time: Long, val odometerKm: Double, val liters: Double,
    val pricePerLiter: Double, val totalCost: Double, val fullTank: Boolean, val note: String
)
private data class MaintenanceEntry(
    val id: String, val time: Long, val odometerKm: Double, val category: String,
    val description: String, val cost: Double, val nextDueOdoKm: Double = 0.0,
    val nextDueTime: Long = 0L
)
private data class FuelProfile(
    val id: String, val vehicle: String, val fuel: String, val tankCapacity: Double,
    val entries: List<FuelEntry>, val plate: String = "", val make: String = "",
    val model: String = "", val year: Int = 0, val standardL100: Double = 0.0,
    val currentOdo: Double = 0.0, val note: String = "", val maintenance: List<MaintenanceEntry> = emptyList()
)

private class FuelStore(context: Context) {
    private val prefs = context.getSharedPreferences("vutaride_fuel_v2", Context.MODE_PRIVATE)
    private val legacy = context.getSharedPreferences("vutaride_fuel_v1", Context.MODE_PRIVATE)
    private fun default(vehicle: String, plate: String = "") = FuelProfile(
        UUID.randomUUID().toString(), vehicle,
        if (vehicle == "Xe tải") "Dầu diesel" else if (vehicle == "Xe đạp") "Không dùng nhiên liệu" else "Xăng",
        0.0, emptyList(), plate
    )
    fun loadAll(): List<FuelProfile> {
        val raw = prefs.getString("profiles", null)
        if (raw != null) return decodeAll(raw).ifEmpty { listOf(default("Xe máy")) }
        // One-time migration: retain each legacy vehicle-category profile and its complete history.
        val migrated = FuelVehicles.mapNotNull { vehicle ->
            legacy.getString("profile_$vehicle", null)?.let { decodeOne(it, vehicle) }
        }
        val result = if (migrated.isEmpty()) listOf(default("Xe máy")) else migrated
        saveAll(result)
        return result
    }
    private fun decodeAll(raw: String): List<FuelProfile> = try {
        val a = JSONArray(raw)
        buildList { for (i in 0 until a.length()) a.optJSONObject(i)?.let { add(decodeObject(it)) } }
    } catch (_: Exception) { emptyList() }
    private fun decodeOne(raw: String, vehicle: String): FuelProfile = try {
        decodeObject(JSONObject(raw), vehicle)
    } catch (_: Exception) { default(vehicle) }
    private fun decodeObject(o: JSONObject, fallbackVehicle: String = "Xe máy"): FuelProfile {
        val rows = o.optJSONArray("entries") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until rows.length()) rows.optJSONObject(i)?.let { e ->
                add(FuelEntry(e.optString("id", UUID.randomUUID().toString()), e.optLong("time"),
                    e.optDouble("odometerKm"), e.optDouble("liters"), e.optDouble("pricePerLiter"),
                    e.optDouble("totalCost"), e.optBoolean("fullTank"), e.optString("note")))
            }
        }
        val maintenanceRows = o.optJSONArray("maintenance") ?: JSONArray()
        val maintenance = buildList {
            for (i in 0 until maintenanceRows.length()) maintenanceRows.optJSONObject(i)?.let { m ->
                add(MaintenanceEntry(m.optString("id", UUID.randomUUID().toString()), m.optLong("time"),
                    m.optDouble("odometerKm"), m.optString("category", "Bảo dưỡng"), m.optString("description"),
                    m.optDouble("cost"), m.optDouble("nextDueOdoKm"), m.optLong("nextDueTime")))
            }
        }
        return FuelProfile(o.optString("id", UUID.randomUUID().toString()),
            o.optString("vehicle", fallbackVehicle), o.optString("fuel", "Xăng"),
            o.optDouble("tankCapacity"), entries.sortedByDescending { it.time }, o.optString("plate"),
            o.optString("make"), o.optString("model"), o.optInt("year"),
            o.optDouble("standardL100"), o.optDouble("currentOdo"), o.optString("note"), maintenance)
    }
    fun saveAll(profiles: List<FuelProfile>) {
        val a = JSONArray()
        profiles.forEach { p ->
            val rows = JSONArray()
            p.entries.sortedBy { it.time }.forEach { e ->
                rows.put(JSONObject().put("id",e.id).put("time",e.time).put("odometerKm",e.odometerKm)
                    .put("liters",e.liters).put("pricePerLiter",e.pricePerLiter).put("totalCost",e.totalCost)
                    .put("fullTank",e.fullTank).put("note",e.note))
            }
            val maintenanceRows = JSONArray()
            p.maintenance.forEach { m -> maintenanceRows.put(JSONObject().put("id",m.id).put("time",m.time)
                .put("odometerKm",m.odometerKm).put("category",m.category).put("description",m.description)
                .put("cost",m.cost).put("nextDueOdoKm",m.nextDueOdoKm).put("nextDueTime",m.nextDueTime)) }
            a.put(JSONObject().put("id",p.id).put("vehicle",p.vehicle).put("fuel",p.fuel)
                .put("tankCapacity",p.tankCapacity).put("entries",rows).put("plate",p.plate)
                .put("make",p.make).put("model",p.model).put("year",p.year)
                .put("standardL100",p.standardL100).put("currentOdo",p.currentOdo).put("note",p.note)
                .put("maintenance",maintenanceRows))
        }
        prefs.edit().putString("profiles",a.toString()).apply()
    }
    fun exportJson(profiles: List<FuelProfile>): String {
        saveAll(profiles)
        return prefs.getString("profiles", "[]") ?: "[]"
    }
    fun importJson(raw: String): List<FuelProfile> {
        val imported = decodeAll(raw)
        require(imported.isNotEmpty()) { "Tệp sao lưu không có hồ sơ hợp lệ." }
        require(imported.all { it.plate.isNotBlank() }) { "Tệp sao lưu có hồ sơ thiếu biển số." }
        require(imported.map { it.plate.uppercase() }.distinct().size == imported.size) { "Tệp sao lưu có biển số trùng." }
        saveAll(imported)
        return imported
    }
}

@Composable
internal fun FuelManagementScreen() {
    val context = LocalContext.current
    val store = remember { FuelStore(context) }
    var profiles by remember { mutableStateOf(store.loadAll()) }
    var selectedId by remember { mutableStateOf(profiles.first().id) }
    val profile = profiles.firstOrNull { it.id == selectedId } ?: profiles.first()
    fun persist(next: FuelProfile) {
        profiles = profiles.map { if (it.id == next.id) next else it }
        store.saveAll(profiles)
    }
    fun addProfile(vehicle: String, plate: String) {
        val normalized = plate.trim().uppercase()
        if (normalized.isBlank() || profiles.any { it.plate.trim().uppercase() == normalized }) return
        val p = FuelProfile(UUID.randomUUID().toString(), vehicle,
            if (vehicle == "Xe tải") "Dầu diesel" else "Xăng", 0.0, emptyList(), normalized)
        profiles = profiles + p
        selectedId = p.id
        store.saveAll(profiles)
    }
    var showAddVehicle by remember { mutableStateOf(false) }
    var showAddFuel by remember { mutableStateOf(false) }
    var showAddMaintenance by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showResetAll by remember { mutableStateOf(false) }
    var plateInput by remember(profile.id) { mutableStateOf(profile.plate) }
    var makeInput by remember(profile.id) { mutableStateOf(profile.make) }
    var modelInput by remember(profile.id) { mutableStateOf(profile.model) }
    var yearInput by remember(profile.id) { mutableStateOf(if (profile.year > 0) profile.year.toString() else "") }
    var capacityInput by remember(profile.id) { mutableStateOf(if (profile.tankCapacity > 0) profile.tankCapacity.toString() else "") }
    var standardInput by remember(profile.id) { mutableStateOf(if (profile.standardL100 > 0) profile.standardL100.toString() else "") }
    var odoInput by remember(profile.id) { mutableStateOf(profile.currentOdo.toString()) }
    var noteInput by remember(profile.id) { mutableStateOf(profile.note) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(store.exportJson(profiles)) }
        } catch (_: Exception) { android.widget.Toast.makeText(context,"Không thể tạo bản sao lưu.",android.widget.Toast.LENGTH_LONG).show() }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            profiles = store.importJson(raw)
            selectedId = profiles.first().id
            android.widget.Toast.makeText(context,"Đã khôi phục ${profiles.size} hồ sơ phương tiện.",android.widget.Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            android.widget.Toast.makeText(context,"Khôi phục thất bại: ${e.message ?: "Tệp không hợp lệ"}",android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) {
            val csv = buildString {
                appendLine("bien_so,loai_xe,nhien_lieu,thoi_gian,odometer_km,liters,don_gia,total_cost,do_day_binh,ghi_chu")
                profiles.forEach { p -> p.entries.forEach { e ->
                    appendLine(listOf(p.plate,p.vehicle,p.fuel,
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(Date(e.time)),
                        e.odometerKm,e.liters,e.pricePerLiter,e.totalCost,e.fullTank,e.note)
                        .joinToString(",") { "\"${it.toString().replace("\"","\"\"")}\"" })
                } }
            }
            try { context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write("\uFEFF"); it.write(csv) } }
            catch (_: Exception) { android.widget.Toast.makeText(context,"Không thể xuất CSV.",android.widget.Toast.LENGTH_LONG).show() }
        }
    }

    val sorted = profile.entries.sortedBy { it.time }
    val fullIndices = sorted.indices.filter { sorted[it].fullTank }
    val validIntervals = fullIndices.zipWithNext().mapNotNull { (a,b) ->
        val distance = sorted[b].odometerKm - sorted[a].odometerKm
        val liters = sorted.subList(a+1,b+1).sumOf { it.liters }
        if (distance > 0 && liters > 0) Triple(distance,liters,liters*100.0/distance) else null
    }
    val consumption = validIntervals.takeIf { it.isNotEmpty() }?.map { it.third }?.average()
    val kmPerLiter = consumption?.takeIf { it > 0 }?.let { 100.0/it }
    val latestFullIndex = fullIndices.lastOrNull()
    val lastFull = latestFullIndex?.let { sorted[it] }
    val latestOdo = sorted.maxOfOrNull { it.odometerKm } ?: profile.currentOdo
    val litersAfterFull = latestFullIndex?.let { idx -> sorted.drop(idx+1).sumOf { it.liters } } ?: 0.0
    val remaining = if (lastFull != null && consumption != null && profile.tankCapacity > 0)
        (profile.tankCapacity + litersAfterFull - ((latestOdo-lastFull.odometerKm).coerceAtLeast(0.0)*consumption/100.0)).coerceIn(0.0,profile.tankCapacity) else null
    val range = if (remaining != null && consumption != null && consumption > 0) remaining*100/consumption else null
    val totalCost = profile.entries.sumOf { it.totalCost }
    val maintenanceCost = profile.maintenance.sumOf { it.cost }
    val ownershipCost = totalCost + maintenanceCost
    val monthlyFuel = (0L..5L).map { offset ->
        val cal = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1); add(java.util.Calendar.MONTH, -offset.toInt()) }
        val key = "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH)}"
        val amount = profile.entries.filter { e ->
            val ec = java.util.Calendar.getInstance().apply { timeInMillis=e.time }
            ec.get(java.util.Calendar.YEAR)==cal.get(java.util.Calendar.YEAR) && ec.get(java.util.Calendar.MONTH)==cal.get(java.util.Calendar.MONTH)
        }.sumOf { it.totalCost }
        key to amount
    }.reversed()
    val nonZeroMonths = monthlyFuel.map { it.second }.filter { it > 0 }
    val forecast = if (nonZeroMonths.isNotEmpty()) nonZeroMonths.average() else 0.0
    val latestMaintenance = profile.maintenance.maxByOrNull { it.time }
    val dueSoon = latestMaintenance?.let { m ->
        (m.nextDueOdoKm > 0 && profile.currentOdo >= m.nextDueOdoKm - 500) ||
        (m.nextDueTime > 0 && m.nextDueTime - System.currentTimeMillis() <= 30L*24*60*60*1000)
    } ?: false
    val dailyCost = if (profile.entries.isNotEmpty()) totalCost /
        ((System.currentTimeMillis()-profile.entries.minOf { it.time }).coerceAtLeast(86_400_000L)/86_400_000.0).coerceAtLeast(1.0) else 0.0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("VUTARIDE · SMART VEHICLE INTELLIGENCE", color=FuelAccent, fontSize=11.sp, fontWeight=FontWeight.ExtraBold, letterSpacing=1.sp)
        Text("Quản lý phương tiện", color=Color.White, fontSize=20.sp, fontWeight=FontWeight.Black)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            profiles.forEach { p ->
                FilterChip(selected=p.id==selectedId,onClick={selectedId=p.id},label={Text(p.plate.ifBlank{"Xe chưa có biển số"}+" · "+p.vehicle,fontSize=10.sp)})
            }
            AssistChip(onClick={showAddVehicle=true},label={Text("+ Thêm xe")})
        }
        Surface(color=FuelPanel,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text("HỒ SƠ ${profile.plate.ifBlank{"CHƯA ĐẶT BIỂN SỐ"}}",color=FuelAccent,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(makeInput,{makeInput=it},label={Text("Hãng xe")},modifier=Modifier.weight(1f),singleLine=true)
                    OutlinedTextField(modelInput,{modelInput=it},label={Text("Dòng xe")},modifier=Modifier.weight(1f),singleLine=true)
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(plateInput,{plateInput=it.uppercase()},label={Text("Biển số xe")},modifier=Modifier.weight(1.2f),singleLine=true)
                    OutlinedTextField(yearInput,{yearInput=it},label={Text("Năm SX")},modifier=Modifier.weight(.8f),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.horizontalScroll(rememberScrollState())) {
                    FuelVehicles.forEach { v -> FilterChip(selected=profile.vehicle==v,onClick={persist(profile.copy(vehicle=v))},label={Text(v,fontSize=10.sp)}) }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.horizontalScroll(rememberScrollState())) {
                    FuelKinds.forEach { f -> FilterChip(selected=profile.fuel==f,onClick={persist(profile.copy(fuel=f))},label={Text(f,fontSize=10.sp)}) }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(capacityInput,{capacityInput=it},label={Text("Dung tích bình (L)")},modifier=Modifier.weight(1f),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                    OutlinedTextField(standardInput,{standardInput=it},label={Text("Chuẩn L/100km")},modifier=Modifier.weight(1f),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                }
                OutlinedTextField(odoInput,{odoInput=it},label={Text("Odometer hiện tại (km)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                OutlinedTextField(noteInput,{noteInput=it},label={Text("Ghi chú / tình trạng xe")},modifier=Modifier.fillMaxWidth())
                Button(onClick={
                    val plate=plateInput.trim().uppercase()
                    val duplicate=profiles.any{it.id!=profile.id && it.plate.equals(plate,true)}
                    if(plate.isBlank() || duplicate) android.widget.Toast.makeText(context,"Biển số phải có giá trị và không được trùng.",android.widget.Toast.LENGTH_LONG).show()
                    else {
                        val cap=capacityInput.replace(',','.').toDoubleOrNull()?:0.0
                        val standard=standardInput.replace(',','.').toDoubleOrNull()?:0.0
                        val odo=odoInput.replace(',','.').toDoubleOrNull()?:profile.currentOdo
                        persist(profile.copy(plate=plate,make=makeInput.trim(),model=modelInput.trim(),year=yearInput.toIntOrNull()?:0,
                            tankCapacity=cap.coerceAtLeast(0.0),standardL100=standard.coerceAtLeast(0.0),currentOdo=odo.coerceAtLeast(0.0),note=noteInput.trim()))
                    }
                },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=FuelAccent,contentColor=Color(0xFF17140D))) { Text("LƯU HỒ SƠ PHƯƠNG TIỆN",fontWeight=FontWeight.ExtraBold) }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick={backupLauncher.launch("vutaride_vehicle_backup.json")},modifier=Modifier.weight(1f)) { Text("SAO LƯU JSON",fontSize=10.sp) }
            OutlinedButton(onClick={restoreLauncher.launch(arrayOf("application/json","text/*"))},modifier=Modifier.weight(1f)) { Text("KHÔI PHỤC",fontSize=10.sp) }
            TextButton(onClick={showResetAll=true}) { Text("RESET TẤT CẢ",color=Color(0xFFFF8A70),fontSize=10.sp) }
        }
        Text("CHI PHÍ SỞ HỮU & DỰ BÁO",color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=13.sp)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
            FuelMetric("NHIÊN LIỆU",String.format(Locale("vi","VN"),"%,.0f đ",totalCost),Modifier.weight(1f))
            FuelMetric("BẢO DƯỠNG / SỬA CHỮA",String.format(Locale("vi","VN"),"%,.0f đ",maintenanceCost),Modifier.weight(1f))
        }
        FuelMetric("TỔNG CHI PHÍ SỞ HỮU ĐÃ GHI",String.format(Locale("vi","VN"),"%,.0f đ",ownershipCost),Modifier.fillMaxWidth())
        Surface(color=FuelPanel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("CHI PHÍ NHIÊN LIỆU THEO THÁNG",color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp)
                MonthlyFuelChart(monthlyFuel.map { it.second })
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("6 tháng gần nhất",color=Color(0xFF9EADB5),fontSize=10.sp)
                    Text("Dự báo tháng tới: ${String.format(Locale("vi","VN"),"%,.0f đ",forecast)}",color=FuelAccent,fontWeight=FontWeight.Bold,fontSize=11.sp)
                }
                Text("Ước tính bằng trung bình các tháng có phát sinh chi phí trong 6 tháng gần nhất; cần dữ liệu đều hơn để dự báo đáng tin cậy.",color=Color(0xFF9EADB5),fontSize=10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("BẢO DƯỠNG & SỬA CHỮA",color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=13.sp)
            TextButton(onClick={showAddMaintenance=true}) { Text("＋ THÊM") }
        }
        if (dueSoon) Text("⚠ Sắp đến hạn bảo dưỡng theo mốc km hoặc ngày đã nhập.",color=Color(0xFFFFB37D),fontWeight=FontWeight.Bold,fontSize=12.sp)
        if (profile.maintenance.isEmpty()) Text("Chưa có nhật ký bảo dưỡng hoặc sửa chữa.",color=Color(0xFF9EADB5),fontSize=11.sp)
        profile.maintenance.sortedByDescending { it.time }.forEach { m ->
            Surface(color=FuelPanel,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()) {
                Row(Modifier.padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text("${m.category} · ${SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date(m.time))}",color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp)
                        Text("Odo ${"%.0f".format(m.odometerKm)} km · ${m.description}",color=Color(0xFF9EADB5),fontSize=10.sp)
                        if (m.nextDueOdoKm>0 || m.nextDueTime>0) Text("Hẹn tiếp: ${if(m.nextDueOdoKm>0) "${m.nextDueOdoKm.toInt()} km" else ""}${if(m.nextDueTime>0) " · ${SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date(m.nextDueTime))}" else ""}",color=FuelAccent,fontSize=10.sp)
                    }
                    Column(horizontalAlignment=Alignment.End) {
                        Text(String.format(Locale("vi","VN"),"%,.0f đ",m.cost),color=FuelAccent,fontWeight=FontWeight.Bold,fontSize=11.sp)
                        TextButton(onClick={persist(profile.copy(maintenance=profile.maintenance.filterNot{it.id==m.id}))}) { Text("XÓA",fontSize=9.sp,color=Color(0xFFFF8A70)) }
                    }
                }
            }
        }
        Text("PHÂN TÍCH NHIÊN LIỆU",color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=13.sp)
        if(profile.fuel=="Điện" || profile.fuel=="Không dùng nhiên liệu") {
            Surface(color=FuelPanel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
                Text("Hồ sơ đã hỗ trợ loại năng lượng này. Phân tích xăng/dầu không áp dụng; cần bộ ghi nhận kWh và mức sạc riêng cho xe điện.",color=Color.White,modifier=Modifier.padding(14.dp),fontSize=12.sp)
            }
        } else {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                FuelMetric("KM/L",kmPerLiter?.let{"%.2f".format(it)}?:"Chưa đủ dữ liệu",Modifier.weight(1f))
                FuelMetric("L/100 KM",consumption?.let{"%.2f".format(it)}?:"Chưa đủ dữ liệu",Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                FuelMetric("NHIÊN LIỆU CÒN",remaining?.let{"%.1f L".format(it)}?:"Chưa ước tính",Modifier.weight(1f))
                FuelMetric("TẦM HOẠT ĐỘNG",range?.let{"%.0f km".format(it)}?:"Chưa ước tính",Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                FuelMetric("CHI PHÍ CÒN LẠI",remaining?.times(profile.entries.maxOfOrNull{it.pricePerLiter}?:0.0)?.let{String.format(Locale("vi","VN"),"%,.0f đ",it)}?:"Chưa ước tính",Modifier.weight(1f))
                FuelMetric("CHI PHÍ / NGÀY",String.format(Locale("vi","VN"),"%,.0f đ",dailyCost),Modifier.weight(1f))
            }
            FuelMetric("CHI PHÍ NHIÊN LIỆU ĐÃ GHI",String.format(Locale("vi","VN"),"%,.0f đ",totalCost),Modifier.fillMaxWidth())
            if(consumption!=null && profile.standardL100>0) {
                val delta=(consumption/profile.standardL100-1)*100
                Text("So với chuẩn: ${if(delta>0) "cao hơn" else "thấp hơn"} ${"%.1f".format(kotlin.math.abs(delta))}% · Đây là tín hiệu thống kê, không phải kết luận xe hỏng.",color=if(delta>15) Color(0xFFFFB37D) else Color(0xFF9EADB5),fontSize=11.sp)
                if(delta>20) Text("⚠ Mức tiêu hao đang cao hơn chuẩn đáng kể. Hãy kiểm tra lại dữ liệu và cân nhắc kiểm tra xe.",color=Color(0xFFFFB37D),fontSize=12.sp,fontWeight=FontWeight.Bold)
            }
            if(range!=null && range<30) Text("⚠ Nhiên liệu ước tính còn khoảng %.0f km. Nên chủ động tìm điểm tiếp nhiên liệu.".format(range),color=Color(0xFFFFB37D),fontSize=12.sp,fontWeight=FontWeight.Bold)
        }
        Button(onClick={showAddFuel=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=FuelAccent,contentColor=Color(0xFF17140D))) { Text("＋ GHI NHẬN ĐỔ NHIÊN LIỆU",fontWeight=FontWeight.ExtraBold) }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("LỊCH SỬ NHIÊN LIỆU",color=Color.White,fontWeight=FontWeight.ExtraBold)
            Row {
                TextButton(onClick={exportLauncher.launch("vutaride_fuel_history.csv")}){Text("XUẤT CSV")}
                TextButton(onClick={showClear=true},enabled=profile.entries.isNotEmpty()){Text("XÓA LỊCH SỬ",color=Color(0xFFFF8A70))}
            }
        }
        if(profile.entries.isEmpty()) Text("Chưa có dữ liệu. Chỉ số tiêu hao cần ít nhất hai lần đổ đầy bình hợp lệ.",color=Color(0xFF9EADB5),fontSize=12.sp)
        profile.entries.sortedByDescending{it.time}.forEach { e ->
            Surface(color=FuelPanel,shape=RoundedCornerShape(13.dp),modifier=Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(Date(e.time)),color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp)
                        Text("Odo %.1f km · %.2f L%s".format(e.odometerKm,e.liters,if(e.fullTank)" · Đầy bình" else ""),color=Color(0xFF9EADB5),fontSize=11.sp)
                        if(e.note.isNotBlank()) Text(e.note,color=Color(0xFF9EADB5),fontSize=10.sp)
                    }
                    Column(horizontalAlignment=Alignment.End) {
                        Text(String.format(Locale("vi","VN"),"%,.0f đ",e.totalCost),color=FuelAccent,fontWeight=FontWeight.Bold,fontSize=12.sp)
                        TextButton(onClick={persist(profile.copy(entries=profile.entries.filterNot{it.id==e.id}))}){Text("XÓA",color=Color(0xFFFF8A70),fontSize=10.sp)}
                    }
                }
            }
        }
        if (profile.fuel == "Điện") EvChargePlannerCard(profile.id)
        Text("Dữ liệu ước tính được phân biệt với số liệu ghi nhận. Mức tiêu hao chỉ tính từ các cặp lần đổ đầy bình có số km tăng hợp lệ.",color=Color(0xFF9EADB5),fontSize=10.sp)
    }
    if(showAddVehicle) AddVehicleDialog(onDismiss={showAddVehicle=false},onAdd={v,p->addProfile(v,p);showAddVehicle=false})
    if(showAddMaintenance) MaintenanceDialog(profile.currentOdo, onDismiss={showAddMaintenance=false}, onSave={odo,category,description,cost,nextKm,nextDate->
        val now = System.currentTimeMillis()
        persist(profile.copy(maintenance=profile.maintenance+MaintenanceEntry(UUID.randomUUID().toString(),now,odo,category,description,cost,nextKm,nextDate)))
        runCatching {
            val database = RideDatabase(context)
            try { database.addMaintenanceRecord(profile.id, category, description, odo, cost,
                nextKm.takeIf { it > 0.0 }, nextDate.takeIf { it > 0L }, now) } finally { database.close() }
        }
        showAddMaintenance=false
    })
    if(showAddFuel) FuelEntryDialog(onDismiss={showAddFuel=false},onSave={odo,liter,price,full,note->
        val previous=profile.entries.maxOfOrNull{it.odometerKm}?:profile.currentOdo
        if(odo<previous) android.widget.Toast.makeText(context,"Số km đồng hồ thấp hơn bản ghi gần nhất. Hãy kiểm tra lại.",android.widget.Toast.LENGTH_LONG).show()
        else {
            val now = System.currentTimeMillis()
            persist(profile.copy(currentOdo=maxOf(profile.currentOdo,odo),entries=profile.entries+FuelEntry(UUID.randomUUID().toString(),now,odo,liter,price,liter*price,full,note)))
            runCatching {
                val database = RideDatabase(context)
                try { database.addTripExpense(null, profile.id,
                    if (profile.fuel == "Điện") "Điện năng" else "Nhiên liệu", liter * price, liter,
                    if (profile.fuel == "Điện") "kWh" else "L", note, now) } finally { database.close() }
            }
        }
        showAddFuel=false
    })
    if(showClear) AlertDialog(onDismissRequest={showClear=false},title={Text("Xóa lịch sử nhiên liệu?")},text={Text("Chỉ xóa bản ghi nhiên liệu của ${profile.plate}. Hồ sơ phương tiện vẫn được giữ.")},
        confirmButton={TextButton(onClick={persist(profile.copy(entries=emptyList()));showClear=false}){Text("XÓA")}},dismissButton={TextButton(onClick={showClear=false}){Text("HỦY")}})
    if(showReset) AlertDialog(onDismissRequest={showReset=false},title={Text("Xóa hồ sơ phương tiện?")},text={Text("Hồ sơ ${profile.plate} và lịch sử liên quan sẽ bị xóa khỏi thiết bị.")},
        confirmButton={TextButton(onClick={if(profiles.size>1){profiles=profiles.filterNot{it.id==profile.id};selectedId=profiles.first().id;store.saveAll(profiles)}else{profiles=listOf(FuelProfile(UUID.randomUUID().toString(),"Xe máy","Xăng",0.0,emptyList()));selectedId=profiles.first().id;store.saveAll(profiles)};showReset=false}){Text("XÓA HỒ SƠ")}},dismissButton={TextButton(onClick={showReset=false}){Text("HỦY")}})
    if(showResetAll) AlertDialog(onDismissRequest={showResetAll=false},title={Text("Reset toàn bộ quản lý xe?")},text={Text("Toàn bộ hồ sơ và lịch sử nhiên liệu trên thiết bị sẽ bị xóa. Hãy tạo bản sao lưu JSON trước khi xác nhận.")},
        confirmButton={TextButton(onClick={profiles=listOf(FuelProfile(UUID.randomUUID().toString(),"Xe máy","Xăng",0.0,emptyList()));selectedId=profiles.first().id;store.saveAll(profiles);showResetAll=false}){Text("RESET TOÀN BỘ")}},
        dismissButton={TextButton(onClick={showResetAll=false}){Text("HỦY")}})
}

@Composable
private fun EvChargePlannerCard(vehicleId: String) {
    val context = LocalContext.current
    var capacity by remember { mutableStateOf("60") }
    var startSoc by remember { mutableStateOf("20") }
    var endSoc by remember { mutableStateOf("80") }
    var price by remember { mutableStateOf("3000") }
    var chargerKw by remember { mutableStateOf("30") }
    var consumption by remember { mutableStateOf("15") }
    var status by remember { mutableStateOf("") }
    val estimate = UltimateIntelligenceEngine.estimateCharge(
        startSoc.toDoubleOrNull() ?: Double.NaN, endSoc.toDoubleOrNull() ?: Double.NaN,
        capacity.toDoubleOrNull() ?: Double.NaN, price.toDoubleOrNull() ?: Double.NaN,
        chargerKw.toDoubleOrNull() ?: Double.NaN, consumption.toDoubleOrNull() ?: Double.NaN
    )
    Surface(color = FuelPanel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("EV INTELLIGENCE · ƯỚC TÍNH SẠC", color = FuelAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("Nhập thông số theo xe và trạm sạc; kết quả là ước tính, không phải dữ liệu BMS trực tiếp.", color = Color(0xFF9EADB5), fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(capacity, { capacity = it }, Modifier.weight(1f), label = { Text("Pin (kWh)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(consumption, { consumption = it }, Modifier.weight(1f), label = { Text("Tiêu thụ kWh/100km") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(startSoc, { startSoc = it }, Modifier.weight(1f), label = { Text("SOC bắt đầu %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(endSoc, { endSoc = it }, Modifier.weight(1f), label = { Text("SOC kết thúc %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(price, { price = it }, Modifier.weight(1f), label = { Text("Giá/kWh (đ)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(chargerKw, { chargerKw = it }, Modifier.weight(1f), label = { Text("Công suất kW") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            if (estimate != null) {
                EvResultRow("Điện năng cần nạp", "%.2f kWh".format(Locale.US, estimate.energyKwh))
                EvResultRow("Chi phí dự kiến", String.format(Locale("vi", "VN"), "%,.0f đ", estimate.cost))
                EvResultRow("Thời gian lý thuyết", "%.0f phút".format(Locale.US, estimate.durationMinutes))
                EvResultRow("Quãng đường tăng thêm", "%.0f km".format(Locale.US, estimate.addedRangeKm))
            } else Text("Thông số chưa hợp lệ. Kiểm tra SOC, dung lượng pin, giá điện, công suất và mức tiêu thụ.", color = Color(0xFFFFA58E), fontSize = 10.sp)
            Button(onClick = {
                val value = estimate
                if (value == null) status = "Không thể lưu: thông số không hợp lệ."
                else {
                    val now = System.currentTimeMillis()
                    runCatching {
                        val database = RideDatabase(context)
                        try { database.addEvChargeSession(vehicleId, now,
                            now + (value.durationMinutes * 60_000.0).toLong(),
                            startSoc.toDouble(), endSoc.toDouble(), value.energyKwh, value.cost, "Phiên sạc ước tính") }
                        finally { database.close() }
                    }.onSuccess { status = "Đã lưu phiên sạc vào lịch sử xe." }
                        .onFailure { status = "Không lưu được phiên sạc: ${it.message ?: "lỗi dữ liệu"}" }
                }
            }, enabled = estimate != null, modifier = Modifier.fillMaxWidth()) { Text("LƯU PHIÊN SẠC ƯỚC TÍNH") }
            if (status.isNotBlank()) Text(status, color = FuelAccent, fontSize = 10.sp)
        }
    }
}

@Composable
private fun EvResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFF9EADB5), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FuelMetric(label:String,value:String,modifier:Modifier=Modifier) {
    Surface(color=FuelPanel,shape=RoundedCornerShape(13.dp),modifier=modifier) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(label,color=Color(0xFF9EADB5),fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=.4.sp)
            Text(value,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.ExtraBold)
        }
    }
}
@Composable
private fun AddVehicleDialog(onDismiss:()->Unit,onAdd:(String,String)->Unit) {
    var vehicle by remember{mutableStateOf(FuelVehicles.first())}
    var plate by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Thêm phương tiện")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Mỗi biển số tạo thành một hồ sơ độc lập.",fontSize=12.sp,color=Color.Gray)
            FuelVehicles.forEach{FilterChip(selected=vehicle==it,onClick={vehicle=it},label={Text(it)})}
            OutlinedTextField(plate,{plate=it.uppercase()},label={Text("Biển số xe (bắt buộc)")},singleLine=true)
        }
    },confirmButton={TextButton(enabled=plate.isNotBlank(),onClick={onAdd(vehicle,plate)}){Text("TẠO HỒ SƠ")}},dismissButton={TextButton(onClick=onDismiss){Text("HỦY")}})
}
@Composable
private fun FuelEntryDialog(onDismiss:()->Unit,onSave:(Double,Double,Double,Boolean,String)->Unit) {
    var odo by remember{mutableStateOf("")}; var liters by remember{mutableStateOf("")}
    var price by remember{mutableStateOf("")}; var full by remember{mutableStateOf(true)}; var note by remember{mutableStateOf("")}
    val o=odo.replace(',','.').toDoubleOrNull(); val l=liters.replace(',','.').toDoubleOrNull(); val p=price.replace(',','.').toDoubleOrNull()
    val valid=o!=null&&o>=0&&l!=null&&l>0&&p!=null&&p>=0
    AlertDialog(onDismissRequest=onDismiss,title={Text("Ghi nhận lần đổ")},text={
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            OutlinedTextField(odo,{odo=it},label={Text("Số km đồng hồ")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
            OutlinedTextField(liters,{liters=it},label={Text("Số lít / kWh")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
            OutlinedTextField(price,{price=it},label={Text("Đơn giá")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(full,{full=it});Text("Đổ đầy bình")}
            OutlinedTextField(note,{note=it},label={Text("Ghi chú")},singleLine=true)
            if(l!=null&&p!=null) Text("Thành tiền: ${String.format(Locale("vi","VN"),"%,.0f đ",l*p)}",fontWeight=FontWeight.Bold)
        }
    },confirmButton={TextButton(enabled=valid,onClick={onSave(o!!,l!!,p!!,full,note.trim())}){Text("LƯU")}},dismissButton={TextButton(onClick=onDismiss){Text("HỦY")}})
}


@Composable
private fun MonthlyFuelChart(values: List<Double>) {
    val maxValue = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(112.dp)) {
        val gap = 12.dp.toPx(); val count = values.size.coerceAtLeast(1)
        val barWidth = ((size.width-gap*(count+1))/count).coerceAtLeast(5.dp.toPx())
        values.forEachIndexed { i, v ->
            val h = (v/maxValue*(size.height-8.dp.toPx())).toFloat()
            val x = gap+i*(barWidth+gap)
            drawRoundRect(FuelAccent, Offset(x,size.height-h), androidx.compose.ui.geometry.Size(barWidth,h), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
        }
    }
}

@Composable
private fun MaintenanceDialog(currentOdo: Double, onDismiss:()->Unit,
    onSave:(Double,String,String,Double,Double,Long)->Unit) {
    var odo by remember { mutableStateOf(currentOdo.toString()) }
    var category by remember { mutableStateOf("Bảo dưỡng") }
    var description by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var nextKm by remember { mutableStateOf("") }
    var nextDays by remember { mutableStateOf("") }
    val o=odo.replace(',','.').toDoubleOrNull(); val c=cost.replace(',','.').toDoubleOrNull() ?: 0.0
    val km=nextKm.replace(',','.').toDoubleOrNull() ?: 0.0
    val days=nextDays.toLongOrNull() ?: 0L
    AlertDialog(onDismissRequest=onDismiss,title={Text("Ghi nhận bảo dưỡng / sửa chữa")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Bảo dưỡng","Sửa chữa","Thay thế phụ tùng").forEach { item -> FilterChip(selected=category==item,onClick={category=item},label={Text(item,fontSize=10.sp)}) }
            }
            OutlinedTextField(odo,{odo=it},label={Text("Odometer (km)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(description,{description=it},label={Text("Hạng mục / mô tả")},singleLine=true)
            OutlinedTextField(cost,{cost=it},label={Text("Chi phí (đ)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            OutlinedTextField(nextKm,{nextKm=it},label={Text("Nhắc lại ở km (không bắt buộc)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(nextDays,{nextDays=it},label={Text("Nhắc lại sau số ngày (không bắt buộc)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }
    },confirmButton={TextButton(enabled=o!=null&&o>=0&&c>=0&&description.isNotBlank(),onClick={onSave(o!!,category,description.trim(),c,km,if(days>0)System.currentTimeMillis()+days*86400000L else 0L)}){Text("LƯU")}},dismissButton={TextButton(onClick=onDismiss){Text("HỦY")}})
}
