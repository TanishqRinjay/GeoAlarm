package com.geoalarm.app.geofence

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.geoalarm.app.store.ArmedLocation
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/** Registers/removes OS-level outer geofences that wake the app on approach. */
class OuterGeofenceManager(private val context: Context) {
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)

    fun register(location: ArmedLocation) {
        val geofence = Geofence.Builder()
            .setRequestId(location.id)
            .setCircularRegion(location.lat, location.lng, location.outerRadiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        geofencingClient.addGeofences(request, pendingIntent(location.id))
    }

    fun unregister(id: String) {
        geofencingClient.removeGeofences(listOf(id))
    }

    fun unregisterAll(ids: List<String>) {
        if (ids.isNotEmpty()) geofencingClient.removeGeofences(ids)
    }

    private fun pendingIntent(id: String): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }
}
