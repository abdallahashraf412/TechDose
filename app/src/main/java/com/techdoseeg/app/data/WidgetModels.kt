package com.techdoseeg.app.data

import android.content.Context
import android.view.Gravity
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
    val defaultFont: WidgetFont,
    val defaultAlign: WidgetAlign,
    val providerClass: Class<out BaseClockWidgetProvider>
) {
    SIMPLE(
        key = "simple",
        nameRes = R.string.widget_simple_name,
        descRes = R.string.widget_simple_desc,
        layoutRes = R.layout.widget_simple,
        defaultFont = WidgetFont.LIGHT,
        defaultAlign = WidgetAlign.CENTER,
        providerClass = SimpleClockWidgetProvider::class.java
    ),
    NOTHING(
        key = "nothing",
        nameRes = R.string.widget_nothing_name,
        descRes = R.string.widget_nothing_desc,
        layoutRes = R.layout.widget_nothing,
        defaultFont = WidgetFont.PIXELIFY,
        defaultAlign = WidgetAlign.LEFT,
        providerClass = NothingClockWidgetProvider::class.java
    ),
    MATERIAL_YOU(
        key = "material_you",
        nameRes = R.string.widget_material_name,
        descRes = R.string.widget_material_desc,
        layoutRes = R.layout.widget_material,
        defaultFont = WidgetFont.BOLD,
        defaultAlign = WidgetAlign.CENTER,
        providerClass = MaterialYouClockWidgetProvider::class.java
    ),
    IOS(
        key = "ios",
        nameRes = R.string.widget_ios_name,
        descRes = R.string.widget_ios_desc,
        layoutRes = R.layout.widget_ios,
        defaultFont = WidgetFont.BEBAS,
        defaultAlign = WidgetAlign.CENTER,
        providerClass = IosClockWidgetProvider::class.java
    ),
    CUSTOM(
        key = "custom",
        nameRes = R.string.widget_custom_name,
        descRes = R.string.widget_custom_desc,
        layoutRes = R.layout.widget_custom,
        defaultFont = WidgetFont.CHAKRA,
        defaultAlign = WidgetAlign.LEFT,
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

enum class TapAction(val key: String, val labelRes: Int) {
    CLOCK("clock", R.string.tap_clock),
    TECH_DOSE("tech_dose", R.string.tap_techdose),
    CUSTOM_APP("custom_app", R.string.tap_pick_app),
    NONE("none", R.string.tap_none);

    companion object {
        fun fromKey(key: String?): TapAction =
            entries.firstOrNull { it.key == key } ?: CLOCK
    }
}

enum class WidgetFont(
    val key: String,
    val labelRes: Int,
    val partLayoutRes: Int,
    val shadowPartLayoutRes: Int,
    val fontResId: Int? = null,
    val sizeScale: Float = 1.0f
) {
    DEFAULT("default", R.string.font_default, R.layout.part_time_light, R.layout.part_time_shadow_light),
    LIGHT("light", R.string.font_light, R.layout.part_time_light, R.layout.part_time_shadow_light),
    BOLD("bold", R.string.font_bold, R.layout.part_time_bold, R.layout.part_time_shadow_bold),
    MONO("mono", R.string.font_mono, R.layout.part_time_mono, R.layout.part_time_shadow_mono, sizeScale = 0.86f),
    SERIF("serif", R.string.font_serif, R.layout.part_time_serif, R.layout.part_time_shadow_serif, sizeScale = 0.96f),
    CONDENSED("condensed", R.string.font_condensed, R.layout.part_time_condensed, R.layout.part_time_shadow_condensed, sizeScale = 1.06f),
    PIXELIFY("pixelify", R.string.font_pixelify, R.layout.part_time_pixelify, R.layout.part_time_shadow_pixelify, R.font.font_pixelify, 0.96f),
    SILKSCREEN("silkscreen", R.string.font_silkscreen, R.layout.part_time_silkscreen, R.layout.part_time_shadow_silkscreen, R.font.font_silkscreen, 0.72f),
    VT323("vt323", R.string.font_vt323, R.layout.part_time_vt323, R.layout.part_time_shadow_vt323, R.font.font_vt323, 1.18f),
    ORBITRON("orbitron", R.string.font_orbitron, R.layout.part_time_orbitron, R.layout.part_time_shadow_orbitron, R.font.font_orbitron, 0.80f),
    CHAKRA("chakra", R.string.font_chakra, R.layout.part_time_chakra, R.layout.part_time_shadow_chakra, R.font.font_chakra, 0.96f),
    AUDIOWIDE("audiowide", R.string.font_audiowide, R.layout.part_time_audiowide, R.layout.part_time_shadow_audiowide, R.font.font_audiowide, 0.84f),
    SHARETECH("sharetech", R.string.font_sharetech, R.layout.part_time_sharetech, R.layout.part_time_shadow_sharetech, R.font.font_sharetech, 1.02f),
    SPACE("space", R.string.font_space, R.layout.part_time_space, R.layout.part_time_shadow_space, R.font.font_space, 0.96f),
    BEBAS("bebas", R.string.font_bebas, R.layout.part_time_bebas, R.layout.part_time_shadow_bebas, R.font.font_bebas, 1.22f),
    TEKO("teko", R.string.font_teko, R.layout.part_time_teko, R.layout.part_time_shadow_teko, R.font.font_teko, 1.30f),
    RIGHTEOUS("righteous", R.string.font_righteous, R.layout.part_time_righteous, R.layout.part_time_shadow_righteous, R.font.font_righteous, 0.96f),
    BLACKOPS("blackops", R.string.font_blackops, R.layout.part_time_blackops, R.layout.part_time_shadow_blackops, R.font.font_blackops, 0.88f),
    PLAYFAIR("playfair", R.string.font_playfair, R.layout.part_time_playfair, R.layout.part_time_shadow_playfair, R.font.font_playfair, 0.96f);

    fun resolveFor(style: WidgetStyle): WidgetFont =
        if (this == DEFAULT) style.defaultFont else this

    companion object {
        fun fromKey(key: String?): WidgetFont =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class CardSurface(val key: String, val labelRes: Int) {
    DEFAULT("default", R.string.surface_default),
    DARK("dark", R.string.surface_dark),
    LIGHT("light", R.string.surface_light),
    GLASS("glass", R.string.surface_glass),
    CLEAR("clear", R.string.surface_clear);

    companion object {
        fun fromKey(key: String?): CardSurface =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class WidgetFit(
    val key: String,
    val labelRes: Int,
    val clockSp: Int,
    val dateSp: Int,
    val paddingDp: Int
) {
    COMPACT("compact", R.string.fit_compact, 34, 11, 8),
    NORMAL("normal", R.string.fit_normal, 48, 13, 16),
    LARGE("large", R.string.fit_large, 58, 15, 12),
    FILL("fill", R.string.fit_fill, 68, 16, 6);

    companion object {
        fun fromKey(key: String?): WidgetFit =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class WidgetAlign(
    val key: String,
    val labelRes: Int,
    val layoutGravity: Int
) {
    LEFT("left", R.string.align_left, Gravity.START or Gravity.CENTER_VERTICAL),
    CENTER("center", R.string.align_center, Gravity.CENTER),
    RIGHT("right", R.string.align_right, Gravity.END or Gravity.CENTER_VERTICAL);

    companion object {
        fun fromKey(key: String?): WidgetAlign =
            entries.firstOrNull { it.key == key } ?: CENTER
    }
}

enum class CustomAccent(val key: String, val label: String, val colorRes: Int) {
    CYAN("cyan", "Cyan", R.color.accent_cyan),
    EMERALD("emerald", "Mint", R.color.accent_emerald),
    AMBER("amber", "Gold", R.color.accent_amber),
    VIOLET("violet", "Violet", R.color.accent_violet),
    ROSE("rose", "Rose", R.color.accent_rose),
    RED("red", "Red", R.color.nothing_red);

    companion object {
        fun fromKey(key: String?): CustomAccent =
            entries.firstOrNull { it.key == key } ?: CYAN
    }
}

data class WidgetConfig(
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val tapAction: TapAction = TapAction.CLOCK,
    val tapPackage: String = "",
    val tapLabel: String = "",
    val font: WidgetFont = WidgetFont.DEFAULT,
    val surface: CardSurface = CardSurface.DEFAULT,
    val clockSizeSp: Int = 48,
    val dateSizeSp: Int = 13,
    val paddingDp: Int = 16,
    val align: WidgetAlign = WidgetAlign.CENTER,
    val customAccent: CustomAccent = CustomAccent.CYAN,
    val customTag: String = "TECH DOSE"
) {
    fun tapSummary(context: Context): String = when (tapAction) {
        TapAction.CLOCK -> context.getString(R.string.tap_summary_clock)
        TapAction.TECH_DOSE -> context.getString(R.string.tap_summary_techdose)
        TapAction.CUSTOM_APP -> if (tapLabel.isNotBlank()) {
            context.getString(R.string.tap_summary_app, tapLabel)
        } else {
            context.getString(R.string.tap_summary_clock)
        }
        TapAction.NONE -> context.getString(R.string.tap_summary_none)
    }
}

object WidgetPrefs {
    private const val PREFS_NAME = "tech_dose_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun widgetPrefix(appWidgetId: Int) = "w_${appWidgetId}_"
    private fun defaultPrefix(style: WidgetStyle) = "def_${style.key}_"

    private fun readConfig(context: Context, pre: String, style: WidgetStyle, fallback: WidgetConfig?): WidgetConfig {
        val p = prefs(context)
        val base = fallback ?: WidgetConfig(
            align = style.defaultAlign,
            surface = if (style == WidgetStyle.CUSTOM) CardSurface.DARK else CardSurface.DEFAULT,
            customAccent = if (style == WidgetStyle.NOTHING) CustomAccent.RED else CustomAccent.CYAN
        )
        return WidgetConfig(
            timeFormat = TimeFormat.fromKey(p.getString("${pre}format", base.timeFormat.key)),
            showDate = p.getBoolean("${pre}date", base.showDate),
            showSeconds = p.getBoolean("${pre}seconds", base.showSeconds),
            tapAction = TapAction.fromKey(p.getString("${pre}tap_action", base.tapAction.key)),
            tapPackage = p.getString("${pre}tap_pkg", base.tapPackage) ?: base.tapPackage,
            tapLabel = p.getString("${pre}tap_label", base.tapLabel) ?: base.tapLabel,
            font = WidgetFont.fromKey(p.getString("${pre}font", base.font.key)),
            surface = CardSurface.fromKey(p.getString("${pre}surface", base.surface.key)),
            clockSizeSp = p.getInt("${pre}clock_sp", base.clockSizeSp).coerceIn(20, 96),
            dateSizeSp = p.getInt("${pre}date_sp", base.dateSizeSp).coerceIn(8, 26),
            paddingDp = p.getInt("${pre}pad_dp", base.paddingDp).coerceIn(0, 36),
            align = WidgetAlign.fromKey(p.getString("${pre}align", base.align.key)),
            customAccent = CustomAccent.fromKey(p.getString("${pre}accent", base.customAccent.key)),
            customTag = p.getString("${pre}tag", base.customTag) ?: base.customTag
        )
    }

    private fun writeConfig(context: Context, pre: String, config: WidgetConfig) {
        prefs(context).edit()
            .putString("${pre}format", config.timeFormat.key)
            .putBoolean("${pre}date", config.showDate)
            .putBoolean("${pre}seconds", config.showSeconds)
            .putString("${pre}tap_action", config.tapAction.key)
            .putString("${pre}tap_pkg", config.tapPackage)
            .putString("${pre}tap_label", config.tapLabel)
            .putString("${pre}font", config.font.key)
            .putString("${pre}surface", config.surface.key)
            .putInt("${pre}clock_sp", config.clockSizeSp.coerceIn(20, 96))
            .putInt("${pre}date_sp", config.dateSizeSp.coerceIn(8, 26))
            .putInt("${pre}pad_dp", config.paddingDp.coerceIn(0, 36))
            .putString("${pre}align", config.align.key)
            .putString("${pre}accent", config.customAccent.key)
            .putString("${pre}tag", config.customTag)
            .apply()
    }

    fun loadDefault(context: Context, style: WidgetStyle): WidgetConfig =
        readConfig(context, defaultPrefix(style), style, null)

    fun saveDefault(context: Context, style: WidgetStyle, config: WidgetConfig) =
        writeConfig(context, defaultPrefix(style), config)

    fun loadForWidget(context: Context, appWidgetId: Int, style: WidgetStyle): WidgetConfig {
        val fallback = loadDefault(context, style)
        val pre = widgetPrefix(appWidgetId)
        if (!prefs(context).contains("${pre}format")) return fallback
        return readConfig(context, pre, style, fallback)
    }

    fun saveForWidget(context: Context, appWidgetId: Int, style: WidgetStyle, config: WidgetConfig) {
        writeConfig(context, widgetPrefix(appWidgetId), config)
        saveDefault(context, style, config)
    }

    fun deleteForWidget(context: Context, appWidgetId: Int) {
        val pre = widgetPrefix(appWidgetId)
        prefs(context).edit()
            .remove("${pre}format")
            .remove("${pre}date")
            .remove("${pre}seconds")
            .remove("${pre}tap_action")
            .remove("${pre}tap_pkg")
            .remove("${pre}tap_label")
            .remove("${pre}font")
            .remove("${pre}surface")
            .remove("${pre}clock_sp")
            .remove("${pre}date_sp")
            .remove("${pre}pad_dp")
            .remove("${pre}align")
            .remove("${pre}accent")
            .remove("${pre}tag")
            .apply()
    }
}
