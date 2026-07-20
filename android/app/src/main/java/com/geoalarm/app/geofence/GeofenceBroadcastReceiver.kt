package com.geoalarm.app.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.geoalarm.app.service.AlarmForegroundService
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

/**
 * Manifest-registered receiver — survives app kill. Wakes the app on outer-geofence
 * entry/exit and starts/stops the inner-radius foreground service accordingly.
 */
class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            Log.e(TAG, "Geofencing error code: ${event.errorCode}")
            return
        }

        val ids = event.triggeringGeofences?.map { it.requestId } ?: emptyList()
        when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                Log.i(TAG, "Outer geofence ENTER for ids=$ids")
                ids.forEach { id -> startInnerRadiusMonitoring(context, id) }
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                Log.i(TAG, "Outer geofence EXIT for ids=$ids")
                ids.forEach { id -> stopInnerRadiusMonitoring(context, id) }
            }
        }
    }

    private fun startInnerRadiusMonitoring(context: Context, id: String) {
        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_MONITORING
            putExtra(AlarmForegroundService.EXTRA_LOCATION_ID, id)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private fun stopInnerRadiusMonitoring(context: Context, id: String) {
        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_STOP_MONITORING
            putExtra(AlarmForegroundService.EXTRA_LOCATION_ID, id)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        private const val TAG = "GeoAlarm/Geofence"
    }
}
