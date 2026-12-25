package com.techdoseeg.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.techdoseeg.app.data.CustomAccent
import com.techdoseeg.app.data.CustomSurface
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetPrefs
import com.techdoseeg.app.data.WidgetStyle
import com.techdoseeg.app.ui.WidgetPreviewHelper
import com.techdoseeg.app.widgets.BaseClockWidgetProvider

class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var style: WidgetStyle
    private lateinit var config: WidgetConfig
    private lateinit var previewStage: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_widget_config)

        applyInsets(findViewById(R.id.config_root))

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val manager = AppWidgetManager.getInstance(this)
        style = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = manager.getAppWidgetInfo(appWidgetId)
            WidgetStyle.fromProviderClassName(info?.provider?.className)
        } else {
            WidgetStyle.fromKey(intent?.getStringExtra(EXTRA_STYLE_KEY))
        }

        config = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPrefs.loadForWidget(this, appWidgetId, style)
        } else {
            WidgetPrefs.loadDefault(this, style)
        }

        findViewById<TextView>(R.id.config_title).text = getString(style.nameRes)
        findViewById<TextView>(R.id.config_subtitle).text = getString(style.descRes)
        previewStage = findViewById(R.id.config_preview_stage)

        val toggleFormat = findViewById<MaterialButtonToggleGroup>(R.id.toggle_format)
        val switchDate = findViewById<MaterialSwitch>(R.id.switch_show_date)
        val switchSeconds = findViewById<MaterialSwitch>(R.id.switch_show_seconds)
        val customCard = findViewById<MaterialCardView>(R.id.custom_options_card)
        val saveButton = findViewById<MaterialButton>(R.id.btn_save_widget)

        toggleFormat.check(formatBtnId(config.timeFormat))
        switchDate.isChecked = config.showDate
        switchSeconds.isChecked = config.showSeconds

        toggleFormat.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            config = config.copy(timeFormat = formatFromBtnId(checkedId))
            refreshPreview()
        }

        switchDate.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(showDate = isChecked)
            refreshPreview()
        }

        switchSeconds.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(showSeconds = isChecked)
            refreshPreview()
        }

        if (style == WidgetStyle.CUSTOM) {
            customCard.visibility = View.VISIBLE
            val toggleSurface = findViewById<MaterialButtonToggleGroup>(R.id.toggle_surface)
            val toggleAccent = findViewById<MaterialButtonToggleGroup>(R.id.toggle_accent)
            val tagInput = findViewById<TextInputEditText>(R.id.input_custom_tag)

            toggleSurface.check(surfaceBtnId(config.customSurface))
            toggleAccent.check(accentBtnId(config.customAccent))
            tagInput.setText(config.customTag)

            toggleSurface.addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                config = config.copy(customSurface = surfaceFromBtnId(checkedId))
                refreshPreview()
            }

            toggleAccent.addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                config = config.copy(customAccent = accentFromBtnId(checkedId))
                refreshPreview()
            }

            tagInput.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    config = config.copy(customTag = s?.toString().orEmpty())
                    refreshPreview()
                }
            })
        }

        refreshPreview()

        saveButton.setOnClickListener {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetPrefs.saveForWidget(this, appWidgetId, style, config)
                BaseClockWidgetProvider.updateWidget(this, manager, appWidgetId, style)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            } else {
                WidgetPrefs.saveDefault(this, style, config)
                setResult(RESULT_OK)
            }
            finish()
        }
    }

    private fun refreshPreview() {
        WidgetPreviewHelper.bindPreview(this, previewStage, style, config, compact = false)
    }

    private fun applyInsets(root: View) {
        val l = root.paddingLeft
        val t = root.paddingTop
        val r = root.paddingRight
        val b = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + bars.bottom)
            insets
        }
    }

    private fun formatBtnId(f: TimeFormat) = when (f) {
        TimeFormat.SYSTEM -> R.id.btn_format_system
        TimeFormat.HOUR_12 -> R.id.btn_format_12h
        TimeFormat.HOUR_24 -> R.id.btn_format_24h
    }

    private fun formatFromBtnId(id: Int) = when (id) {
        R.id.btn_format_12h -> TimeFormat.HOUR_12
        R.id.btn_format_24h -> TimeFormat.HOUR_24
        else -> TimeFormat.SYSTEM
    }

    private fun surfaceBtnId(s: CustomSurface) = when (s) {
        CustomSurface.DARK -> R.id.btn_surface_dark
        CustomSurface.LIGHT -> R.id.btn_surface_light
        CustomSurface.CLEAR -> R.id.btn_surface_clear
    }

    private fun surfaceFromBtnId(id: Int) = when (id) {
        R.id.btn_surface_light -> CustomSurface.LIGHT
        R.id.btn_surface_clear -> CustomSurface.CLEAR
        else -> CustomSurface.DARK
    }

    private fun accentBtnId(a: CustomAccent) = when (a) {
        CustomAccent.CYAN -> R.id.btn_accent_cyan
        CustomAccent.EMERALD -> R.id.btn_accent_emerald
        CustomAccent.AMBER -> R.id.btn_accent_amber
        CustomAccent.VIOLET -> R.id.btn_accent_violet
        CustomAccent.ROSE -> R.id.btn_accent_rose
    }

    private fun accentFromBtnId(id: Int) = when (id) {
        R.id.btn_accent_emerald -> CustomAccent.EMERALD
        R.id.btn_accent_amber -> CustomAccent.AMBER
        R.id.btn_accent_violet -> CustomAccent.VIOLET
        R.id.btn_accent_rose -> CustomAccent.ROSE
        else -> CustomAccent.CYAN
    }

    companion object {
        const val EXTRA_STYLE_KEY = "extra_style_key"
    }
}
