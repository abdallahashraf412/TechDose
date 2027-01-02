package com.techdoseeg.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The widgets a TextClock cannot express are painted into a bitmap. */
fun drawFace(context: Context, face: Face, look: Look): Bitmap {
    val wide = face.key == "forecast" || face.key == "details" || face.key == "month" || face.key == "week"
    val w = if (wide) 640 else 400
    val h = if (face.key == "month") 480 else if (wide) 300 else 400
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val arabic = context.getSharedPreferences("app", Context.MODE_PRIVATE).getBoolean("arabic", true)
    val locale = if (arabic) Locale("ar", "EG") else Locale.ENGLISH
    val accent = COLORS[look.color]
    val scale = floatArrayOf(0.8f, 0.9f, 1f, 1.07f, 1.14f)[look.size]
    val font = context.resources.getFont(R.font.alexandria)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }

    fun text(s: String, x: Float, y: Float, size: Float, color: Int = TEXT, weight: Int = 400) {
        paint.fontVariationSettings = "'wght' $weight"
        paint.textSize = size * scale
        paint.color = color
        paint.style = Paint.Style.FILL
        canvas.drawText(s, x, y, paint)
    }

    val now = Calendar.getInstance()
    when (face.key) {
        "month" -> {
            text(SimpleDateFormat("MMMM yyyy", locale).format(now.time), w / 2f, 52f, 36f, accent, 700)
            val first = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            // weeks start on Saturday; Arabic reads right to left
            val offset = first.get(Calendar.DAY_OF_WEEK) % 7
            val cell = w / 7f
            fun x(col: Int) = if (arabic) w - cell * col - cell / 2 else cell * col + cell / 2
            val days = if (arabic) listOf("س", "ح", "ن", "ث", "ر", "خ", "ج") else listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr")
            days.forEachIndexed { i, d -> text(d, x(i), 108f, 24f, MUTED) }
            for (day in 1..first.getActualMaximum(Calendar.DAY_OF_MONTH)) {
                val slot = offset + day - 1
                val y = 164f + (slot / 7) * 60f
                val today = day == now.get(Calendar.DAY_OF_MONTH)
                if (today) {
                    paint.color = accent
                    canvas.drawCircle(x(slot % 7), y - 10f, 28f, paint)
                }
                text(String.format(locale, "%d", day), x(slot % 7), y, 28f, if (today) ON_ACCENT else TEXT, if (today) 700 else 400)
            }
        }
        "year" -> {
            val day = now.get(Calendar.DAY_OF_YEAR)
            val total = now.getActualMaximum(Calendar.DAY_OF_YEAR)
            val ring = RectF(40f, 40f, 360f, 360f)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 28f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = 0xFF343946.toInt()
            canvas.drawOval(ring, paint)
            paint.color = accent
            canvas.drawArc(ring, -90f, 360f * day / total, false, paint)
            text(String.format(locale, "%d%%", day * 100 / total), 200f, 200f, 76f, TEXT, 700)
            text(SimpleDateFormat("yyyy", locale).format(now.time), 200f, 252f, 30f, MUTED)
            text(if (arabic) "فاضل ${total - day} يوم" else "${total - day} days left", 200f, 296f, 26f, MUTED)
        }
        "week" -> {
            text(SimpleDateFormat("MMMM yyyy", locale).format(now.time), w / 2f, 80f, 36f, accent, 700)
            val day = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -(get(Calendar.DAY_OF_WEEK) % 7)) }
            for (i in 0..6) {
                val x = (if (arabic) 6 - i else i) * (w / 7f) + w / 14f
                val today = day.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
                if (today) {
                    paint.color = accent
                    canvas.drawRoundRect(x - 38f, 120f, x + 38f, 262f, 38f, 38f, paint)
                }
                text(SimpleDateFormat("EEEEE", locale).format(day.time), x, 166f, 26f, if (today) ON_ACCENT else MUTED)
                text(String.format(locale, "%d", day.get(Calendar.DAY_OF_MONTH)), x, 230f, 34f, if (today) ON_ACCENT else TEXT, 700)
                day.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        "monthbar", "battery", "storage" -> {
            val percent: Int
            val caption: String
            when (face.key) {
                "monthbar" -> {
                    percent = now.get(Calendar.DAY_OF_MONTH) * 100 / now.getActualMaximum(Calendar.DAY_OF_MONTH)
                    caption = SimpleDateFormat("MMMM", locale).format(now.time)
                }
                "battery" -> {
                    percent = context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    caption = if (arabic) "البطارية" else "Battery"
                }
                else -> {
                    val disk = StatFs(Environment.getDataDirectory().path)
                    percent = (100 - disk.availableBytes * 100 / disk.totalBytes).toInt()
                    val free = disk.availableBytes / 1_000_000_000
                    caption = if (arabic) "فاضي $free جيجا" else "$free GB free"
                }
            }
            val ring = RectF(60f, 30f, 340f, 310f)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 30f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = 0xFF343946.toInt()
            canvas.drawOval(ring, paint)
            paint.color = accent
            canvas.drawArc(ring, -90f, 3.6f * percent, false, paint)
            text("$percent%", 200f, 196f, 72f, TEXT, 700)
            text(caption, 200f, 372f, 34f, MUTED)
        }
        else -> {
            val data = Weather.read(context)
            val city = CITIES[Weather.city(context)].let { if (arabic) it.ar else it.en }
            if (data == null) {
                text(city, w / 2f, h / 2f - 16f, 38f, accent, 700)
                text(if (arabic) "افتح التطبيق لتحميل الطقس" else "Open the app to load weather", w / 2f, h / 2f + 38f, 24f, MUTED)
            } else when (face.key) {
                "now" -> {
                    text(city, 200f, 80f, 34f, MUTED)
                    text("${data.temp}°", 210f, 230f, 140f, TEXT, 700)
                    text(describe(data.symbol, arabic), 200f, 310f, 38f, accent, 600)
                }
                "forecast" -> {
                    text(city, w / 2f, 48f, 30f, MUTED)
                    data.days.take(3).forEachIndexed { i, d ->
                        val x = (if (arabic) 2 - i else i) * (w / 3f) + w / 6f
                        text(SimpleDateFormat("EEEE", locale).format(d.date), x, 112f, 30f, accent, 600)
                        text("${d.max}°", x, 190f, 62f, TEXT, 700)
                        text("${d.min}°", x, 236f, 30f, MUTED)
                        text(describe(d.symbol, arabic), x, 280f, 24f, MUTED)
                    }
                }
                else -> {
                    text("$city · ${describe(data.symbol, arabic)}", w / 2f, 52f, 30f, MUTED)
                    text("${data.temp}°", w / 2f, 170f, 104f, TEXT, 700)
                    val items = listOf(
                        (if (arabic) "الرطوبة" else "Humidity") to "${data.humidity}%",
                        (if (arabic) "الرياح" else "Wind") to "${data.wind} km/h",
                        (if (arabic) "الضغط" else "Pressure") to "${data.pressure} hPa"
                    )
                    items.forEachIndexed { i, (label, value) ->
                        val x = (if (arabic) 2 - i else i) * (w / 3f) + w / 6f
                        text(value, x, 238f, 32f, accent, 600)
                        text(label, x, 278f, 22f, MUTED)
                    }
                }
            }
        }
    }
    return bitmap
}
