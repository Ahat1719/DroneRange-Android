package com.dronerange.app.data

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
)

object DroneRepository {
    val starterDrones = listOf(
        Drone(1, "Mavic 3", "DJI", "Camera", 46, 36.0, 15.0, 5000,
            "Illustrative profile. Verify exact variant and local limits."),
        Drone(2, "Mini 4 Pro", "DJI", "Camera", 34, 28.0, 10.0, 2590,
            "Illustrative profile. Verify exact variant and local limits."),
        Drone(3, "EVO Max 4T", "Autel", "Industrial", 42, 40.0, 20.0, 8070,
            "Illustrative profile. Verify exact variant and local limits."),
        Drone(4, "ANAFI Ai", "Parrot", "Industrial", 32, 36.0, 4.0, 6800,
            "Illustrative profile. Verify exact variant and local limits."),
        Drone(5, "FPV Custom 5-inch", "Custom", "FPV", 6, 55.0, 2.0, 1500,
            "Starter example; replace with measured aircraft data.")
    )
}
