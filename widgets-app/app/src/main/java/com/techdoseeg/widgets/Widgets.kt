package com.techdoseeg.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews


val COLORS = intArrayOf(0xFFEEF0F5.toInt(), 0xFFFF7A45.toInt(), 0xFF2EA8FF.toInt(), 0xFF2FD39A.toInt(), 0xFFA98BFF.toInt())
val SCALES = floatArrayOf(0.8f, 1f, 1.2f)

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
)

/** Saved look of one face. */
class Look(context: Context, private val face: Face) {
    private val p = context.getSharedPreferences("looks", Context.MODE_PRIVATE)
    private fun read(name: String, fallback: Int) = p.getInt(face.key + name, fallback)
    private fun write(name: String, v: Int) = p.edit().putInt(face.key + name, v).apply()
    var color: Int get() = read("_color", face.color); set(v) = write("_color", v)
    var size: Int get() = read("_size", 1); set(v) = write("_size", v)
    var card: Int get() = read("_card", face.card); set(v) = write("_card", v)
    var format: Int get() = read("_format", 0); set(v) = write("_format", v)
}

fun buildViews(context: Context, face: Face): RemoteViews {
    val look = Look(context, face)
    val views = RemoteViews(context.packageName, face.layout)
    views.setImageViewResource(R.id.bg, intArrayOf(R.drawable.card_dark, R.drawable.card_glass, R.drawable.card_clear)[look.card])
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
