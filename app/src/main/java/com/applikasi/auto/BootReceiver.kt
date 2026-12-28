package com.applikasi.auto

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            context.startForegroundService(Intent(context, TriggerService::class.java))
        } catch (_: Exception) {
            // service sudah aktif atau start tidak diizinkan
        }
    }
}
