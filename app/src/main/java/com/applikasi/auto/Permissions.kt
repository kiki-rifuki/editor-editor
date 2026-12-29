package com.applikasi.auto

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings

object ActionPermissions {
    const val REQUEST_CAMERA = 2
    const val REQUEST_NOTIFICATIONS = 1
    const val REQUEST_SHIZUKU = 3

    fun overlay(context: Context): Boolean = Settings.canDrawOverlays(context)
    fun writeSettings(context: Context): Boolean = Settings.System.canWrite(context)
    fun dnd(context: Context): Boolean =
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager)
            ?.isNotificationPolicyAccessGranted == true

    fun camera(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    fun hasFlash(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    fun postNotifications(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun isGranted(context: Context, type: String): Boolean = when (type) {
        Actions.TYPE_BRIGHTNESS -> writeSettings(context)
        Actions.TYPE_DND -> dnd(context)
        Actions.TYPE_TORCH -> camera(context) && hasFlash(context)
        Actions.TYPE_OPEN_APP, Actions.TYPE_OPEN_URL -> overlay(context)
        Actions.TYPE_WIFI_TOGGLE -> WifiToggle.granted()
        else -> true
    }

    fun message(context: Context, type: String): String = when (type) {
        Actions.TYPE_BRIGHTNESS -> "Izin ubah pengaturan sistem ditolak; aktifkan untuk aksi brightness"
        Actions.TYPE_DND -> "Izin akses DND ditolak; aktifkan di Pengaturan"
        Actions.TYPE_TORCH -> when {
            !hasFlash(context) -> "Perangkat tidak punya senter"
            else -> "Izin kamera ditolak; aktifkan untuk aksi senter"
        }
        Actions.TYPE_OPEN_APP, Actions.TYPE_OPEN_URL ->
            "Izin tampil di atas aplikasi lain ditolak; aktifkan untuk membuka dari background"
        Actions.TYPE_WIFI_TOGGLE -> WifiToggle.denialReason()
        else -> "Aksi tidak diizinkan"
    }

    fun request(activity: Activity, type: String) {
        when (type) {
            Actions.TYPE_BRIGHTNESS -> activity.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${activity.packageName}")),
            )
            Actions.TYPE_DND -> activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            Actions.TYPE_TORCH -> {
                if (!hasFlash(activity)) {
                    val message = message(activity, type)
                    DebugLog.append(activity, "DENIED torch: $message")
                    DebugLog.show(activity, message)
                } else {
                    activity.requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
                }
            }
            Actions.TYPE_OPEN_APP, Actions.TYPE_OPEN_URL -> activity.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${activity.packageName}")),
            )
        }
    }
}
