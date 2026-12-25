package com.techdoseeg.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.techdoseeg.app.data.CardSurface
import com.techdoseeg.app.data.CustomAccent
import com.techdoseeg.app.data.TapAction
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetAlign
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetFit
import com.techdoseeg.app.data.WidgetFont
import com.techdoseeg.app.data.WidgetPrefs
import com.techdoseeg.app.data.WidgetStyle
import com.techdoseeg.app.ui.WidgetPreviewHelper
import com.techdoseeg.app.widgets.BaseClockWidgetProvider

class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var style: WidgetStyle
    private lateinit var config: WidgetConfig
    private lateinit var previewStage: FrameLayout
    private lateinit var tapSummary: TextView
    private lateinit var toggleTap: MaterialButtonToggleGroup
    private var suppressTapListener = false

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
            WidgetStyle.fromProviderClassName(manager.getAppWidgetInfo(appWidgetId)?.provider?.className)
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
        tapSummary = findViewById(R.id.tap_action_summary)

        // 1. Tap Action (Interactive App Launcher)
        toggleTap = findViewById(R.id.toggle_tap_action)
        syncTapUI()
        toggleTap.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked || suppressTapListener) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.btn_tap_clock -> {
                    config = config.copy(tapAction = TapAction.CLOCK, tapPackage = "", tapLabel = "")
                    tapSummary.text = config.tapSummary(this)
                }
                R.id.btn_tap_techdose -> {
                    config = config.copy(tapAction = TapAction.TECH_DOSE, tapPackage = "", tapLabel = "")
                    tapSummary.text = config.tapSummary(this)
                }
                R.id.btn_tap_custom -> {
                    openAppPickerDialog()
                }
                R.id.btn_tap_none -> {
                    config = config.copy(tapAction = TapAction.NONE, tapPackage = "", tapLabel = "")
                    tapSummary.text = config.tapSummary(this)
                }
            }
        }
        // Allow re-tapping "Pick App…" even if already selected to swap apps
        findViewById<MaterialButton>(R.id.btn_tap_custom).setOnClickListener {
            if (config.tapAction == TapAction.CUSTOM_APP) {
                openAppPickerDialog()
            }
        }

        // 2. Font selector (all 5 styles)
        val toggleFont = findViewById<MaterialButtonToggleGroup>(R.id.toggle_font)
        toggleFont.check(fontBtnId(config.font))
        toggleFont.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            config = config.copy(font = fontFromBtnId(checkedId))
            refreshPreview()
        }

        // 3. Card Style / Surface selector (all 5 styles)
        val toggleSurface = findViewById<MaterialButtonToggleGroup>(R.id.toggle_surface)
        toggleSurface.check(surfaceBtnId(config.surface))
        toggleSurface.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            config = config.copy(surface = surfaceFromBtnId(checkedId))
            refreshPreview()
        }

        // 4. Fit & Size selector (all 5 styles)
        val toggleFit = findViewById<MaterialButtonToggleGroup>(R.id.toggle_fit)
        toggleFit.check(fitBtnId(config.fit))
        toggleFit.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            config = config.copy(fit = fitFromBtnId(checkedId))
            refreshPreview()
        }

        // 5. Alignment selector (all 5 styles)
        val toggleAlign = findViewById<MaterialButtonToggleGroup>(R.id.toggle_align)
        toggleAlign.check(alignBtnId(config.align))
        toggleAlign.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            config = config.copy(align = alignFromBtnId(checkedId))
            refreshPreview()
        }

        // 6. Time format & toggles
        val toggleFormat = findViewById<MaterialButtonToggleGroup>(R.id.toggle_format)
        val switchDate = findViewById<MaterialSwitch>(R.id.switch_show_date)
        val switchSeconds = findViewById<MaterialSwitch>(R.id.switch_show_seconds)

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

        // 7. Accent color & signature tag (Custom + Nothing)
        val customCard = findViewById<MaterialCardView>(R.id.custom_options_card)
        val tagLayout = findViewById<TextInputLayout>(R.id.custom_tag_layout)
        val supportsAccent = style == WidgetStyle.CUSTOM || style == WidgetStyle.NOTHING
        if (supportsAccent) {
            customCard.visibility = View.VISIBLE
            val toggleAccent = findViewById<MaterialButtonToggleGroup>(R.id.toggle_accent)
            toggleAccent.check(accentBtnId(config.customAccent))
            toggleAccent.addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                config = config.copy(customAccent = accentFromBtnId(checkedId))
                refreshPreview()
            }

            if (style == WidgetStyle.CUSTOM) {
                tagLayout.visibility = View.VISIBLE
                val tagInput = findViewById<TextInputEditText>(R.id.input_custom_tag)
                tagInput.setText(config.customTag)
                tagInput.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        config = config.copy(customTag = s?.toString().orEmpty())
                        refreshPreview()
                    }
                })
            } else {
                tagLayout.visibility = View.GONE
            }
        }

        refreshPreview()

        findViewById<MaterialButton>(R.id.btn_save_widget).setOnClickListener {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetPrefs.saveForWidget(this, appWidgetId, style, config)
                BaseClockWidgetProvider.updateWidget(this, manager, appWidgetId, style)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            } else {
                WidgetPrefs.saveDefault(this, style, config)
                Toast.makeText(this, R.string.defaults_saved, Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
            }
            finish()
        }
    }

    private fun syncTapUI() {
        suppressTapListener = true
        toggleTap.check(tapBtnId(config.tapAction))
        suppressTapListener = false
        tapSummary.text = config.tapSummary(this)
    }

    private fun openAppPickerDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_app_picker, null)
        val searchInput = dialogView.findViewById<TextInputEditText>(R.id.input_app_search)
        val statusText = dialogView.findViewById<TextView>(R.id.app_picker_status)
        val listView = dialogView.findViewById<ListView>(R.id.app_picker_list)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.pick_app_title)
            .setView(dialogView)
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                if (config.tapAction != TapAction.CUSTOM_APP || config.tapPackage.isBlank()) {
                    syncTapUI()
                }
            }
            .setOnCancelListener {
                if (config.tapAction != TapAction.CUSTOM_APP || config.tapPackage.isBlank()) {
                    syncTapUI()
                }
            }
            .create()

        dialog.show()

        Thread {
            val pm = packageManager
            val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(queryIntent, 0)
            val apps = resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    val icon = info.loadIcon(pm)
                    AppEntry(label, pkg, icon)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }

            runOnUiThread {
                if (isFinishing || !dialog.isShowing) return@runOnUiThread
                val adapter = AppListAdapter(apps)
                listView.adapter = adapter
                if (apps.isEmpty()) {
                    statusText.text = getString(R.string.pick_app_empty)
                } else {
                    statusText.visibility = View.GONE
                    listView.visibility = View.VISIBLE
                }

                listView.setOnItemClickListener { _, _, position, _ ->
                    val picked = adapter.getItem(position)
                    config = config.copy(
                        tapAction = TapAction.CUSTOM_APP,
                        tapPackage = picked.packageName,
                        tapLabel = picked.label
                    )
                    syncTapUI()
                    dialog.dismiss()
                }

                searchInput.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        val query = s?.toString().orEmpty().trim().lowercase()
                        val filtered = if (query.isEmpty()) {
                            apps
                        } else {
                            apps.filter {
                                it.label.lowercase().contains(query) ||
                                    it.packageName.lowercase().contains(query)
                            }
                        }
                        adapter.submit(filtered)
                        if (filtered.isEmpty()) {
                            statusText.text = getString(R.string.pick_app_empty)
                            statusText.visibility = View.VISIBLE
                            listView.visibility = View.GONE
                        } else {
                            statusText.visibility = View.GONE
                            listView.visibility = View.VISIBLE
                        }
                    }
                })
            }
        }.start()
    }

    private data class AppEntry(
        val label: String,
        val packageName: String,
        val icon: Drawable
    )

    private inner class AppListAdapter(initial: List<AppEntry>) : BaseAdapter() {
        private var items: List<AppEntry> = initial

        fun submit(newItems: List<AppEntry>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): AppEntry = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@WidgetConfigActivity)
                .inflate(R.layout.item_app_picker, parent, false)
            val entry = items[position]
            view.findViewById<ImageView>(R.id.app_item_icon).setImageDrawable(entry.icon)
            view.findViewById<TextView>(R.id.app_item_name).text = entry.label
            view.findViewById<TextView>(R.id.app_item_pkg).text = entry.packageName
            return view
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

    private fun tapBtnId(a: TapAction) = when (a) {
        TapAction.CLOCK -> R.id.btn_tap_clock
        TapAction.TECH_DOSE -> R.id.btn_tap_techdose
        TapAction.CUSTOM_APP -> R.id.btn_tap_custom
        TapAction.NONE -> R.id.btn_tap_none
    }

    private fun fontBtnId(f: WidgetFont) = when (f) {
        WidgetFont.DEFAULT -> R.id.btn_font_default
        WidgetFont.LIGHT -> R.id.btn_font_light
        WidgetFont.BOLD -> R.id.btn_font_bold
        WidgetFont.MONO -> R.id.btn_font_mono
        WidgetFont.SERIF -> R.id.btn_font_serif
        WidgetFont.CONDENSED -> R.id.btn_font_condensed
    }

    private fun fontFromBtnId(id: Int) = when (id) {
        R.id.btn_font_light -> WidgetFont.LIGHT
        R.id.btn_font_bold -> WidgetFont.BOLD
        R.id.btn_font_mono -> WidgetFont.MONO
        R.id.btn_font_serif -> WidgetFont.SERIF
        R.id.btn_font_condensed -> WidgetFont.CONDENSED
        else -> WidgetFont.DEFAULT
    }

    private fun surfaceBtnId(s: CardSurface) = when (s) {
        CardSurface.DEFAULT -> R.id.btn_surface_default
        CardSurface.DARK -> R.id.btn_surface_dark
        CardSurface.LIGHT -> R.id.btn_surface_light
        CardSurface.GLASS -> R.id.btn_surface_glass
        CardSurface.CLEAR -> R.id.btn_surface_clear
    }

    private fun surfaceFromBtnId(id: Int) = when (id) {
        R.id.btn_surface_dark -> CardSurface.DARK
        R.id.btn_surface_light -> CardSurface.LIGHT
        R.id.btn_surface_glass -> CardSurface.GLASS
        R.id.btn_surface_clear -> CardSurface.CLEAR
        else -> CardSurface.DEFAULT
    }

    private fun fitBtnId(f: WidgetFit) = when (f) {
        WidgetFit.COMPACT -> R.id.btn_fit_compact
        WidgetFit.NORMAL -> R.id.btn_fit_normal
        WidgetFit.LARGE -> R.id.btn_fit_large
        WidgetFit.FILL -> R.id.btn_fit_fill
    }

    private fun fitFromBtnId(id: Int) = when (id) {
        R.id.btn_fit_compact -> WidgetFit.COMPACT
        R.id.btn_fit_large -> WidgetFit.LARGE
        R.id.btn_fit_fill -> WidgetFit.FILL
        else -> WidgetFit.NORMAL
    }

    private fun alignBtnId(a: WidgetAlign) = when (a) {
        WidgetAlign.LEFT -> R.id.btn_align_left
        WidgetAlign.CENTER -> R.id.btn_align_center
        WidgetAlign.RIGHT -> R.id.btn_align_right
    }

    private fun alignFromBtnId(id: Int) = when (id) {
        R.id.btn_align_left -> WidgetAlign.LEFT
        R.id.btn_align_right -> WidgetAlign.RIGHT
        else -> WidgetAlign.CENTER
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

    private fun accentBtnId(a: CustomAccent) = when (a) {
        CustomAccent.CYAN -> R.id.btn_accent_cyan
        CustomAccent.EMERALD -> R.id.btn_accent_emerald
        CustomAccent.AMBER -> R.id.btn_accent_amber
        CustomAccent.VIOLET -> R.id.btn_accent_violet
        CustomAccent.ROSE -> R.id.btn_accent_rose
        CustomAccent.RED -> R.id.btn_accent_red
    }

    private fun accentFromBtnId(id: Int) = when (id) {
        R.id.btn_accent_emerald -> CustomAccent.EMERALD
        R.id.btn_accent_amber -> CustomAccent.AMBER
        R.id.btn_accent_violet -> CustomAccent.VIOLET
        R.id.btn_accent_rose -> CustomAccent.ROSE
        R.id.btn_accent_red -> CustomAccent.RED
        else -> CustomAccent.CYAN
    }

    companion object {
        const val EXTRA_STYLE_KEY = "extra_style_key"
    }
}
