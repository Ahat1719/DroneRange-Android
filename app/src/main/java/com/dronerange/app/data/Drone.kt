package com.dronerange.app.data

import org.json.JSONArray
import org.json.JSONObject

data class Drone(
    val id: Long,
    val name: String,
    val manufacturer: String,
    val category: String,
    val enduranceMinutes: Int,
    val cruiseSpeedKmh: Double,
    val controlRangeKm: Double,
    val batteryMah: Int,
    val notes: String = "",
    val isCustom: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("manufacturer", manufacturer)
        put("category", category)
        put("enduranceMinutes", enduranceMinutes)
        put("cruiseSpeedKmh", cruiseSpeedKmh)
        put("controlRangeKm", controlRangeKm)
        put("batteryMah", batteryMah)
        put("notes", notes)
        put("isCustom", isCustom)
    }

    companion object {
        fun fromJson(obj: JSONObject): Drone? {
            val name = obj.optString("name").trim()
            val endurance = obj.optInt("enduranceMinutes", -1)
            val speed = obj.optDouble("cruiseSpeedKmh", -1.0)
            if (name.isEmpty() || endurance <= 0 || speed <= 0.0) return null
            return Drone(
                id = obj.optLong("id", System.currentTimeMillis()),
                name = name,
                manufacturer = obj.optString("manufacturer", "Custom").ifBlank { "Custom" },
                category = obj.optString("category", "Custom").ifBlank { "Custom" },
                enduranceMinutes = endurance,
                cruiseSpeedKmh = speed,
                controlRangeKm = obj.optDouble("controlRangeKm", 0.0).coerceAtLeast(0.0),
                batteryMah = obj.optInt("batteryMah", 0).coerceAtLeast(0),
                notes = obj.optString("notes", ""),
                isCustom = obj.optBoolean("isCustom", true)
            )
        }

        fun listToJson(drones: List<Drone>): String =
            JSONArray().apply { drones.forEach { put(it.toJson()) } }.toString()

        fun listFromJson(raw: String): List<Drone> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        fromJson(obj)?.let(::add)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

object DroneRepository {
    val starterDrones: List<Drone> = listOf(
        Drone(
            id = 1L,
            name = "Mavic 3",
            manufacturer = "DJI",
            category = "Camera",
            enduranceMinutes = 46,
            cruiseSpeedKmh = 36.0,
            controlRangeKm = 15.0,
            batteryMah = 5000,
            notes = "Illustrative starter profile. Verify variant and local limits."
        ),
        Drone(
            id = 2L,
            name = "Mini 4 Pro",
            manufacturer = "DJI",
            category = "Camera",
            enduranceMinutes = 34,
            cruiseSpeedKmh = 28.0,
            controlRangeKm = 10.0,
            batteryMah = 2590,
            notes = "Illustrative starter profile. Verify variant and local limits."
        ),
        Drone(
            id = 3L,
            name = "EVO Max 4T",
            manufacturer = "Autel",
            category = "Industrial",
            enduranceMinutes = 42,
            cruiseSpeedKmh = 40.0,
            controlRangeKm = 20.0,
            batteryMah = 8070,
            notes = "Illustrative starter profile. Verify variant and local limits."
        ),
        Drone(
            id = 4L,
            name = "ANAFI Ai",
            manufacturer = "Parrot",
            category = "Industrial",
            enduranceMinutes = 32,
            cruiseSpeedKmh = 36.0,
            controlRangeKm = 4.0,
            batteryMah = 6800,
            notes = "Illustrative starter profile. Verify variant and local limits."
        ),
        Drone(
            id = 5L,
            name = "FPV Custom 5-inch",
            manufacturer = "Custom",
            category = "FPV",
            enduranceMinutes = 6,
            cruiseSpeedKmh = 55.0,
            controlRangeKm = 2.0,
            batteryMah = 1500,
            notes = "Starter example; replace with measured aircraft data."
        ),
        Drone(
            id = 6L,
            name = "Matrice 350 RTK",
            manufacturer = "DJI",
            category = "Industrial",
            enduranceMinutes = 55,
            cruiseSpeedKmh = 45.0,
            controlRangeKm = 20.0,
            batteryMah = 5880,
            notes = "Illustrative starter profile without payload."
        ),
        Drone(
            id = 7L,
            name = "Autel Dragonfish Lite",
            manufacturer = "Autel",
            category = "Industrial",
            enduranceMinutes = 129,
            cruiseSpeedKmh = 61.0,
            controlRangeKm = 30.0,
            batteryMah = 12800,
            notes = "Illustrative starter profile; check mission rules."
        ),
        Drone(
            id = 8L,
            name = "LR7 Long Range",
            manufacturer = "Custom",
            category = "FPV",
            enduranceMinutes = 24,
            cruiseSpeedKmh = 65.0,
            controlRangeKm = 12.0,
            batteryMah = 6000,
            notes = "Illustrative custom LR profile; verify link budget."
        )
    )
}
