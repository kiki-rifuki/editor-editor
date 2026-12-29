package com.applikasi.auto

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

data class HistoryEntry(
    val time: String,
    val automation: String,
    val action: String,
    val success: Boolean,
    val reason: String,
)

object DebugLog {
    private const val FILE_NAME = "debug.log"
    private const val HISTORY_FILE = "history.log"
    private const val MAX_HISTORY = 100
    private const val MAX_BYTES = 64 * 1024

    fun append(context: Context, line: String) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            val text = buildString {
                if (file.exists()) append(file.readText())
                append(DateFormat.getDateTimeInstance().format(Date())).append(' ').append(line).append('\n')
            }
            file.writeText(if (text.toByteArray().size > MAX_BYTES) text.takeLast(MAX_BYTES / 2) else text)
        } catch (_: Exception) {
        }
    }

    fun record(context: Context, automation: String, action: String, success: Boolean, reason: String) {
        try {
            val file = File(context.filesDir, HISTORY_FILE)
            val lines = if (file.exists()) file.readLines().takeLast(MAX_HISTORY - 1) else emptyList()
            val line = JSONObject()
                .put("time", DateFormat.getDateTimeInstance().format(Date()))
                .put("automation", automation)
                .put("action", action)
                .put("success", success)
                .put("reason", reason)
                .toString()
            file.writeText((lines + line).joinToString("\n") + "\n")
        } catch (_: Exception) {
        }
    }

    fun loadHistory(context: Context): List<HistoryEntry> = try {
        val file = File(context.filesDir, HISTORY_FILE)
        if (!file.exists()) emptyList()
        else file.readLines().mapNotNull { line ->
            val obj = JSONObject(line)
            HistoryEntry(
                time = obj.optString("time"),
                automation = obj.optString("automation"),
                action = obj.optString("action"),
                success = obj.optBoolean("success"),
                reason = obj.optString("reason"),
            )
        }.takeLast(MAX_HISTORY).asReversed()
    } catch (_: Exception) {
        emptyList()
    }

    fun clearHistory(context: Context) {
        try {
            File(context.filesDir, HISTORY_FILE).writeText("")
        } catch (_: Exception) {
        }
    }

    fun show(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    fun snapshot(context: Context) {
        append(context, "--- SNAPSHOT ---")
        append(context, "service=${TriggerService.isRunning(context)}")
        append(context, "overlay=${ActionPermissions.overlay(context)}")
        append(context, "writeSettings=${ActionPermissions.writeSettings(context)}")
        append(context, "dnd=${ActionPermissions.dnd(context)}")
        append(context, "camera=${ActionPermissions.camera(context)} flash=${ActionPermissions.hasFlash(context)}")
        append(context, "postNotifications=${ActionPermissions.postNotifications(context)}")
        append(context, "shizuku=${WifiToggle.granted()}")
        append(context, "history=${loadHistory(context).size}")
        val list = Automations.load(context)
        append(context, "automations=${list.size} enabled=${list.count { it.enabled }}")
        list.forEachIndexed { index, automation ->
            append(context, "  [$index] trigger=${automation.trigger} enabled=${automation.enabled} actions=${automation.actions.size}")
        }
    }
}
