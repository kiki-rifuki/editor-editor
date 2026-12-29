package com.applikasi.auto

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.provider.Settings
import rikka.shizuku.Shizuku

object WifiToggle {
    private var args: Shizuku.UserServiceArgs? = null
    private var connection: ServiceConnection? = null

    fun granted(): Boolean = try {
        !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) {
        false
    }

    fun denialReason(): String = try {
        if (Shizuku.isPreV11()) "Shizuku versi lama tidak didukung"
        else "Izin Shizuku ditolak; WiFi tidak diubah"
    } catch (_: Exception) {
        "Shizuku tidak berjalan; WiFi tidak diubah"
    }

    fun setWifi(context: Context, enabled: Boolean, onResult: (Boolean, String) -> Unit) {
        if (!granted()) {
            onResult(false, denialReason())
            openPanelIfForeground(context)
            return
        }
        val serviceArgs = Shizuku.UserServiceArgs(ComponentName(context, WifiUserService::class.java))
            .daemon(false)
            .processNameSuffix("wifi")
            .version(1)
        args = serviceArgs
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder) {
                try {
                    IWifiService.Stub.asInterface(binder).setWifiEnabled(enabled)
                    onResult(true, "WiFi ${if (enabled) "dinyalakan" else "dimatikan"} via Shizuku")
                } catch (e: Exception) {
                    val reason = "Shizuku gagal mengubah WiFi: ${e.javaClass.simpleName}: ${e.message}"
                    onResult(false, reason)
                    openPanelIfForeground(context)
                } finally {
                    detach()
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                detach()
            }
        }
        try {
            connection = conn
            Shizuku.bindUserService(serviceArgs, conn)
        } catch (e: Exception) {
            val reason = "Shizuku tidak bisa dipakai: ${e.javaClass.simpleName}: ${e.message}"
            onResult(false, reason)
            openPanelIfForeground(context)
            detach()
        }
    }

    fun openPanelIfForeground(context: Context) {
        val activity = AppState.foregroundActivity
        if (activity == null) {
            DebugLog.append(context, "FALLBACK panel WiFi dilewati (app di background)")
            return
        }
        try {
            activity.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            DebugLog.append(context, "FALLBACK panel WiFi dibuka (app di depan)")
        } catch (e: Exception) {
            DebugLog.append(context, "FALLBACK panel WiFi gagal: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun detach() {
        val conn = connection ?: return
        val serviceArgs = args ?: return
        runCatching { Shizuku.unbindUserService(serviceArgs, conn, true) }
        connection = null
        args = null
    }
}
