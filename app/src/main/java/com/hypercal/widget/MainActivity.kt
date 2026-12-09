package com.hypercal.widget

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private var askedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        fillStyleGroup(requireViewById(R.id.rg_default), prefs.defaultStyle) { prefs.defaultStyle = it }

        bindRadio(R.id.rg_week, mapOf(R.id.wk_cal to "calendar", R.id.wk_roll to "rolling"), prefs.weekType) {
            prefs.weekType = it
        }
        bindRadio(
            R.id.rg_theme,
            mapOf(R.id.th_auto to "auto", R.id.th_light to "light", R.id.th_dark to "dark"),
            prefs.theme,
        ) { prefs.theme = it }
        bindRadio(
            R.id.rg_accent,
            mapOf(
                R.id.ac_hyper to "hyperos", R.id.ac_system to "system", R.id.ac_orange to "orange",
                R.id.ac_red to "red", R.id.ac_green to "green", R.id.ac_purple to "purple",
            ),
            prefs.accent,
        ) { prefs.accent = it }

        bindSeek(R.id.sb_opacity, R.id.tv_opacity, prefs.opacity, { "Opacidad del fondo: $it %" }) { prefs.opacity = it }
        bindSeek(R.id.sb_scale, R.id.tv_scale, prefs.textScale, { "Tamaño del texto: $it %" }) { prefs.textScale = it }

        bindSwitch(R.id.sw_header_toggle, prefs.headerToggles) { prefs.headerToggles = it }
        bindSwitch(R.id.sw_past, prefs.showPast) { prefs.showPast = it }
        bindSwitch(R.id.sw_day_upcoming, prefs.dayShowUpcoming) { prefs.dayShowUpcoming = it }
        bindSwitch(R.id.sw_allday, prefs.showAllDay) { prefs.showAllDay = it }
        bindSwitch(R.id.sw_location, prefs.showLocation) { prefs.showLocation = it }
        bindSwitch(R.id.sw_open_event, prefs.openEvent) { prefs.openEvent = it }
        bindSwitch(R.id.sw_holidays, prefs.showHolidays) { prefs.showHolidays = it }
        bindSwitch(R.id.sw_capital, prefs.madridCapital) { prefs.madridCapital = it }
        bindSwitch(R.id.sw_santo, prefs.showSanto) { prefs.showSanto = it }

        requireViewById<Button>(R.id.btn_perm).setOnClickListener { askPermission() }
        requireViewById<Button>(R.id.btn_open).setOnClickListener {
            val now = System.currentTimeMillis()
            CalendarLauncher.open(this, -1L, now, now, now)
        }
        requireViewById<Button>(R.id.btn_add).setOnClickListener { pinWidget() }
        requireViewById<Button>(R.id.btn_app_settings).setOnClickListener { openAppSettings() }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionUi()
        fillWidgets()
        fillCalendars()
        refreshWidgets()
    }

    private fun refreshPermissionUi() {
        val granted = CalendarRepo.hasPermission(this)
        requireViewById<TextView>(R.id.tv_perm).text =
            if (granted) "✓ Acceso concedido. El widget lee los eventos del Calendario de Xiaomi."
            else "El widget necesita leer tu calendario para mostrar los eventos."
        requireViewById<Button>(R.id.btn_perm).visibility = if (granted) View.GONE else View.VISIBLE
        if (granted) UpdateScheduler.ensure(this)
    }

    private fun askPermission() {
        if (!askedOnce || shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            askedOnce = true
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), 1)
        } else {
            openAppSettings()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            UpdateScheduler.ensure(this)
        }
        refreshPermissionUi()
        fillCalendars()
        refreshWidgets()
    }

    /** Un selector de vista por cada widget colocado. */
    private fun fillWidgets() {
        val box = requireViewById<LinearLayout>(R.id.ll_widgets)
        box.removeAllViews()
        val ids = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, CalendarWidgetProvider::class.java))
        if (ids.isEmpty()) {
            box.addView(TextView(this).apply {
                text = "Aún no has añadido ningún widget."
                textSize = 13f
            })
            return
        }
        ids.forEachIndexed { index, id ->
            box.addView(TextView(this).apply {
                text = "Widget ${index + 1}"
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, if (index == 0) 0 else 24, 0, 4)
            })
            val group = RadioGroup(this)
            box.addView(group)
            fillStyleGroup(group, prefs.styleFor(id)) { prefs.setStyle(id, it) }
        }
    }

    private fun fillStyleGroup(group: RadioGroup, current: String, onSet: (String) -> Unit) {
        group.removeAllViews()
        group.setOnCheckedChangeListener(null)
        val map = HashMap<Int, String>()
        for (style in Prefs.STYLES) {
            val rb = RadioButton(this)
            rb.id = View.generateViewId()
            rb.text = Prefs.styleName(style)
            group.addView(rb)
            map[rb.id] = style
            if (style == current) group.check(rb.id)
        }
        group.setOnCheckedChangeListener { _, id ->
            map[id]?.let {
                onSet(it)
                refreshWidgets()
            }
        }
    }

    private fun fillCalendars() {
        val box = requireViewById<LinearLayout>(R.id.ll_calendars)
        box.removeAllViews()
        val cals = CalendarRepo.calendars(this)
        if (cals.isEmpty()) {
            box.addView(TextView(this).apply {
                text = if (CalendarRepo.hasPermission(this@MainActivity)) "No se encontraron calendarios"
                else "Concede el acceso para ver tus calendarios"
                textSize = 13f
            })
            return
        }
        for (cal in cals) {
            val cb = CheckBox(this)
            val acc = if (cal.account.isNotBlank() && cal.account != cal.name) "  ·  ${cal.account}" else ""
            val hidden = if (cal.visible) "" else "  (oculto)"
            cb.text = "${cal.name}$acc$hidden"
            cb.isChecked = prefs.calendarEnabled(cal.id, cal.visible)
            cb.buttonTintList = ColorStateList.valueOf(cal.color)
            cb.setOnCheckedChangeListener { _, checked ->
                prefs.setCalendarEnabled(cal.id, checked)
                refreshWidgets()
            }
            box.addView(cb)
        }
    }

    private fun pinWidget() {
        val mgr = AppWidgetManager.getInstance(this)
        val ok = try {
            mgr.isRequestPinAppWidgetSupported &&
                mgr.requestPinAppWidget(ComponentName(this, CalendarWidgetProvider::class.java), null, null)
        } catch (_: Exception) {
            false
        }
        if (!ok) {
            Toast.makeText(
                this,
                "Mantén pulsada la pantalla de inicio › Widgets › Calendario Widget",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
            )
        } catch (_: Exception) {
        }
    }

    private fun refreshWidgets() = WidgetRenderer.updateAll(this)

    private fun bindRadio(groupId: Int, map: Map<Int, String>, current: String, onSet: (String) -> Unit) {
        val g = requireViewById<RadioGroup>(groupId)
        map.entries.firstOrNull { it.value == current }?.let { g.check(it.key) }
        g.setOnCheckedChangeListener { _, id ->
            map[id]?.let {
                onSet(it)
                refreshWidgets()
            }
        }
    }

    private fun bindSwitch(id: Int, current: Boolean, onSet: (Boolean) -> Unit) {
        val s = requireViewById<Switch>(id)
        s.isChecked = current
        s.setOnCheckedChangeListener { _, v ->
            onSet(v)
            refreshWidgets()
        }
    }

    private fun bindSeek(id: Int, labelId: Int, current: Int, label: (Int) -> String, onSet: (Int) -> Unit) {
        val sb = requireViewById<SeekBar>(id)
        val tv = requireViewById<TextView>(labelId)
        sb.progress = current
        tv.text = label(current)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                tv.text = label(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                onSet(seekBar.progress)
                refreshWidgets()
            }
        })
    }
}
