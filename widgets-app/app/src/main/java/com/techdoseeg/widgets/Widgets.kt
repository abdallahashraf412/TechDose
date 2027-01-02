package com.techdoseeg.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews


val COLORS = intArrayOf(
    0xFFEEF0F5.toInt(), 0xFF38BDF8.toInt(), 0xFF3B82F6.toInt(), 0xFF22D3EE.toInt(), 0xFF2FD39A.toInt(), 0xFFA3E635.toInt(),
    0xFFFACC15.toInt(), 0xFFFF7A45.toInt(), 0xFFFB7185.toInt(), 0xFFE879F9.toInt(), 0xFFA98BFF.toInt(), 0xFF94A3B8.toInt()
)
val COLOR_NAMES = listOf(
    "أبيض" to "White", "سماوي" to "Sky blue", "أزرق" to "Blue", "تركواز" to "Cyan", "أخضر" to "Green", "ليموني" to "Lime",
    "أصفر" to "Yellow", "برتقالي" to "Orange", "وردي" to "Rose", "فوشيا" to "Fuchsia", "بنفسجي" to "Violet", "فضي" to "Silver"
)
val SCALES = floatArrayOf(0.7f, 0.85f, 1f, 1.15f, 1.3f)
val CARDS = listOf(
    "غامق" to "Dark", "زجاجي" to "Glass", "شفاف" to "Clear", "أسود" to "Black",
    "كحلي" to "Navy", "محيط" to "Ocean", "بنفسجي" to "Violet", "غابة" to "Forest"
)
private val CARD_DRAWABLES = arrayOf(
    intArrayOf(R.drawable.card_dark_0, R.drawable.card_dark_1, R.drawable.card_dark_2),
    intArrayOf(R.drawable.card_glass_0, R.drawable.card_glass_1, R.drawable.card_glass_2),
    intArrayOf(R.drawable.card_clear_0, R.drawable.card_clear_1, R.drawable.card_clear_2),
    intArrayOf(R.drawable.card_black_0, R.drawable.card_black_1, R.drawable.card_black_2),
    intArrayOf(R.drawable.card_navy_0, R.drawable.card_navy_1, R.drawable.card_navy_2),
    intArrayOf(R.drawable.card_ocean_0, R.drawable.card_ocean_1, R.drawable.card_ocean_2),
    intArrayOf(R.drawable.card_violet_0, R.drawable.card_violet_1, R.drawable.card_violet_2),
    intArrayOf(R.drawable.card_forest_0, R.drawable.card_forest_1, R.drawable.card_forest_2),
)

data class Face(
    val key: String, val ar: String, val en: String, val layout: Int, val provider: Class<out ClockWidget>,
    val sizes: Map<Int, Float>, val tinted: IntArray, val formats: Map<Int, Pair<String, String>>,
    val color: Int, val card: Int, val drawn: Boolean
) {
    val weather get() = key == "now" || key == "forecast" || key == "details"
}

