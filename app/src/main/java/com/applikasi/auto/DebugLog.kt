package com.applikasi.auto

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.File
import java.text.DateFormat
import java.util.Date

object DebugLog {
    private const val FILE_NAME = "debug.log"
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
        val list = Automations.load(context)
        append(context, "automations=${list.size} enabled=${list.count { it.enabled }}")
        list.forEachIndexed { index, automation ->
            append(context, "  [$index] trigger=${automation.trigger} enabled=${automation.enabled} actions=${automation.actions.size}")
        }
    }
}
