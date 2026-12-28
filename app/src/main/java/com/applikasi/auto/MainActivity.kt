package com.applikasi.auto

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var toggleButton: Button
    private lateinit var actionList: LinearLayout
    private var actions: MutableList<Action> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.status)
        toggleButton = findViewById(R.id.toggle_service)
        actionList = findViewById(R.id.action_list)
        actions = Actions.load(this).toMutableList()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        toggleButton.setOnClickListener {
            if (isServiceRunning()) {
                stopService(Intent(this, TriggerService::class.java))
            } else {
                try {
                    startForegroundService(Intent(this, TriggerService::class.java))
                } catch (_: Exception) {
                    // Android 12+ bisa menolak start foreground service
                }
            }
            refresh()
        }
        findViewById<Button>(R.id.overlay_permission).setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                ),
            )
        }
        findViewById<Button>(R.id.add_open_app).setOnClickListener { showAppPicker() }
        findViewById<Button>(R.id.add_volume).setOnClickListener { showVolumePicker() }
        refresh()
        renderActions()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun isServiceRunning(): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        return manager.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == TriggerService::class.java.name }
    }

    private fun refresh() {
        val running = isServiceRunning()
        val service = getString(if (running) R.string.on else R.string.off)
        val overlay = getString(if (Settings.canDrawOverlays(this)) R.string.on else R.string.off)
        statusText.text = getString(R.string.status_format, service, overlay)
        toggleButton.setText(if (running) R.string.service_stop else R.string.service_start)
    }

    private fun renderActions() {
        actionList.removeAllViews()
        if (actions.isEmpty()) {
            actionList.addView(TextView(this).apply { text = getString(R.string.empty_actions) })
            return
        }
        actions.forEachIndexed { index, action ->
            val label = when (action.type) {
                Actions.TYPE_OPEN_APP -> "${getString(R.string.add_open_app)}: ${action.packageName}"
                Actions.TYPE_MEDIA_VOLUME -> "${getString(R.string.add_volume)}: ${action.volume}"
                else -> action.type
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(TextView(this).apply {
                text = label
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(Button(this).apply {
                text = getString(R.string.remove)
                setOnClickListener {
                    actions.removeAt(index)
                    Actions.save(this@MainActivity, actions)
                    renderActions()
                }
            })
            actionList.addView(row)
        }
    }

    private fun showAppPicker() {
        val apps = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0,
        ).map { it.activityInfo.packageName }.distinct().sorted()
        if (apps.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle(R.string.add_open_app)
            .setItems(apps.toTypedArray()) { _, which ->
                actions.add(Action(Actions.TYPE_OPEN_APP, packageName = apps[which]))
                Actions.save(this, actions)
                renderActions()
            }
            .show()
    }

    private fun showVolumePicker() {
        val seek = SeekBar(this).apply {
            max = getSystemService(AudioManager::class.java)
                .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            progress = max / 2
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.add_volume)
            .setView(seek)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                actions.add(Action(Actions.TYPE_MEDIA_VOLUME, volume = seek.progress))
                Actions.save(this, actions)
                renderActions()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
