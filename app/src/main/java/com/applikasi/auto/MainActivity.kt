package com.applikasi.auto

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult != PackageManager.PERMISSION_GRANTED) {
            notifyDenied(Actions.TYPE_WIFI_TOGGLE)
        }
    }
    private lateinit var statusText: TextView
    private lateinit var toggleButton: Button
    private lateinit var automationList: LinearLayout
    private var automations: MutableList<Automation> = mutableListOf()
    private var pendingPermission: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.status)
        toggleButton = findViewById(R.id.toggle_service)
        automationList = findViewById(R.id.automation_list)
        automations = Automations.load(this)

        toggleButton.setOnClickListener {
            if (TriggerService.isRunning(this)) {
                stopService(Intent(this, TriggerService::class.java))
                DebugLog.append(this, "UI SERVICE stop")
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ActionPermissions.postNotifications(this)
                ) {
                    requestPermissions(
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        ActionPermissions.REQUEST_NOTIFICATIONS,
                    )
                }
                try {
                    startForegroundService(Intent(this, TriggerService::class.java))
                    DebugLog.append(this, "UI SERVICE start")
                } catch (e: Exception) {
                    val message = getString(R.string.service_start_error)
                    DebugLog.append(this, "UI SERVICE start gagal: ${e.javaClass.simpleName}: ${e.message}")
                    DebugLog.show(this, message)
                }
            }
            refresh()
        }
        findViewById<Button>(R.id.overlay_permission).setOnClickListener {
            pendingPermission = Actions.TYPE_OPEN_APP
            ActionPermissions.request(this, Actions.TYPE_OPEN_APP)
        }
        findViewById<Button>(R.id.add_automation).setOnClickListener { showTriggerPicker() }
        findViewById<Button>(R.id.show_history).setOnClickListener { showHistory() }
        findViewById<Button>(R.id.select_qs_automation).setOnClickListener { showTilePicker() }
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        refresh()
        renderAutomations()
    }

    override fun onResume() {
        super.onResume()
        AppState.foregroundActivity = this
        refresh()
        pendingPermission?.let { type ->
            pendingPermission = null
            if (!ActionPermissions.isGranted(this, type)) {
                notifyDenied(type)
            }
        }
    }

    override fun onPause() {
        AppState.foregroundActivity = null
        super.onPause()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == ActionPermissions.REQUEST_CAMERA &&
            grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED
        ) {
            notifyDenied(Actions.TYPE_TORCH)
        }
    }

    private fun notifyDenied(type: String) {
        val message = ActionPermissions.message(this, type)
        DebugLog.append(this, "DENIED $type: $message")
        DebugLog.show(this, message)
    }

    private fun requestPermission(type: String) {
        if (type == Actions.TYPE_MEDIA_VOLUME) return
        if (type == Actions.TYPE_WIFI_TOGGLE) {
            requestShizukuPermission()
            return
        }
        if (type != Actions.TYPE_TORCH) pendingPermission = type
        ActionPermissions.request(this, type)
    }

    private fun requestShizukuPermission() {
        try {
            if (Shizuku.isPreV11()) {
                notifyDenied(Actions.TYPE_WIFI_TOGGLE)
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(ActionPermissions.REQUEST_SHIZUKU)
            }
        } catch (e: Exception) {
            val message = "Shizuku tidak berjalan: ${e.javaClass.simpleName}"
            DebugLog.append(this, "DENIED shizuku: $message")
            DebugLog.show(this, message)
        }
    }

    private fun refresh() {
        val running = TriggerService.isRunning(this)
        val service = getString(if (running) R.string.on else R.string.off)
        val overlay = getString(if (ActionPermissions.overlay(this)) R.string.on else R.string.off)
        statusText.text = getString(R.string.status_format, service, overlay)
        toggleButton.setText(if (running) R.string.service_stop else R.string.service_start)
    }

    private fun renderAutomations() {
        automationList.removeAllViews()
        if (automations.isEmpty()) {
            automationList.addView(TextView(this).apply { text = getString(R.string.empty_automations) })
            return
        }
        automations.forEachIndexed { index, automation ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(TextView(this).apply {
                text = "${Automations.displayLabel(this@MainActivity, index, automation)} (${automation.actions.size})"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(CheckBox(this).apply {
                isChecked = automation.enabled
                setOnCheckedChangeListener { _, checked ->
                    automations[index] = automations[index].copy(enabled = checked)
                    Automations.save(this@MainActivity, automations)
                    DebugLog.append(this@MainActivity, "UI toggle [$index] ${automation.trigger} enabled=$checked")
                }
            })
            row.addView(Button(this).apply {
                text = getString(R.string.edit)
                setOnClickListener { showEditor(index) }
            })
            row.addView(Button(this).apply {
                text = getString(R.string.remove)
                setOnClickListener { confirmDelete(index) }
            })
            automationList.addView(row)
        }
    }

    private fun showTriggerPicker() {
        val triggers = arrayOf(
            Automations.TRIGGER_CHARGER_CONNECTED,
            Automations.TRIGGER_CHARGER_DISCONNECTED,
        )
        val labels = triggers.map { Automations.label(this, it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.add_automation)
            .setItems(labels) { _, which ->
                val index = automations.size
                automations.add(Automation(triggers[which], true, emptyList()))
                Automations.save(this, automations)
                DebugLog.append(this, "UI add automation trigger=${triggers[which]}")
                renderAutomations()
                showEditor(index)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDelete(index: Int) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_automation)
            .setPositiveButton(R.string.remove) { _, _ ->
                val removed = automations.removeAt(index)
                Automations.save(this, automations)
                DebugLog.append(this, "UI delete automation [$index] trigger=${removed.trigger}")
                renderAutomations()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showHistory() {
        fun dialog() {
            val entries = DebugLog.loadHistory(this)
            val text = if (entries.isEmpty()) {
                getString(R.string.history_empty)
            } else {
                entries.joinToString("\n\n") { entry ->
                    getString(
                        R.string.history_format,
                        entry.time,
                        entry.automation,
                        entry.action,
                        if (entry.success) getString(R.string.history_success) else getString(R.string.history_failed),
                        if (entry.reason.isBlank()) "" else " (${entry.reason})",
                    )
                }
            }
            AlertDialog.Builder(this)
                .setTitle(R.string.history)
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.clear_history) { _, _ ->
                    DebugLog.clearHistory(this)
                    DebugLog.append(this, "UI clear history")
                    DebugLog.show(this, getString(R.string.clear_history))
                    dialog()
                }
                .show()
        }
        dialog()
    }

    private fun showTilePicker() {
        if (automations.isEmpty()) {
            DebugLog.show(this, getString(R.string.empty_automations))
            return
        }
        val labels = automations.mapIndexed { index, automation ->
            Automations.displayLabel(this, index, automation)
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.select_qs_automation)
            .setItems(labels) { _, which ->
                getSharedPreferences("qs", MODE_PRIVATE).edit().putInt("automation", which).apply()
                DebugLog.append(this, "UI QS tile select [$which] ${labels[which]}")
                DebugLog.show(this, labels[which])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showEditor(index: Int) {
        val actionRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun renderRows() {
            actionRows.removeAllViews()
            val list = automations[index].actions
            if (list.isEmpty()) {
                actionRows.addView(TextView(this).apply { text = getString(R.string.empty_actions) })
                return
            }
            list.forEachIndexed { actionIndex, action ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                row.addView(TextView(this).apply {
                    text = describeAction(action)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                row.addView(Button(this).apply {
                    text = getString(R.string.remove)
                    setOnClickListener {
                        automations[index] = automations[index].copy(
                            actions = automations[index].actions.toMutableList()
                                .also { it.removeAt(actionIndex) },
                        )
                        Automations.save(this@MainActivity, automations)
                        DebugLog.append(this@MainActivity, "UI remove action ${Actions.describe(action)}")
                        renderRows()
                        renderAutomations()
                    }
                })
                actionRows.addView(row)
            }
        }
        fun addAction(action: Action) {
            automations[index] = automations[index].copy(
                actions = automations[index].actions + action,
            )
            Automations.save(this, automations)
            DebugLog.append(this, "UI add action [${index}] ${Actions.describe(action)}")
            renderRows()
            renderAutomations()
            requestPermission(action.type)
        }

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(Button(this).apply {
            text = getString(R.string.add_open_app)
            setOnClickListener { showAppPicker { addAction(Action(Actions.TYPE_OPEN_APP, packageName = it)) } }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_volume)
            setOnClickListener {
                val max = getSystemService(AudioManager::class.java)
                    .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                showSeekDialog(R.string.add_volume, max) {
                    addAction(Action(Actions.TYPE_MEDIA_VOLUME, value = it))
                }
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_brightness)
            setOnClickListener {
                showSeekDialog(R.string.add_brightness, 255) {
                    addAction(Action(Actions.TYPE_BRIGHTNESS, value = it))
                }
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_dnd)
            setOnClickListener {
                showChoiceDialog(R.string.add_dnd, R.string.dnd_on, R.string.dnd_off) {
                    addAction(Action(Actions.TYPE_DND, value = it))
                }
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_torch)
            setOnClickListener {
                showChoiceDialog(R.string.add_torch, R.string.torch_on, R.string.torch_off) {
                    addAction(Action(Actions.TYPE_TORCH, value = it))
                }
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_url)
            setOnClickListener { showUrlDialog { addAction(Action(Actions.TYPE_OPEN_URL, url = it)) } }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.add_wifi)
            setOnClickListener {
                showChoiceDialog(R.string.add_wifi, R.string.wifi_on, R.string.wifi_off) {
                    addAction(Action(Actions.TYPE_WIFI_TOGGLE, value = it))
                }
            }
        })

        renderRows()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(root)
            addView(actionRows)
        }
        AlertDialog.Builder(this)
            .setTitle(Automations.label(this, automations[index].trigger))
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun describeAction(action: Action): String = when (action.type) {
        Actions.TYPE_OPEN_APP -> "${getString(R.string.add_open_app)}: ${action.packageName}"
        Actions.TYPE_MEDIA_VOLUME -> "${getString(R.string.add_volume)}: ${action.value}"
        Actions.TYPE_BRIGHTNESS -> "${getString(R.string.add_brightness)}: ${action.value}"
        Actions.TYPE_DND -> "${getString(R.string.add_dnd)}: ${getString(if (action.value == 1) R.string.on else R.string.off)}"
        Actions.TYPE_TORCH -> "${getString(R.string.add_torch)}: ${getString(if (action.value == 1) R.string.on else R.string.off)}"
        Actions.TYPE_OPEN_URL -> "${getString(R.string.add_url)}: ${action.url}"
        Actions.TYPE_WIFI_TOGGLE -> "${getString(R.string.add_wifi)}: ${getString(if (action.value == 1) R.string.wifi_on else R.string.wifi_off)}"
        else -> action.type
    }

    private fun showAppPicker(onPick: (String) -> Unit) {
        val apps = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0,
        ).map { it.activityInfo.packageName }.distinct().sorted()
        if (apps.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle(R.string.add_open_app)
            .setItems(apps.toTypedArray()) { _, which -> onPick(apps[which]) }
            .show()
    }

    private fun showSeekDialog(titleRes: Int, max: Int, onPick: (Int) -> Unit) {
        val seek = SeekBar(this).apply {
            this.max = max
            progress = max / 2
        }
        AlertDialog.Builder(this)
            .setTitle(titleRes)
            .setView(seek)
            .setPositiveButton(android.R.string.ok) { _, _ -> onPick(seek.progress) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showChoiceDialog(titleRes: Int, onRes: Int, offRes: Int, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(titleRes)
            .setItems(arrayOf(getString(onRes), getString(offRes))) { _, which ->
                onPick(if (which == 0) 1 else 0)
            }
            .show()
    }

    private fun showUrlDialog(onPick: (String) -> Unit) {
        val input = EditText(this).apply { hint = "https://" }
        AlertDialog.Builder(this)
            .setTitle(R.string.add_url)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val url = input.text.toString().trim()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    onPick(url)
                } else {
                    val message = "URL harus diawali http:// atau https://"
                    DebugLog.append(this, "UI invalid url: $url")
                    DebugLog.show(this, message)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
