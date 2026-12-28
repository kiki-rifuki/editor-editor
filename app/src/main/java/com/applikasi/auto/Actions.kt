package com.applikasi.auto

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Action(
    val type: String,
    val packageName: String? = null,
    val volume: Int? = null,
)

object Actions {
    const val TYPE_OPEN_APP = "open_app"
    const val TYPE_MEDIA_VOLUME = "media_volume"
    private const val FILE_NAME = "actions.json"

    fun load(context: Context): List<Action> = try {
        val array = JSONArray(File(context.filesDir, FILE_NAME).readText())
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            when (obj.optString("type")) {
                TYPE_OPEN_APP -> obj.optString("package").takeIf { it.isNotBlank() }
                    ?.let { Action(TYPE_OPEN_APP, packageName = it) }
                TYPE_MEDIA_VOLUME -> obj.optInt("volume", -1).takeIf { it >= 0 }
                    ?.let { Action(TYPE_MEDIA_VOLUME, volume = it) }
                else -> null
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun save(context: Context, actions: List<Action>) {
        val array = JSONArray()
        actions.forEach { action ->
            val obj = JSONObject()
            when (action.type) {
                TYPE_OPEN_APP -> obj.put("type", TYPE_OPEN_APP).put("package", action.packageName)
                TYPE_MEDIA_VOLUME -> obj.put("type", TYPE_MEDIA_VOLUME).put("volume", action.volume)
                else -> return@forEach
            }
            array.put(obj)
        }
        File(context.filesDir, FILE_NAME).writeText(array.toString())
    }

    fun run(context: Context, actions: List<Action>) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        actions.forEach { action ->
            when (action.type) {
                TYPE_OPEN_APP -> {
                    val pkg = action.packageName ?: return@forEach
                    if (!Settings.canDrawOverlays(context)) return@forEach
                    try {
                        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                            ?: return@forEach
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                        // package bisa sudah di-uninstall
                    }
                }
                TYPE_MEDIA_VOLUME -> {
                    val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        ?: return@forEach
                    val volume = action.volume ?: return@forEach
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
                }
            }
        }
    }
}
