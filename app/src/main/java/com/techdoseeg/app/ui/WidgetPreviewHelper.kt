package com.techdoseeg.app.ui

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.techdoseeg.app.R
import com.techdoseeg.app.data.CardSurface
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetAlign
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetFont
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
        val inflater = LayoutInflater.from(context)
        val widgetView = inflater.inflate(style.layoutRes, stage, false)

        val heightDp = if (compact) 110 else 132
        val heightPx = dpToPx(context, heightDp)
        widgetView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            heightPx,
            Gravity.CENTER
        )

        // Apply surface background
        val bgRes = when (config.surface) {
            CardSurface.DARK -> R.drawable.bg_widget_custom_dark
            CardSurface.LIGHT -> R.drawable.bg_widget_custom_light
            CardSurface.GLASS -> R.drawable.bg_widget_ios
            CardSurface.CLEAR -> R.drawable.bg_widget_clear
            CardSurface.DEFAULT -> when (style) {
                WidgetStyle.SIMPLE -> R.drawable.bg_widget_simple
                WidgetStyle.NOTHING -> R.drawable.bg_widget_nothing
                WidgetStyle.MATERIAL_YOU -> R.drawable.bg_widget_material
                WidgetStyle.IOS -> R.drawable.bg_widget_ios
                WidgetStyle.CUSTOM -> R.drawable.bg_widget_custom_dark
            }
        }
        widgetView.setBackgroundResource(bgRes)

        // Apply manual Fit padding & Alignment gravity
        val content = widgetView.findViewById<LinearLayout>(R.id.widget_content)
        val padH = dpToPx(context, config.paddingDp)
        val padV = dpToPx(context, (config.paddingDp * 0.65f).toInt())
        content.setPadding(padH, padV, padH, padV)
        content.gravity = when (config.align) {
            WidgetAlign.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
            WidgetAlign.CENTER -> Gravity.CENTER
            WidgetAlign.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
        }

        // Swap font part view into widget_time_slot
        val timeSlot = widgetView.findViewById<LinearLayout>(R.id.widget_time_slot)
        timeSlot.removeAllViews()
        val useShadow = config.surface == CardSurface.GLASS ||
            config.surface == CardSurface.CLEAR ||
            (config.surface == CardSurface.DEFAULT && style == WidgetStyle.IOS)
        val resolvedFont = config.font.resolveFor(style)
        val partLayout = if (useShadow) resolvedFont.shadowPartLayoutRes else resolvedFont.partLayoutRes
        val timePart = inflater.inflate(partLayout, timeSlot, false)
        timeSlot.addView(timePart)

        val timeClock = timePart.findViewById<TextClock>(R.id.widget_time)
        val ampmClock = timePart.findViewById<TextClock>(R.id.widget_ampm)
        val dateClock = widgetView.findViewById<TextClock>(R.id.widget_date)

        // Resolve colors
        val userAccent = ContextCompat.getColor(context, config.customAccent.colorRes)
        val (primary, secondary, accent) = when (config.surface) {
            CardSurface.DARK -> Triple(
                ContextCompat.getColor(context, R.color.custom_text_dark),
                ContextCompat.getColor(context, R.color.custom_subtext_dark),
                userAccent
            )
            CardSurface.LIGHT -> Triple(
                ContextCompat.getColor(context, R.color.custom_text_light),
                ContextCompat.getColor(context, R.color.custom_subtext_light),
                if (style == WidgetStyle.CUSTOM || style == WidgetStyle.NOTHING) userAccent
                else ContextCompat.getColor(context, R.color.simple_accent)
            )
            CardSurface.GLASS, CardSurface.CLEAR -> Triple(
                ContextCompat.getColor(context, R.color.ios_text),
                ContextCompat.getColor(context, R.color.ios_subtext),
                if (style == WidgetStyle.CUSTOM || style == WidgetStyle.NOTHING) userAccent
                else ContextCompat.getColor(context, R.color.ios_subtext)
            )
            CardSurface.DEFAULT -> when (style) {
                WidgetStyle.SIMPLE -> Triple(
                    ContextCompat.getColor(context, R.color.simple_text),
                    ContextCompat.getColor(context, R.color.simple_subtext),
                    ContextCompat.getColor(context, R.color.simple_accent)
                )
                WidgetStyle.NOTHING -> Triple(
                    ContextCompat.getColor(context, R.color.nothing_text),
                    ContextCompat.getColor(context, R.color.nothing_subtext),
                    userAccent
                )
                WidgetStyle.MATERIAL_YOU -> Triple(
                    ContextCompat.getColor(context, R.color.material_text),
                    ContextCompat.getColor(context, R.color.material_text),
                    ContextCompat.getColor(context, R.color.material_accent)
                )
                WidgetStyle.IOS -> Triple(
                    ContextCompat.getColor(context, R.color.ios_text),
                    ContextCompat.getColor(context, R.color.ios_subtext),
                    ContextCompat.getColor(context, R.color.ios_subtext)
                )
                WidgetStyle.CUSTOM -> Triple(
                    ContextCompat.getColor(context, R.color.custom_text_dark),
                    ContextCompat.getColor(context, R.color.custom_subtext_dark),
                    userAccent
                )
            }
        }

        timeClock.setTextColor(primary)
        ampmClock.setTextColor(accent)
        dateClock.setTextColor(secondary)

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

        val previewScale = if (compact) 0.88f else 1.0f
        val secFactor = if (config.showSeconds) 0.74f else 1.0f
        val finalTimeSp = (config.clockSizeSp * resolvedFont.sizeScale * secFactor * previewScale).coerceIn(16f, 84f)
        val finalDateSp = (config.dateSizeSp * previewScale).coerceIn(8f, 24f)
        val finalAmPmSp = (finalDateSp * 0.96f).coerceIn(8f, 18f)

        timeClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, finalTimeSp)
        ampmClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, finalAmPmSp)
        dateClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, finalDateSp)
        dateClock.visibility = if (config.showDate) View.VISIBLE else View.GONE

        if (style == WidgetStyle.CUSTOM) {
            val tagView = widgetView.findViewById<TextView>(R.id.widget_custom_tag)
            val barView = widgetView.findViewById<TextView>(R.id.widget_accent_bar)
            val tagText = config.customTag.trim().ifEmpty {
                context.getString(R.string.custom_tag_default)
            }
            tagView.text = tagText.uppercase()
            tagView.setTextColor(userAccent)
            barView.setBackgroundColor(userAccent)
        } else if (style == WidgetStyle.NOTHING) {
            widgetView.findViewById<TextView>(R.id.widget_nothing_badge).setTextColor(userAccent)
        }

        stage.addView(widgetView)
    }

    private fun dpToPx(context: Context, dp: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}
