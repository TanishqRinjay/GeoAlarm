package com.geoalarm.app.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Plays a looping alarm sound on the OS "alarm" stream — bypasses silent mode/media volume
 * and routes to whatever output is active (Bluetooth earbuds included), same as the system
 * alarm clock. Uses the device's default alarm tone rather than bundling a placeholder asset.
 */
class AlarmAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())
    private var autoStopRunnable: Runnable? = null

    fun play(autoStopTimeoutMs: Long, onAutoStop: () -> Unit) {
        stop()

        val alarmUri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getValidRingtoneUri(context)
            ?: return

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .build().also { audioManager.requestAudioFocus(it) }

        mediaPlayer = MediaPlayer().apply {
            try {
                setAudioAttributes(audioAttributes)
                setDataSource(context, alarmUri)
                isLooping = true
                prepare()
                start()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play alarm sound", e)
            }
        }

        val runnable = Runnable {
            stop()
            onAutoStop()
        }
        autoStopRunnable = runnable
        handler.postDelayed(runnable, autoStopTimeoutMs)
    }

    fun stop() {
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        autoStopRunnable = null

        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null

        audioFocusRequest?.let {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.abandonAudioFocusRequest(it)
        }
        audioFocusRequest = null
    }

    companion object {
        private const val TAG = "GeoAlarm/Audio"
    }
}
