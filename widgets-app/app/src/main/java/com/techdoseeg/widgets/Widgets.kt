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

data class Face(val key: String, val ar: String, val en: String, val layout: Int, val provider: Class<out ClockWidget>, val sizes: Map<Int, Float>)

val FACES = listOf(
    Face("digital", "رقمي بسيط", "Digital", R.layout.w_digital, DigitalWidget::class.java, mapOf(R.id.t1 to 52f, R.id.d to 13f)),
    Face("stack", "مكدّس", "Stacked", R.layout.w_stack, StackWidget::class.java, mapOf(R.id.t1 to 48f, R.id.t2 to 48f)),
    Face("analog", "عقارب", "Analog", R.layout.w_analog, AnalogWidget::class.java, mapOf()),
    Face("thin", "خط رفيع", "Thin", R.layout.w_thin, ThinWidget::class.java, mapOf(R.id.t1 to 60f)),
    Face("night", "ليلي", "Night", R.layout.w_night, NightWidget::class.java, mapOf(R.id.t1 to 54f)),
    Face("date", "ساعة وتاريخ", "Date card", R.layout.w_date, DateWidget::class.java, mapOf(R.id.t2 to 46f, R.id.d to 14f, R.id.t1 to 22f)),
)

/** Saved look of one face. */
class Look(context: Context, private val key: String) {
    private val p = context.getSharedPreferences("looks", Context.MODE_PRIVATE)
    var color: Int
        get() = p.getInt(key + "_color", if (key == "night") 1 else 0)
        set(v) { p.edit().putInt(key + "_color", v).apply() }
    var size: Int
        get() = p.getInt(key + "_size", 1)
        set(v) { p.edit().putInt(key + "_size", v).apply() }
    var card: Int
        get() = p.getInt(key + "_card", 0)
        set(v) { p.edit().putInt(key + "_card", v).apply() }
    var format: Int
        get() = p.getInt(key + "_format", 0)
        set(v) { p.edit().putInt(key + "_format", v).apply() }
}

fun buildViews(context: Context, face: Face): RemoteViews {
    val look = Look(context, face.key)
    val views = RemoteViews(context.packageName, face.layout)
    views.setImageViewResource(R.id.bg, intArrayOf(R.drawable.card_dark, R.drawable.card_glass, R.drawable.card_clear)[look.card])
    for ((id, sp) in face.sizes) {
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp * SCALES[look.size])
        val isTime = id == R.id.t1 || (id == R.id.t2 && face.key == "stack")
        val tinted = if (face.key == "stack") id == R.id.t2 else isTime
        if (tinted) views.setTextColor(id, COLORS[look.color])
        // 1 = 12h, 2 = 24h; 0 leaves the phone's own setting
        if (isTime && look.format != 0) {
            val pattern = when {
                face.key == "stack" && id == R.id.t2 -> "mm"
                face.key == "stack" -> if (look.format == 1) "hh" else "HH"
                else -> if (look.format == 1) "h:mm" else "HH:mm"
            }
            views.setCharSequence(id, "setFormat12Hour", pattern)
            views.setCharSequence(id, "setFormat24Hour", pattern)
        }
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
        manager.updateAppWidget(ids, buildViews(context, FACES.first { it.key == key }))
    }
}
class DigitalWidget : ClockWidget("digital")
class StackWidget : ClockWidget("stack")
class AnalogWidget : ClockWidget("analog")
class ThinWidget : ClockWidget("thin")
class NightWidget : ClockWidget("night")
class DateWidget : ClockWidget("date")
