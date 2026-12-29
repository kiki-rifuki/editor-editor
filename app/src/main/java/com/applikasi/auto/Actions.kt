package com.applikasi.auto

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings

data class Action(
    val type: String,
    val packageName: String? = null,
    val value: Int? = null,
    val url: String? = null,
)

object Actions {
    const val TYPE_OPEN_APP = "open_app"
    const val TYPE_MEDIA_VOLUME = "media_volume"
    const val TYPE_BRIGHTNESS = "brightness"
    const val TYPE_DND = "dnd"
    const val TYPE_TORCH = "torch"
    const val TYPE_OPEN_URL = "open_url"
    const val TYPE_WIFI_TOGGLE = "wifi_toggle"

    fun describe(action: Action): String = when (action.type) {
        TYPE_OPEN_APP -> "open_app(${action.packageName})"
        TYPE_MEDIA_VOLUME -> "media_volume(${action.value})"
        TYPE_BRIGHTNESS -> "brightness(${action.value})"
        TYPE_DND -> "dnd(${if (action.value == 1) "on" else "off"})"
        TYPE_TORCH -> "torch(${if (action.value == 1) "on" else "off"})"
        TYPE_OPEN_URL -> "open_url(${action.url})"
        TYPE_WIFI_TOGGLE -> "wifi_toggle(${if (action.value == 1) "on" else "off"})"
        else -> action.type
    }

    fun run(context: Context, automation: String, actions: List<Action>) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        actions.forEach { action ->
            val label = describe(action)
            if (!ActionPermissions.isGranted(context, action.type)) {
                val message = ActionPermissions.message(context, action.type)
                DebugLog.append(context, "SKIP $label: $message")
                DebugLog.record(context, automation, label, false, message)
                DebugLog.show(context, message)
                if (action.type == TYPE_WIFI_TOGGLE) WifiToggle.openPanelIfForeground(context)
                return@forEach
            }
            try {
                when (action.type) {
                    TYPE_OPEN_APP -> {
                        val packageName = action.packageName
                            ?: throw IllegalArgumentException("package kosong")
                        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                            ?: throw IllegalArgumentException("package tidak ditemukan: $packageName")
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    TYPE_MEDIA_VOLUME -> {
                        val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            ?: throw IllegalStateException("AudioManager tidak tersedia")
                        val value = action.value ?: return@forEach
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, max), 0)
                    }
                    TYPE_BRIGHTNESS -> {
                        val value = action.value ?: return@forEach
                        Settings.System.putInt(
                            context.contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS,
                            value.coerceIn(0, 255),
                        )
                    }
                    TYPE_DND -> {
                        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                            as? android.app.NotificationManager
                            ?: throw IllegalStateException("NotificationManager tidak tersedia")
                        val filter = if (action.value == 1) {
                            android.app.NotificationManager.INTERRUPTION_FILTER_NONE
                        } else {
                            android.app.NotificationManager.INTERRUPTION_FILTER_ALL
                        }
                        manager.setInterruptionFilter(filter)
                    }
                    TYPE_TORCH -> {
                        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                            ?: throw IllegalStateException("CameraManager tidak tersedia")
                        val cameraId = manager.cameraIdList.firstOrNull { id ->
                            manager.getCameraCharacteristics(id)
                                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                        } ?: throw IllegalStateException("kamera dengan flash tidak ditemukan")
                        manager.setTorchMode(cameraId, action.value == 1)
                    }
                    TYPE_OPEN_URL -> {
                        val uri = Uri.parse(action.url)
                        if (uri.scheme != "http" && uri.scheme != "https") {
                            val message = "URL tidak valid (harus http/https): ${action.url}"
                            DebugLog.append(context, "SKIP $label: $message")
                            DebugLog.record(context, automation, label, false, message)
                            DebugLog.show(context, message)
                            return@forEach
                        }
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    TYPE_WIFI_TOGGLE -> {
                        WifiToggle.setWifi(context, action.value == 1) { ok, reason ->
                            DebugLog.append(context, "${if (ok) "OK" else "GAGAL"} $label: $reason")
                            DebugLog.record(context, automation, label, ok, reason)
                            if (!ok) DebugLog.show(context, reason)
                        }
                        return@forEach
                    }
                }
                DebugLog.append(context, "OK $label")
                DebugLog.record(context, automation, label, true, "OK")
            } catch (e: Exception) {
                val message = "GAGAL $label: ${e.javaClass.simpleName}: ${e.message}"
                DebugLog.append(context, message)
                DebugLog.record(context, automation, label, false, message)
                DebugLog.show(context, message)
            }
        }
    }
}
