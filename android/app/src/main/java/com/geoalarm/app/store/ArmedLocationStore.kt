package com.geoalarm.app.store

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ArmedLocation(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val outerRadiusMeters: Float,
    val innerRadiusMeters: Float,
    val pollIntervalMs: Long,
    val alarmLoopDurationMs: Long,
    val autoStopTimeoutMs: Long
)

/** Persists armed geofences natively so state survives app kill and JS bridge restarts. */
class ArmedLocationStore(context: Context) {
    private val prefs = context.getSharedPreferences("geoalarm_armed_locations", Context.MODE_PRIVATE)

    fun getAll(): List<ArmedLocation> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            ArmedLocation(
                id = o.getString("id"),
                name = o.getString("name"),
                lat = o.getDouble("lat"),
                lng = o.getDouble("lng"),
                outerRadiusMeters = o.getDouble("outerRadiusMeters").toFloat(),
                innerRadiusMeters = o.getDouble("innerRadiusMeters").toFloat(),
                pollIntervalMs = o.getLong("pollIntervalMs"),
                alarmLoopDurationMs = o.getLong("alarmLoopDurationMs"),
                autoStopTimeoutMs = o.getLong("autoStopTimeoutMs")
            )
        }
    }

    fun get(id: String): ArmedLocation? = getAll().find { it.id == id }

    fun put(location: ArmedLocation) {
        val remaining = getAll().filter { it.id != location.id }
        save(remaining + location)
    }

    fun remove(id: String) {
        save(getAll().filter { it.id != id })
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun save(locations: List<ArmedLocation>) {
        val array = JSONArray()
        locations.forEach { l ->
            array.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("lat", l.lat)
                    put("lng", l.lng)
                    put("outerRadiusMeters", l.outerRadiusMeters)
                    put("innerRadiusMeters", l.innerRadiusMeters)
                    put("pollIntervalMs", l.pollIntervalMs)
                    put("alarmLoopDurationMs", l.alarmLoopDurationMs)
                    put("autoStopTimeoutMs", l.autoStopTimeoutMs)
                }
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    companion object {
        private const val KEY = "armed_locations_json"
    }
}
