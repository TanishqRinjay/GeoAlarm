package com.geoalarm.app.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/** Shown full-screen over the lock screen when an alarm fires. */
class AlarmActivity : AppCompatActivity() {
    private var locationId: String? = null

    private val dismissedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.getStringExtra(AlarmController.EXTRA_LOCATION_ID) == locationId) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        locationId = intent.getStringExtra(AlarmController.EXTRA_LOCATION_ID)
        val name = intent.getStringExtra(AlarmController.EXTRA_LOCATION_NAME) ?: "your destination"

        showOverLockScreen()
        setContentView(buildContentView(name))

        val filter = IntentFilter(AlarmController.ACTION_ALARM_DISMISSED)
        ContextCompat.registerReceiver(this, dismissedReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
    }

    private fun buildContentView(name: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(64, 200, 64, 64)

        addView(TextView(this@AlarmActivity).apply {
            text = "You've arrived at $name"
            textSize = 22f
        })

        addView(Button(this@AlarmActivity).apply {
            text = "Stop"
            setOnClickListener {
                locationId?.let { AlarmController.dismiss(this@AlarmActivity, it) }
                finish()
            }
        })
    }

    override fun onDestroy() {
        unregisterReceiver(dismissedReceiver)
        super.onDestroy()
    }
}
