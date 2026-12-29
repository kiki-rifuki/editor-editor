package com.applikasi.auto

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Automation(
    val trigger: String,
    val enabled: Boolean = true,
    val actions: List<Action> = emptyList(),
)

object Automations {
    const val TRIGGER_CHARGER_CONNECTED = "charger_connected"
    const val TRIGGER_CHARGER_DISCONNECTED = "charger_disconnected"
    private const val FILE_NAME = "automations.json"
    private const val LEGACY_FILE_NAME = "actions.json"

    fun label(context: Context, trigger: String): String = when (trigger) {
        TRIGGER_CHARGER_CONNECTED -> context.getString(R.string.trigger_charger_connected)
        TRIGGER_CHARGER_DISCONNECTED -> context.getString(R.string.trigger_charger_disconnected)
        else -> trigger
    }

    fun displayLabel(context: Context, index: Int, automation: Automation): String =
        "${label(context, automation.trigger)} #$index"

    fun load(context: Context): MutableList<Automation> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            val legacy = File(context.filesDir, LEGACY_FILE_NAME)
            if (legacy.exists()) {
                val actions = readLegacy(context)
                val migrated = mutableListOf(Automation(TRIGGER_CHARGER_CONNECTED, true, actions))
                save(context, migrated)
                legacy.delete()
                DebugLog.append(context, "MIGRATED legacy actions=${actions.size}")
                return migrated
            }
            return mutableListOf()
        }
        return try {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                val trigger = obj.optString("trigger")
                if (trigger != TRIGGER_CHARGER_CONNECTED && trigger != TRIGGER_CHARGER_DISCONNECTED) {
                    return@mapNotNull null
                }
                val actionsJson = obj.optJSONArray("actions") ?: JSONArray()
                val actions = (0 until actionsJson.length()).mapNotNull { j ->
                    val action = actionsJson.optJSONObject(j) ?: return@mapNotNull null
                    when (action.optString("type")) {
                        Actions.TYPE_OPEN_APP -> action.optString("package").takeIf { it.isNotBlank() }
                            ?.let { Action(Actions.TYPE_OPEN_APP, packageName = it) }
                        Actions.TYPE_MEDIA_VOLUME, Actions.TYPE_BRIGHTNESS, Actions.TYPE_DND,
                        Actions.TYPE_TORCH, Actions.TYPE_WIFI_TOGGLE -> {
                            val key = if (action.has("value")) "value" else "volume"
                            action.optInt(key, -1).takeIf { it >= 0 }
                                ?.let { Action(action.optString("type"), value = it) }
                        }
                        Actions.TYPE_OPEN_URL -> action.optString("url").takeIf { it.isNotBlank() }
                            ?.let { Action(Actions.TYPE_OPEN_URL, url = it) }
                        else -> null
                    }
                }
                Automation(trigger, obj.optBoolean("enabled", true), actions)
            }.toMutableList()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun save(context: Context, automations: List<Automation>) {
        val array = JSONArray()
        automations.forEach { automation ->
            val actions = JSONArray()
            automation.actions.forEach { action ->
                val obj = JSONObject().put("type", action.type)
                action.packageName?.let { obj.put("package", it) }
                action.value?.let { obj.put("value", it) }
                action.url?.let { obj.put("url", it) }
                actions.put(obj)
            }
            array.put(
                JSONObject()
                    .put("trigger", automation.trigger)
                    .put("enabled", automation.enabled)
                    .put("actions", actions),
            )
        }
        File(context.filesDir, FILE_NAME).writeText(array.toString())
    }

    private fun readLegacy(context: Context): List<Action> = try {
        val array = JSONArray(File(context.filesDir, LEGACY_FILE_NAME).readText())
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            when (obj.optString("type")) {
                Actions.TYPE_OPEN_APP -> obj.optString("package").takeIf { it.isNotBlank() }
                    ?.let { Action(Actions.TYPE_OPEN_APP, packageName = it) }
                Actions.TYPE_MEDIA_VOLUME -> obj.optInt("volume", -1).takeIf { it >= 0 }
                    ?.let { Action(Actions.TYPE_MEDIA_VOLUME, value = it) }
                else -> null
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
