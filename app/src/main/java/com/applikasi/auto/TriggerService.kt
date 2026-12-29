package com.applikasi.auto

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder

class TriggerService : Service() {
    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val trigger = when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> Automations.TRIGGER_CHARGER_CONNECTED
                Intent.ACTION_POWER_DISCONNECTED -> Automations.TRIGGER_CHARGER_DISCONNECTED
                else -> return
            }
            DebugLog.append(context, "EVENT $trigger")
            val all = Automations.load(context)
            val matched = all.mapIndexedNotNull { index, automation ->
                if (automation.enabled && automation.trigger == trigger) index to automation else null
            }
            val actionCount = matched.sumOf { it.second.actions.size }
            DebugLog.append(context, "RUN trigger=$trigger automations=${matched.size} actions=$actionCount")
            matched.forEach { (index, automation) ->
                Actions.run(context, Automations.displayLabel(context, index, automation), automation.actions)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channelId = "pintasan"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle(getString(R.string.notification_title))
            .setOngoing(true)
            .build()
        startForeground(1, notification)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(powerReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(powerReceiver, filter)
        }
        DebugLog.append(this, "SERVICE start")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        unregisterReceiver(powerReceiver)
        DebugLog.append(this, "SERVICE stop")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun isRunning(context: Context): Boolean {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            return manager.getRunningServices(Int.MAX_VALUE)
                .any { it.service.className == TriggerService::class.java.name }
        }
    }
}
