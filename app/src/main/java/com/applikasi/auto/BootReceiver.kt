package com.applikasi.auto

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DebugLog.append(context, "BOOT_COMPLETED")
        try {
            context.startForegroundService(Intent(context, TriggerService::class.java))
        } catch (e: Exception) {
            DebugLog.append(context, "BOOT start gagal: ${e.javaClass.simpleName}: ${e.message}")
        }
    }
}
