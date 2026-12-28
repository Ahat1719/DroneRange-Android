package com.dronerange.app.data

import android.content.Context
import java.util.Locale

enum class AppLanguage(val tag: String, val label: String) {
    ENGLISH("en", "English"),
    RUSSIAN("ru", "Русский"),
    TURKMEN("tk", "Türkmençe");

    fun toLocale(): Locale = Locale.forLanguageTag(tag)

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: RUSSIAN
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("dronerange_prefs", Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage = AppLanguage.fromTag(prefs.getString(KEY_LANG, null))
    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANG, language.tag).apply()
    }

    fun getSelectedDroneId(): Long = prefs.getLong(KEY_SELECTED_DRONE_ID, 1L)
    fun setSelectedDroneId(id: Long) {
        prefs.edit().putLong(KEY_SELECTED_DRONE_ID, id).apply()
    }

    fun getCustomDrones(): List<Drone> =
        Drone.listFromJson(prefs.getString(KEY_CUSTOM_DRONES, "").orEmpty())
            .map { it.copy(isCustom = true) }

    fun setCustomDrones(drones: List<Drone>) {
        prefs.edit().putString(KEY_CUSTOM_DRONES, Drone.listToJson(drones)).apply()
    }

    fun getStartLocation(): Pair<Double, Double> {
        val lat = prefs.getFloat(KEY_START_LAT, 50.1109f).toDouble()
        val lon = prefs.getFloat(KEY_START_LON, 8.6821f).toDouble()
        return lat to lon
    }

    fun setStartLocation(lat: Double, lon: Double) {
        prefs.edit()
            .putFloat(KEY_START_LAT, lat.toFloat())
            .putFloat(KEY_START_LON, lon.toFloat())
            .apply()
    }

    fun getSavedPoints(): List<SavedPoint> =
        SavedPoint.listFromJson(prefs.getString(KEY_SAVED_POINTS, "").orEmpty())

    fun setSavedPoints(points: List<SavedPoint>) {
        prefs.edit().putString(KEY_SAVED_POINTS, SavedPoint.listToJson(points)).apply()
    }

    private companion object {
        const val KEY_LANG = "language_tag"
        const val KEY_SELECTED_DRONE_ID = "selected_drone_id"
        const val KEY_CUSTOM_DRONES = "custom_drones_json"
        const val KEY_START_LAT = "start_lat"
        const val KEY_START_LON = "start_lon"
        const val KEY_SAVED_POINTS = "saved_points_json"
    }
}
