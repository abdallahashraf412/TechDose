package com.techdoseeg.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.techdoseeg.app.MainActivity
import com.techdoseeg.app.R
import com.techdoseeg.app.data.CustomSurface
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetPrefs
import com.techdoseeg.app.data.WidgetStyle

abstract class BaseClockWidgetProvider : AppWidgetProvider() {

    abstract val style: WidgetStyle

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, style)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId, style, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.deleteForWidget(context, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            style: WidgetStyle,
            optionsOverride: Bundle? = null
        ) {
            val config = WidgetPrefs.loadForWidget(context, appWidgetId, style)
            val views = RemoteViews(context.packageName, style.layoutRes)

            applyTimeFormat(views, config)
            applyResponsiveSizing(appWidgetManager, appWidgetId, views, style, config, optionsOverride)
            views.setViewVisibility(R.id.widget_date, if (config.showDate) View.VISIBLE else View.GONE)

            if (style == WidgetStyle.CUSTOM) {
                applyCustomStyle(context, views, config)
            }

            views.setOnClickPendingIntent(
                android.R.id.background,
                createClickIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun applyTimeFormat(views: RemoteViews, config: WidgetConfig) {
            val time12 = if (config.showSeconds) "h:mm:ss" else "h:mm"
            val time24 = if (config.showSeconds) "HH:mm:ss" else "HH:mm"

            when (config.timeFormat) {
                TimeFormat.SYSTEM -> {
                    views.setCharSequence(R.id.widget_time, "setFormat12Hour", time12)
                    views.setCharSequence(R.id.widget_time, "setFormat24Hour", time24)
                    views.setCharSequence(R.id.widget_ampm, "setFormat12Hour", "a")
                    views.setCharSequence(R.id.widget_ampm, "setFormat24Hour", "")
                    views.setViewVisibility(R.id.widget_ampm, View.VISIBLE)
                }
                TimeFormat.HOUR_12 -> {
                    views.setCharSequence(R.id.widget_time, "setFormat12Hour", time12)
                    views.setCharSequence(R.id.widget_time, "setFormat24Hour", time12)
                    views.setCharSequence(R.id.widget_ampm, "setFormat12Hour", "a")
                    views.setCharSequence(R.id.widget_ampm, "setFormat24Hour", "a")
                    views.setViewVisibility(R.id.widget_ampm, View.VISIBLE)
                }
                TimeFormat.HOUR_24 -> {
                    views.setCharSequence(R.id.widget_time, "setFormat12Hour", time24)
                    views.setCharSequence(R.id.widget_time, "setFormat24Hour", time24)
                    views.setCharSequence(R.id.widget_ampm, "setFormat12Hour", "")
                    views.setCharSequence(R.id.widget_ampm, "setFormat24Hour", "")
                    views.setViewVisibility(R.id.widget_ampm, View.GONE)
                }
            }
        }

        private fun applyResponsiveSizing(
            manager: AppWidgetManager,
            appWidgetId: Int,
            views: RemoteViews,
            style: WidgetStyle,
            config: WidgetConfig,
            optionsOverride: Bundle?
        ) {
            val options = optionsOverride ?: manager.getAppWidgetOptions(appWidgetId)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 96)

            val isNarrow = minWidthDp < 170
            val isShort = minHeightDp < 68
            val isTall = minHeightDp >= 140

            val timeSp = when (style) {
                WidgetStyle.NOTHING -> when {
                    isNarrow || isShort -> if (config.showSeconds) 24f else 30f
                    isTall -> if (config.showSeconds) 40f else 52f
                    else -> if (config.showSeconds) 32f else 44f
                }
                WidgetStyle.CUSTOM -> when {
                    isNarrow || isShort -> if (config.showSeconds) 24f else 32f
                    isTall -> if (config.showSeconds) 40f else 52f
                    else -> if (config.showSeconds) 33f else 44f
                }
                WidgetStyle.IOS -> when {
                    isNarrow || isShort -> if (config.showSeconds) 26f else 34f
                    isTall -> if (config.showSeconds) 46f else 62f
                    else -> if (config.showSeconds) 38f else 54f
                }
                else -> when {
                    isNarrow || isShort -> if (config.showSeconds) 26f else 34f
                    isTall -> if (config.showSeconds) 44f else 60f
                    else -> if (config.showSeconds) 38f else 50f
                }
            }

            val dateSp = when {
                isShort -> 10.5f
                isTall -> 14f
                style == WidgetStyle.NOTHING -> 11f
                else -> 13f
            }

            views.setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_SP, timeSp)
            views.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, dateSp)
        }

        private fun applyCustomStyle(
            context: Context,
            views: RemoteViews,
            config: WidgetConfig
        ) {
            val accentColor = ContextCompat.getColor(context, config.customAccent.colorRes)
            val tagText = config.customTag.trim().ifEmpty {
                context.getString(R.string.custom_tag_default)
            }

            views.setTextViewText(R.id.widget_custom_tag, tagText.uppercase())
            views.setTextColor(R.id.widget_custom_tag, accentColor)
            views.setTextColor(R.id.widget_ampm, accentColor)
            views.setInt(R.id.widget_accent_bar, "setBackgroundColor", accentColor)

            when (config.customSurface) {
                CustomSurface.DARK -> {
                    views.setInt(
                        android.R.id.background,
                        "setBackgroundResource",
                        R.drawable.bg_widget_custom_dark
                    )
                    views.setTextColor(
                        R.id.widget_time,
                        ContextCompat.getColor(context, R.color.custom_text_dark)
                    )
                    views.setTextColor(
                        R.id.widget_date,
                        ContextCompat.getColor(context, R.color.custom_subtext_dark)
                    )
                }
                CustomSurface.LIGHT -> {
                    views.setInt(
                        android.R.id.background,
                        "setBackgroundResource",
                        R.drawable.bg_widget_custom_light
                    )
                    views.setTextColor(
                        R.id.widget_time,
                        ContextCompat.getColor(context, R.color.custom_text_light)
                    )
                    views.setTextColor(
                        R.id.widget_date,
                        ContextCompat.getColor(context, R.color.custom_subtext_light)
                    )
                }
                CustomSurface.CLEAR -> {
                    views.setInt(
                        android.R.id.background,
                        "setBackgroundResource",
                        R.drawable.bg_widget_clear
                    )
                    views.setTextColor(
                        R.id.widget_time,
                        ContextCompat.getColor(context, R.color.ios_text)
                    )
                    views.setTextColor(
                        R.id.widget_date,
                        ContextCompat.getColor(context, R.color.ios_subtext)
                    )
                }
            }
        }

        private fun createClickIntent(context: Context, appWidgetId: Int): PendingIntent {
            val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val launchIntent = if (clockIntent.resolveActivity(context.packageManager) != null) {
                clockIntent
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
