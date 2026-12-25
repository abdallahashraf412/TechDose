package com.techdoseeg.app.ui

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.techdoseeg.app.R
import com.techdoseeg.app.data.CustomSurface
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetStyle

object WidgetPreviewHelper {

    fun bindPreview(
        context: Context,
        stage: FrameLayout,
        style: WidgetStyle,
        config: WidgetConfig,
        compact: Boolean = false
    ) {
        stage.removeAllViews()
        val widgetView = LayoutInflater.from(context).inflate(style.layoutRes, stage, false)

        val heightDp = if (compact) 104 else 120
        val heightPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            heightDp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            heightPx,
            Gravity.CENTER
        )
        widgetView.layoutParams = params

        val timeClock = widgetView.findViewById<TextClock>(R.id.widget_time)
        val ampmClock = widgetView.findViewById<TextClock>(R.id.widget_ampm)
        val dateClock = widgetView.findViewById<TextClock>(R.id.widget_date)

        val time12 = if (config.showSeconds) "h:mm:ss" else "h:mm"
        val time24 = if (config.showSeconds) "HH:mm:ss" else "HH:mm"

        when (config.timeFormat) {
            TimeFormat.SYSTEM -> {
                timeClock.format12Hour = time12
                timeClock.format24Hour = time24
                ampmClock.format12Hour = "a"
                ampmClock.format24Hour = ""
                ampmClock.visibility = View.VISIBLE
            }
            TimeFormat.HOUR_12 -> {
                timeClock.format12Hour = time12
                timeClock.format24Hour = time12
                ampmClock.format12Hour = "a"
                ampmClock.format24Hour = "a"
                ampmClock.visibility = View.VISIBLE
            }
            TimeFormat.HOUR_24 -> {
                timeClock.format12Hour = time24
                timeClock.format24Hour = time24
                ampmClock.format12Hour = ""
                ampmClock.format24Hour = ""
                ampmClock.visibility = View.GONE
            }
        }

        val timeSp = when (style) {
            WidgetStyle.NOTHING -> if (config.showSeconds) 30f else if (compact) 38f else 42f
            WidgetStyle.CUSTOM -> if (config.showSeconds) 30f else if (compact) 38f else 42f
            WidgetStyle.IOS -> if (config.showSeconds) 36f else if (compact) 46f else 50f
            else -> if (config.showSeconds) 34f else if (compact) 44f else 48f
        }
        timeClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, timeSp)
        dateClock.visibility = if (config.showDate) View.VISIBLE else View.GONE

        if (style == WidgetStyle.CUSTOM) {
            val accentColor = ContextCompat.getColor(context, config.customAccent.colorRes)
            val tagView = widgetView.findViewById<TextView>(R.id.widget_custom_tag)
            val barView = widgetView.findViewById<TextView>(R.id.widget_accent_bar)
            val tagText = config.customTag.trim().ifEmpty {
                context.getString(R.string.custom_tag_default)
            }
            tagView.text = tagText.uppercase()
            tagView.setTextColor(accentColor)
            ampmClock.setTextColor(accentColor)
            barView.setBackgroundColor(accentColor)

            when (config.customSurface) {
                CustomSurface.DARK -> {
                    widgetView.setBackgroundResource(R.drawable.bg_widget_custom_dark)
                    timeClock.setTextColor(ContextCompat.getColor(context, R.color.custom_text_dark))
                    dateClock.setTextColor(ContextCompat.getColor(context, R.color.custom_subtext_dark))
                }
                CustomSurface.LIGHT -> {
                    widgetView.setBackgroundResource(R.drawable.bg_widget_custom_light)
                    timeClock.setTextColor(ContextCompat.getColor(context, R.color.custom_text_light))
                    dateClock.setTextColor(ContextCompat.getColor(context, R.color.custom_subtext_light))
                }
                CustomSurface.CLEAR -> {
                    widgetView.setBackgroundResource(R.drawable.bg_widget_clear)
                    timeClock.setTextColor(ContextCompat.getColor(context, R.color.ios_text))
                    dateClock.setTextColor(ContextCompat.getColor(context, R.color.ios_subtext))
                }
            }
        }

        stage.addView(widgetView)
    }
}
