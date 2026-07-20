package com.geoalarm.app

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.geoalarm.app.alarm.AlarmController
import com.geoalarm.app.geofence.OuterGeofenceManager
import com.geoalarm.app.service.AlarmForegroundService
import com.geoalarm.app.store.ArmedLocation
import com.geoalarm.app.store.ArmedLocationStore
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission

@CapacitorPlugin(
    name = "GeoAlarm",
    permissions = [
        Permission(
            strings = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION],
            alias = GeoAlarmPlugin.FOREGROUND_ALIAS
        ),
        Permission(
            strings = [Manifest.permission.ACCESS_BACKGROUND_LOCATION],
            alias = GeoAlarmPlugin.BACKGROUND_ALIAS
        )
    ]
)
class GeoAlarmPlugin : Plugin() {

    private lateinit var store: ArmedLocationStore
    private lateinit var geofenceManager: OuterGeofenceManager

    companion object {
        const val FOREGROUND_ALIAS = "foreground"
        const val BACKGROUND_ALIAS = "background"
    }

    override fun load() {
        super.load()
        store = ArmedLocationStore(context)
        geofenceManager = OuterGeofenceManager(context)
        AlarmController.listener = object : AlarmController.AlarmEventListener {
            override fun onAlarmFired(location: ArmedLocation) {
                val data = JSObject()
                data.put("id", location.id)
                data.put("name", location.name)
                data.put("lat", location.lat)
                data.put("lng", location.lng)
                notifyListeners("alarmFired", data)
            }

            override fun onAlarmDismissed(id: String) {
                val data = JSObject()
                data.put("id", id)
                notifyListeners("alarmDismissed", data)
            }
        }
    }

    @PluginMethod
    fun armLocation(call: PluginCall) {
        val id = call.getString("id") ?: return call.reject("id is required")
        val name = call.getString("name") ?: return call.reject("name is required")
        val lat = call.getDouble("lat") ?: return call.reject("lat is required")
        val lng = call.getDouble("lng") ?: return call.reject("lng is required")
        val outerRadiusMeters = call.getFloat("outerRadiusMeters") ?: return call.reject("outerRadiusMeters is required")
        val innerRadiusMeters = call.getFloat("innerRadiusMeters") ?: return call.reject("innerRadiusMeters is required")
        val pollIntervalMs = call.getInt("pollIntervalMs")?.toLong() ?: return call.reject("pollIntervalMs is required")
        val alarmLoopDurationMs = call.getInt("alarmLoopDurationMs")?.toLong() ?: return call.reject("alarmLoopDurationMs is required")
        val autoStopTimeoutMs = call.getInt("autoStopTimeoutMs")?.toLong() ?: return call.reject("autoStopTimeoutMs is required")

        val location = ArmedLocation(
            id = id,
            name = name,
            lat = lat,
            lng = lng,
            outerRadiusMeters = outerRadiusMeters,
            innerRadiusMeters = innerRadiusMeters,
            pollIntervalMs = pollIntervalMs,
            alarmLoopDurationMs = alarmLoopDurationMs,
            autoStopTimeoutMs = autoStopTimeoutMs
        )
        store.put(location)
        geofenceManager.register(location)
        call.resolve()
    }

    @PluginMethod
    fun disarmLocation(call: PluginCall) {
        val id = call.getString("id") ?: return call.reject("id is required")
        store.remove(id)
        geofenceManager.unregister(id)
        stopServiceMonitoring(id)
        AlarmController.dismiss(context, id)
        call.resolve()
    }

    @PluginMethod
    fun disarmAll(call: PluginCall) {
        val ids = store.getAll().map { it.id }
        geofenceManager.unregisterAll(ids)
        store.clear()
        ids.forEach {
            stopServiceMonitoring(it)
            AlarmController.dismiss(context, it)
        }
        call.resolve()
    }

    private fun stopServiceMonitoring(id: String) {
        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_STOP_MONITORING
            putExtra(AlarmForegroundService.EXTRA_LOCATION_ID, id)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    @PluginMethod
    fun getArmedLocations(call: PluginCall) {
        val locations = JSArray()
        store.getAll().forEach { l ->
            locations.put(
                JSObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("lat", l.lat)
                    put("lng", l.lng)
                }
            )
        }
        val result = JSObject()
        result.put("locations", locations)
        call.resolve(result)
    }

    @PluginMethod
    fun dismissAlarm(call: PluginCall) {
        val id = call.getString("id") ?: return call.reject("id is required")
        AlarmController.dismiss(context, id)
        call.resolve()
    }

    @PluginMethod
    fun requestForegroundPermission(call: PluginCall) {
        requestPermissionForAlias(FOREGROUND_ALIAS, call, "foregroundPermissionCallback")
    }

    @com.getcapacitor.annotation.PermissionCallback
    private fun foregroundPermissionCallback(call: PluginCall) {
        val result = JSObject()
        result.put("granted", getPermissionState(FOREGROUND_ALIAS) == com.getcapacitor.PermissionState.GRANTED)
        call.resolve(result)
    }

    @PluginMethod
    fun requestBackgroundPermission(call: PluginCall) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // Background location is implicit pre-Android 10 once foreground is granted.
            val result = JSObject()
            result.put("granted", getPermissionState(FOREGROUND_ALIAS) == com.getcapacitor.PermissionState.GRANTED)
            call.resolve(result)
            return
        }
        requestPermissionForAlias(BACKGROUND_ALIAS, call, "backgroundPermissionCallback")
    }

    @com.getcapacitor.annotation.PermissionCallback
    private fun backgroundPermissionCallback(call: PluginCall) {
        val result = JSObject()
        result.put("granted", getPermissionState(BACKGROUND_ALIAS) == com.getcapacitor.PermissionState.GRANTED)
        call.resolve(result)
    }

    @PluginMethod
    fun checkPermissionStatus(call: PluginCall) {
        val result = JSObject()
        result.put("foreground", getPermissionState(FOREGROUND_ALIAS)?.toString() ?: "prompt")
        val backgroundGranted = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            getPermissionState(FOREGROUND_ALIAS) == com.getcapacitor.PermissionState.GRANTED
        } else {
            getPermissionState(BACKGROUND_ALIAS) == com.getcapacitor.PermissionState.GRANTED
        }
        result.put("background", if (backgroundGranted) "granted" else "prompt")
        call.resolve(result)
    }
}
