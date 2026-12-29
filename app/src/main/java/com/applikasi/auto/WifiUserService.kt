package com.applikasi.auto

import android.content.Context
import android.net.wifi.WifiManager

class WifiUserService(private val context: Context) : IWifiService.Stub() {
    override fun setWifiEnabled(enabled: Boolean) {
        @Suppress("DEPRECATION")
        val ok = (context.getSystemService(Context.WIFI_SERVICE) as WifiManager).setWifiEnabled(enabled)
        if (!ok) throw IllegalStateException("setWifiEnabled mengembalikan false")
    }
}
