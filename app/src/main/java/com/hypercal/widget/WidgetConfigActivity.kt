package com.hypercal.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

/** Se abre al añadir el widget (y al editarlo): eliges la vista. */
class WidgetConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContentView(R.layout.activity_config)
        val prefs = Prefs(this)

        val group = requireViewById<RadioGroup>(R.id.rg_style)
        val current = prefs.styleFor(widgetId)
        val ids = HashMap<Int, String>()
        for (style in Prefs.STYLES) {
            val rb = RadioButton(this)
            rb.id = View_generateId()
            rb.text = "${Prefs.styleName(style)}\n${Prefs.styleDesc(style)}"
            rb.textSize = 15f
            rb.setPadding(rb.paddingLeft, 18, rb.paddingRight, 18)
            group.addView(rb, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            ids[rb.id] = style
            if (style == current) group.check(rb.id)
        }

        requireViewById<TextView>(R.id.tv_perm_hint).visibility =
            if (CalendarRepo.hasPermission(this)) android.view.View.GONE else android.view.View.VISIBLE

        requireViewById<Button>(R.id.btn_done).setOnClickListener {
            val style = ids[group.checkedRadioButtonId] ?: Prefs.STYLE_DAY
            prefs.setStyle(widgetId, style)
            WidgetRenderer.updateAll(this)
            UpdateScheduler.ensure(this)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            if (!CalendarRepo.hasPermission(this)) {
                startActivity(Intent(this, MainActivity::class.java))
            }
            finish()
        }
    }

    @Suppress("FunctionName")
    private fun View_generateId() = android.view.View.generateViewId()
}