val FACES = listOf(
    Face("techdose", "تك دوز", "Tech Dose", R.layout.w_techdose, TechDoseWidget::class.java, mapOf(R.id.t1 to 46f, R.id.d to 12f, R.id.a to 11f), intArrayOf(R.id.t1, R.id.a), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 1, 0, false),
    Face("nothing", "ناثينج", "Nothing", R.layout.w_nothing, NothingWidget::class.java, mapOf(R.id.t1 to 44f, R.id.d to 12f), intArrayOf(R.id.t1), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 0, 0, false),
    Face("ios", "ستايل iOS", "iOS", R.layout.w_ios, IosWidget::class.java, mapOf(R.id.t1 to 56f, R.id.d to 13f), intArrayOf(R.id.t1), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 0, 1, false),
    Face("digits", "أرقام كبيرة", "Big Digits", R.layout.w_digits, BigDigitsWidget::class.java, mapOf(R.id.t1 to 52f, R.id.t2 to 52f), intArrayOf(R.id.t2), mapOf(R.id.t1 to Pair("hh", "HH"), R.id.t2 to Pair("mm", "mm")), 1, 0, false),
    Face("tiles", "مربعات الدوز", "Dose Tiles", R.layout.w_tiles, DoseTilesWidget::class.java, mapOf(R.id.t1 to 34f, R.id.t2 to 34f, R.id.d to 12f), intArrayOf(R.id.t2), mapOf(R.id.t1 to Pair("hh", "HH"), R.id.t2 to Pair("mm", "mm")), 1, 0, false),
    Face("today", "كارت النهارده", "Today Card", R.layout.w_today, TodayCalendarWidget::class.java, mapOf(R.id.t1 to 56f, R.id.a to 15f, R.id.d to 12f), intArrayOf(R.id.a), emptyMap(), 1, 0, false),
    Face("bigdates", "تاريخ كبير", "Big Dates", R.layout.w_bigdates, BigDatesWidget::class.java, mapOf(R.id.t1 to 78f, R.id.d to 14f), intArrayOf(R.id.t1), emptyMap(), 0, 0, false),
    Face("dosedates", "تاريخ الدوز", "Dose Dates", R.layout.w_dosedates, DoseDatesWidget::class.java, mapOf(R.id.t1 to 36f, R.id.a to 13f, R.id.d to 13f), intArrayOf(R.id.t1), emptyMap(), 1, 0, false),
    Face("month", "تقويم الشهر", "Month Grid", R.layout.w_month, MonthGridCalendarWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
    Face("year", "تقدم السنة", "Year Progress", R.layout.w_year, YearProgressCalendarWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
    Face("now", "الطقس دلوقتي", "Weather Now", R.layout.w_now, NowWeatherWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 2, 0, true),
    Face("forecast", "توقعات ٣ أيام", "3-Day Forecast", R.layout.w_forecast, ForecastWeatherWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 2, 0, true),
    Face("details", "تفاصيل الطقس", "Weather Details", R.layout.w_details, DetailsWeatherWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 2, 0, true),
    Face("analog", "عقارب", "Analog", R.layout.w_analog, AnalogWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 0, 0, false),
    Face("thin", "خط رفيع", "Thin", R.layout.w_thin, ThinWidget::class.java, mapOf(R.id.t1 to 58f), intArrayOf(R.id.t1), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 1, 2, false),
    Face("side", "تاريخ جنب الساعة", "Side by side", R.layout.w_side, SideWidget::class.java, mapOf(R.id.t1 to 44f, R.id.a to 16f, R.id.d to 14f), intArrayOf(R.id.a), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 1, 0, false),
    Face("weekday", "اسم اليوم", "Weekday", R.layout.w_weekday, WeekdayWidget::class.java, mapOf(R.id.a to 30f, R.id.t1 to 24f, R.id.d to 12f), intArrayOf(R.id.a), mapOf(R.id.t1 to Pair("h:mm", "HH:mm")), 1, 4, false),
    Face("pill", "كبسولة", "Pill", R.layout.w_pill, PillWidget::class.java, mapOf(R.id.t1 to 34f), intArrayOf(R.id.t1), mapOf(R.id.t1 to Pair("h:mm a", "HH:mm")), 1, 0, false),
    Face("week", "أسبوعك", "Week strip", R.layout.w_week, WeekWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
    Face("monthbar", "تقدم الشهر", "Month Progress", R.layout.w_monthbar, MonthProgressWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
    Face("battery", "البطارية", "Battery", R.layout.w_battery, BatteryWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
    Face("storage", "المساحة", "Storage", R.layout.w_storage, StorageWidget::class.java, emptyMap(), intArrayOf(), emptyMap(), 1, 0, true),
)

/** Saved look of one face. */
class Look(context: Context, private val face: Face) {
    private val p = context.getSharedPreferences("looks", Context.MODE_PRIVATE)
    private fun read(name: String, fallback: Int) = p.getInt(face.key + name, fallback)
    private fun write(name: String, v: Int) = p.edit().putInt(face.key + name, v).apply()
    var color: Int get() = read("_color", face.color); set(v) = write("_color", v)
    var size: Int get() = read("_size2", 2); set(v) = write("_size2", v)
    var card: Int get() = read("_card", face.card); set(v) = write("_card", v)
    var format: Int get() = read("_format", 0); set(v) = write("_format", v)
    var corner: Int get() = read("_corner", 1); set(v) = write("_corner", v)
    var opacity: Int get() = read("_opacity", 100); set(v) = write("_opacity", v)
    var align: Int get() = read("_align", 1); set(v) = write("_align", v)
    var date: Int get() = read("_date", 1); set(v) = write("_date", v)
    var padding: Int get() = read("_padding", 1); set(v) = write("_padding", v)
    fun reset() {
        val edit = p.edit()
        listOf("_color", "_size2", "_card", "_format", "_corner", "_opacity", "_align", "_date", "_padding").forEach { edit.remove(face.key + it) }
        edit.apply()
    }
}

fun buildViews(context: Context, face: Face): RemoteViews {
    val look = Look(context, face)
    val views = RemoteViews(context.packageName, face.layout)
    views.setImageViewResource(R.id.bg, CARD_DRAWABLES[look.card][look.corner])
    views.setInt(R.id.bg, "setImageAlpha", look.opacity * 255 / 100)
    views.setInt(R.id.box, "setGravity", Gravity.CENTER_VERTICAL or intArrayOf(Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END)[look.align])
    val pad = (intArrayOf(4, 10, 20)[look.padding] * context.resources.displayMetrics.density).toInt()
    views.setViewPadding(R.id.box, pad, pad, pad, pad)
    if (R.id.d in face.sizes) views.setViewVisibility(R.id.d, if (look.date == 1) View.VISIBLE else View.GONE)
    if (face.drawn) views.setImageViewBitmap(R.id.img, drawFace(context, face, look))
    for ((id, sp) in face.sizes) views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * SCALES[look.size])
    for (id in face.tinted) views.setTextColor(id, COLORS[look.color])
    // 1 = 12h, 2 = 24h; 0 leaves the phone's own setting
    if (look.format != 0) for ((id, pattern) in face.formats) {
        val chosen = if (look.format == 1) pattern.first else pattern.second
        views.setCharSequence(id, "setFormat12Hour", chosen)
        views.setCharSequence(id, "setFormat24Hour", chosen)
    }
    val open = Intent(context, MainActivity::class.java)
    views.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
    return views
}

fun refresh(context: Context, face: Face) {
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(ComponentName(context, face.provider))
    if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context, face))
}

abstract class ClockWidget(private val key: String) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val face = FACES.first { it.key == key }
        manager.updateAppWidget(ids, buildViews(context, face))
        if (face.weather) {
            val pending = goAsync()
            Thread {
                try {
                    if (Weather.fetch(context)) manager.updateAppWidget(ids, buildViews(context, face))
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }
}
class TechDoseWidget : ClockWidget("techdose")
class NothingWidget : ClockWidget("nothing")
class IosWidget : ClockWidget("ios")
class BigDigitsWidget : ClockWidget("digits")
class DoseTilesWidget : ClockWidget("tiles")
class TodayCalendarWidget : ClockWidget("today")
class BigDatesWidget : ClockWidget("bigdates")
class DoseDatesWidget : ClockWidget("dosedates")
class MonthGridCalendarWidget : ClockWidget("month")
class YearProgressCalendarWidget : ClockWidget("year")
class NowWeatherWidget : ClockWidget("now")
class ForecastWeatherWidget : ClockWidget("forecast")
class DetailsWeatherWidget : ClockWidget("details")
class AnalogWidget : ClockWidget("analog")
class ThinWidget : ClockWidget("thin")
class SideWidget : ClockWidget("side")
class WeekdayWidget : ClockWidget("weekday")
class PillWidget : ClockWidget("pill")
class WeekWidget : ClockWidget("week")
class MonthProgressWidget : ClockWidget("monthbar")
class BatteryWidget : ClockWidget("battery")
class StorageWidget : ClockWidget("storage")
