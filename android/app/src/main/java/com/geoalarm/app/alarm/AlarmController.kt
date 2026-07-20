package com.geoalarm.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.geoalarm.app.store.ArmedLocation

/**
 * Owns the audio + full-screen alarm UI for every currently-firing alarm, keyed by
 * location id so multiple alarms firing close together don't clobber each other.
 */
object AlarmController {
    const val ACTION_ALARM_DISMISSED = "com.geoalarm.app.action.ALARM_DISMISSED"
    const val EXTRA_LOCATION_ID = "location_id"
    const val EXTRA_LOCATION_NAME = "location_name"

    private const val CHANNEL_ID = "geoalarm_alarm"
    private val players = mutableMapOf<String, AlarmAudioPlayer>()

    /** Set by GeoAlarmPlugin so JS listeners get notified when the app happens to be alive. */
    var listener: AlarmEventListener? = null

    interface AlarmEventListener {
        fun onAlarmFired(location: ArmedLocation)
        fun onAlarmDismissed(id: String)
    }

    fun fire(context: Context, target: ArmedLocation) {
        listener?.onAlarmFired(target)
        createAlarmChannel(context)

        val player = AlarmAudioPlayer(context.applicationContext)
        players[target.id] = player
        player.play(target.autoStopTimeoutMs) {
            dismiss(context, target.id)
        }

        val activityIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_LOCATION_ID, target.id)
            putExtra(EXTRA_LOCATION_NAME, target.name)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context, target.id.hashCode(), activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("You've arrived")
            .setContentText("You're near ${target.name}")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java)
            .notify(target.id.hashCode(), notification)
    }

    fun dismiss(context: Context, id: String) {
        players.remove(id)?.stop()
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())

        val dismissedIntent = Intent(ACTION_ALARM_DISMISSED)
            .setPackage(context.packageName)
            .putExtra(EXTRA_LOCATION_ID, id)
        context.sendBroadcast(dismissedIntent)
        listener?.onAlarmDismissed(id)
    }

    private fun createAlarmChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "GeoAlarm Alerts", NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
