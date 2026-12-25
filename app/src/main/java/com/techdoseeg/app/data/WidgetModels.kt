package com.techdoseeg.app.data

import android.content.Context
import com.techdoseeg.app.R
import com.techdoseeg.app.widgets.BaseClockWidgetProvider
import com.techdoseeg.app.widgets.CustomClockWidgetProvider
import com.techdoseeg.app.widgets.IosClockWidgetProvider
import com.techdoseeg.app.widgets.MaterialYouClockWidgetProvider
import com.techdoseeg.app.widgets.NothingClockWidgetProvider
import com.techdoseeg.app.widgets.SimpleClockWidgetProvider

enum class WidgetStyle(
    val key: String,
    val nameRes: Int,
    val descRes: Int,
    val layoutRes: Int,
    val providerClass: Class<out BaseClockWidgetProvider>
) {
    SIMPLE(
        key = "simple",
        nameRes = R.string.widget_simple_name,
        descRes = R.string.widget_simple_desc,
        layoutRes = R.layout.widget_simple,
        providerClass = SimpleClockWidgetProvider::class.java
    ),
    NOTHING(
        key = "nothing",
        nameRes = R.string.widget_nothing_name,
        descRes = R.string.widget_nothing_desc,
        layoutRes = R.layout.widget_nothing,
        providerClass = NothingClockWidgetProvider::class.java
    ),
    MATERIAL_YOU(
        key = "material_you",
        nameRes = R.string.widget_material_name,
        descRes = R.string.widget_material_desc,
        layoutRes = R.layout.widget_material,
        providerClass = MaterialYouClockWidgetProvider::class.java
    ),
    IOS(
        key = "ios",
        nameRes = R.string.widget_ios_name,
        descRes = R.string.widget_ios_desc,
        layoutRes = R.layout.widget_ios,
        providerClass = IosClockWidgetProvider::class.java
    ),
    CUSTOM(
        key = "custom",
        nameRes = R.string.widget_custom_name,
        descRes = R.string.widget_custom_desc,
        layoutRes = R.layout.widget_custom,
        providerClass = CustomClockWidgetProvider::class.java
    );

    companion object {
        fun fromKey(key: String?): WidgetStyle =
            entries.firstOrNull { it.key == key } ?: SIMPLE

        fun fromProviderClassName(className: String?): WidgetStyle =
            entries.firstOrNull { it.providerClass.name == className } ?: SIMPLE
    }
}

enum class TimeFormat(val key: String, val labelRes: Int) {
    SYSTEM("system", R.string.format_system),
    HOUR_12("12h", R.string.format_12h),
    HOUR_24("24h", R.string.format_24h);

    companion object {
        fun fromKey(key: String?): TimeFormat =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class CustomSurface(val key: String, val labelRes: Int) {
    DARK("dark", R.string.surface_dark),
    LIGHT("light", R.string.surface_light),
    CLEAR("clear", R.string.surface_clear);

    companion object {
        fun fromKey(key: String?): CustomSurface =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class CustomAccent(val key: String, val label: String, val colorRes: Int) {
    CYAN("cyan", "Cyan", R.color.accent_cyan),
    EMERALD("emerald", "Emerald", R.color.accent_emerald),
    AMBER("amber", "Amber", R.color.accent_amber),
    VIOLET("violet", "Violet", R.color.accent_violet),
    ROSE("rose", "Rose", R.color.accent_rose);

    companion object {
        fun fromKey(key: String?): CustomAccent =
            entries.firstOrNull { it.key == key } ?: CYAN
    }
}

data class WidgetConfig(
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val customSurface: CustomSurface = CustomSurface.DARK,
    val customAccent: CustomAccent = CustomAccent.CYAN,
    val customTag: String = "TECH DOSE"
)

object WidgetPrefs {
    private const val PREFS_NAME = "tech_dose_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun widgetPrefix(appWidgetId: Int) = "w_${appWidgetId}_"
    private fun defaultPrefix(style: WidgetStyle) = "def_${style.key}_"

    fun loadDefault(context: Context, style: WidgetStyle): WidgetConfig {
        val p = prefs(context)
        val pre = defaultPrefix(style)
        return WidgetConfig(
            timeFormat = TimeFormat.fromKey(p.getString("${pre}format", TimeFormat.SYSTEM.key)),
            showDate = p.getBoolean("${pre}date", true),
            showSeconds = p.getBoolean("${pre}seconds", false),
            customSurface = CustomSurface.fromKey(p.getString("${pre}surface", CustomSurface.DARK.key)),
            customAccent = CustomAccent.fromKey(p.getString("${pre}accent", CustomAccent.CYAN.key)),
            customTag = p.getString("${pre}tag", "TECH DOSE") ?: "TECH DOSE"
        )
    }

    fun saveDefault(context: Context, style: WidgetStyle, config: WidgetConfig) {
        val pre = defaultPrefix(style)
        prefs(context).edit()
            .putString("${pre}format", config.timeFormat.key)
            .putBoolean("${pre}date", config.showDate)
            .putBoolean("${pre}seconds", config.showSeconds)
            .putString("${pre}surface", config.customSurface.key)
            .putString("${pre}accent", config.customAccent.key)
            .putString("${pre}tag", config.customTag)
            .apply()
    }

    fun loadForWidget(context: Context, appWidgetId: Int, style: WidgetStyle): WidgetConfig {
        val p = prefs(context)
        val pre = widgetPrefix(appWidgetId)
        val fallback = loadDefault(context, style)
        if (!p.contains("${pre}format")) return fallback
        return WidgetConfig(
            timeFormat = TimeFormat.fromKey(p.getString("${pre}format", fallback.timeFormat.key)),
            showDate = p.getBoolean("${pre}date", fallback.showDate),
            showSeconds = p.getBoolean("${pre}seconds", fallback.showSeconds),
            customSurface = CustomSurface.fromKey(p.getString("${pre}surface", fallback.customSurface.key)),
            customAccent = CustomAccent.fromKey(p.getString("${pre}accent", fallback.customAccent.key)),
            customTag = p.getString("${pre}tag", fallback.customTag) ?: fallback.customTag
        )
    }

    fun saveForWidget(context: Context, appWidgetId: Int, style: WidgetStyle, config: WidgetConfig) {
        val pre = widgetPrefix(appWidgetId)
        prefs(context).edit()
            .putString("${pre}format", config.timeFormat.key)
            .putBoolean("${pre}date", config.showDate)
            .putBoolean("${pre}seconds", config.showSeconds)
            .putString("${pre}surface", config.customSurface.key)
            .putString("${pre}accent", config.customAccent.key)
            .putString("${pre}tag", config.customTag)
            .apply()
        saveDefault(context, style, config)
    }

    fun deleteForWidget(context: Context, appWidgetId: Int) {
        val pre = widgetPrefix(appWidgetId)
        prefs(context).edit()
            .remove("${pre}format")
            .remove("${pre}date")
            .remove("${pre}seconds")
            .remove("${pre}surface")
            .remove("${pre}accent")
            .remove("${pre}tag")
            .apply()
    }
}
