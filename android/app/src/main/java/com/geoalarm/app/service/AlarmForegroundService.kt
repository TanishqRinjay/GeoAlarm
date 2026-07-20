package com.geoalarm.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.geoalarm.app.alarm.AlarmController
import com.geoalarm.app.store.ArmedLocation
import com.geoalarm.app.store.ArmedLocationStore
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Single shared foreground service tracking inner-radius polling for every currently
 * "approaching" armed location (started by the outer geofence, not one instance per id).
 */
class AlarmForegroundService : Service() {

    private lateinit var store: ArmedLocationStore
    private val scope = CoroutineScope(Dispatchers.Default)
    private val activeJobs = mutableMapOf<String, Job>()

    override fun onCreate() {
        super.onCreate()
        store = ArmedLocationStore(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must be the very first thing that happens: the OS kills the app if
        // startForeground() isn't called within ~5s of startForegroundService(), and that
        // deadline isn't satisfied if stopSelf() (from an idle stop-monitoring request) runs first.
        startForeground(NOTIFICATION_ID, buildNotification())

        val id = intent?.getStringExtra(EXTRA_LOCATION_ID)
        when (intent?.action) {
            ACTION_START_MONITORING -> id?.let { startMonitoring(it) }
            ACTION_STOP_MONITORING -> id?.let { stopMonitoring(it) }
        }
        return START_STICKY
    }

    private fun startMonitoring(id: String) {
        if (activeJobs.containsKey(id)) return
        val location = store.get(id) ?: return
        activeJobs[id] = scope.launch { pollLoop(location) }
    }

    private fun stopMonitoring(id: String) {
        activeJobs.remove(id)?.cancel()
        stopIfIdle()
    }

    private suspend fun pollLoop(target: ArmedLocation) {
        val fusedClient = LocationServices.getFusedLocationProviderClient(applicationContext)
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .build()

        while (true) {
            try {
                val current = fusedClient.getCurrentLocation(request, null).await()
                if (current != null) {
                    val distance = FloatArray(1)
                    Location.distanceBetween(
                        current.latitude, current.longitude,
                        target.lat, target.lng,
                        distance
                    )
                    Log.i(TAG, "Distance to ${target.name}: ${distance[0]}m")
                    if (distance[0] <= target.innerRadiusMeters) {
                        Log.i(TAG, "INNER RADIUS REACHED for ${target.name} (id=${target.id}) — firing alarm")
                        AlarmController.fire(applicationContext, target)
                        break
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Location fetch failed for ${target.name}", e)
            }
            delay(target.pollIntervalMs)
        }
        activeJobs.remove(target.id)
        stopIfIdle()
    }

    private fun stopIfIdle() {
        if (activeJobs.isEmpty()) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "GeoAlarm Monitoring", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val names = activeJobs.keys.mapNotNull { store.get(it)?.name }
        val text = if (names.isEmpty()) "Watching for your destination…" else "Watching for ${names.joinToString(", ")}…"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GeoAlarm")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "GeoAlarm/Service"
        private const val CHANNEL_ID = "geoalarm_monitoring"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_START_MONITORING = "com.geoalarm.app.action.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.geoalarm.app.action.STOP_MONITORING"
        const val EXTRA_LOCATION_ID = "location_id"
    }
}
