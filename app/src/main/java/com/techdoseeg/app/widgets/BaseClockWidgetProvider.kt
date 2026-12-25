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
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.techdoseeg.app.MainActivity
import com.techdoseeg.app.R
import com.techdoseeg.app.data.CardSurface
import com.techdoseeg.app.data.TapAction
import com.techdoseeg.app.data.TimeFormat
import com.techdoseeg.app.data.WidgetAlign
import com.techdoseeg.app.data.WidgetConfig
import com.techdoseeg.app.data.WidgetFont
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
            val rootViews = RemoteViews(context.packageName, style.layoutRes)

            // Resolve surface & colors
            val useShadow = config.surface == CardSurface.GLASS ||
                config.surface == CardSurface.CLEAR ||
                (config.surface == CardSurface.DEFAULT && style == WidgetStyle.IOS)

            val resolvedColors = resolveColors(context, style, config)
            applySurfaceBackground(rootViews, style, config.surface)

            // Apply Fit padding & Alignment gravity
            val padH = dpToPx(context, config.fit.padHDp)
            val padV = dpToPx(context, config.fit.padVDp)
            rootViews.setViewPadding(R.id.widget_content, padH, padV, padH, padV)

            val gravity = when (config.align) {
                WidgetAlign.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
                WidgetAlign.CENTER -> Gravity.CENTER
                WidgetAlign.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
            }
            rootViews.setInt(R.id.widget_content, "setGravity", gravity)

            // Compute responsive typography scaled by user's Fit choice
            val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220)
            val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 96)
            val baseTimeSp = computeBaseTimeSp(style, config, minWidthDp, minHeightDp)
            val finalTimeSp = (baseTimeSp * config.fit.scale).coerceIn(18f, 84f)
            val finalDateSp = (12.5f * (0.85f + (config.fit.scale - 0.8f) * 0.45f)).coerceIn(9.5f, 18f)
            val finalAmPmSp = (12.5f * (0.85f + (config.fit.scale - 0.8f) * 0.45f)).coerceIn(9.5f, 18f)

            // Build nested font part RemoteViews and swap into widget_time_slot
            val resolvedFont = config.font.resolveFor(style)
            val partLayout = if (useShadow) resolvedFont.shadowPartLayoutRes else resolvedFont.partLayoutRes
            val timeViews = RemoteViews(context.packageName, partLayout)

            applyTimeFormat(timeViews, config)
            timeViews.setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_SP, finalTimeSp)
            timeViews.setTextViewTextSize(R.id.widget_ampm, TypedValue.COMPLEX_UNIT_SP, finalAmPmSp)
            timeViews.setTextColor(R.id.widget_time, resolvedColors.primaryText)
            timeViews.setTextColor(R.id.widget_ampm, resolvedColors.accent)

            rootViews.removeAllViews(R.id.widget_time_slot)
            rootViews.addView(R.id.widget_time_slot, timeViews)

            // Date visibility, color & size
            rootViews.setViewVisibility(R.id.widget_date, if (config.showDate) View.VISIBLE else View.GONE)
            rootViews.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, finalDateSp)
            rootViews.setTextColor(R.id.widget_date, resolvedColors.secondaryText)

            // Custom widget signature tag & accent bar
            if (style == WidgetStyle.CUSTOM) {
                val accentColor = ContextCompat.getColor(context, config.customAccent.colorRes)
                val tagText = config.customTag.trim().ifEmpty {
                    context.getString(R.string.custom_tag_default)
                }
                rootViews.setTextViewText(R.id.widget_custom_tag, tagText.uppercase())
                rootViews.setTextColor(R.id.widget_custom_tag, accentColor)
                rootViews.setInt(R.id.widget_accent_bar, "setBackgroundColor", accentColor)
            } else if (style == WidgetStyle.NOTHING) {
                val badgeColor = ContextCompat.getColor(context, config.customAccent.colorRes)
                rootViews.setTextColor(R.id.widget_nothing_badge, badgeColor)
            }

            // Interactive tap action (user-chosen app / Clock / Tech Dose / Off)
            val clickIntent = createClickIntent(context, appWidgetId, config)
            if (clickIntent != null) {
                rootViews.setOnClickPendingIntent(android.R.id.background, clickIntent)
                rootViews.setOnClickPendingIntent(R.id.widget_content, clickIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, rootViews)
        }

        private data class ResolvedColors(
            val primaryText: Int,
            val secondaryText: Int,
            val accent: Int
        )

        private fun resolveColors(
            context: Context,
            style: WidgetStyle,
            config: WidgetConfig
        ): ResolvedColors {
            val userAccent = ContextCompat.getColor(context, config.customAccent.colorRes)
            return when (config.surface) {
                CardSurface.DARK -> ResolvedColors(
                    primaryText = ContextCompat.getColor(context, R.color.custom_text_dark),
                    secondaryText = ContextCompat.getColor(context, R.color.custom_subtext_dark),
                    accent = userAccent
                )
                CardSurface.LIGHT -> ResolvedColors(
                    primaryText = ContextCompat.getColor(context, R.color.custom_text_light),
                    secondaryText = ContextCompat.getColor(context, R.color.custom_subtext_light),
                    accent = if (style == WidgetStyle.CUSTOM || style == WidgetStyle.NOTHING) userAccent
                    else ContextCompat.getColor(context, R.color.simple_accent)
                )
                CardSurface.GLASS, CardSurface.CLEAR -> ResolvedColors(
                    primaryText = ContextCompat.getColor(context, R.color.ios_text),
                    secondaryText = ContextCompat.getColor(context, R.color.ios_subtext),
                    accent = if (style == WidgetStyle.CUSTOM || style == WidgetStyle.NOTHING) userAccent
                    else ContextCompat.getColor(context, R.color.ios_subtext)
                )
                CardSurface.DEFAULT -> when (style) {
                    WidgetStyle.SIMPLE -> ResolvedColors(
                        primaryText = ContextCompat.getColor(context, R.color.simple_text),
                        secondaryText = ContextCompat.getColor(context, R.color.simple_subtext),
                        accent = ContextCompat.getColor(context, R.color.simple_accent)
                    )
                    WidgetStyle.NOTHING -> ResolvedColors(
                        primaryText = ContextCompat.getColor(context, R.color.nothing_text),
                        secondaryText = ContextCompat.getColor(context, R.color.nothing_subtext),
                        accent = userAccent
                    )
                    WidgetStyle.MATERIAL_YOU -> ResolvedColors(
                        primaryText = ContextCompat.getColor(context, R.color.material_text),
                        secondaryText = ContextCompat.getColor(context, R.color.material_text),
                        accent = ContextCompat.getColor(context, R.color.material_accent)
                    )
                    WidgetStyle.IOS -> ResolvedColors(
                        primaryText = ContextCompat.getColor(context, R.color.ios_text),
                        secondaryText = ContextCompat.getColor(context, R.color.ios_subtext),
                        accent = ContextCompat.getColor(context, R.color.ios_subtext)
                    )
                    WidgetStyle.CUSTOM -> ResolvedColors(
                        primaryText = ContextCompat.getColor(context, R.color.custom_text_dark),
                        secondaryText = ContextCompat.getColor(context, R.color.custom_subtext_dark),
                        accent = userAccent
                    )
                }
            }
        }

        private fun applySurfaceBackground(
            views: RemoteViews,
            style: WidgetStyle,
            surface: CardSurface
        ) {
            val bgRes = when (surface) {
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
            views.setInt(android.R.id.background, "setBackgroundResource", bgRes)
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

        private fun computeBaseTimeSp(
            style: WidgetStyle,
            config: WidgetConfig,
            minWidthDp: Int,
            minHeightDp: Int
        ): Float {
            val isNarrow = minWidthDp < 170
            val isShort = minHeightDp < 68
            val isTall = minHeightDp >= 140
            val font = config.font.resolveFor(style)
            val monoAdjust = if (font == WidgetFont.MONO) -6f else 0f

            val base = when {
                isNarrow || isShort -> if (config.showSeconds) 24f else 33f
                isTall -> if (config.showSeconds) 42f else 56f
                else -> if (config.showSeconds) 34f else 48f
            }
            return (base + monoAdjust).coerceAtLeast(20f)
        }

        private fun createClickIntent(
            context: Context,
            appWidgetId: Int,
            config: WidgetConfig
        ): PendingIntent? {
            if (config.tapAction == TapAction.NONE) return null

            val launchIntent: Intent = when (config.tapAction) {
                TapAction.TECH_DOSE -> Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                TapAction.CUSTOM_APP -> {
                    val pkg = config.tapPackage
                    val custom = if (pkg.isNotBlank()) {
                        context.packageManager.getLaunchIntentForPackage(pkg)
                    } else null
                    custom?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                        ?: fallbackClockIntent(context)
                }
                TapAction.CLOCK -> fallbackClockIntent(context)
                TapAction.NONE -> return null
            }

            return PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun fallbackClockIntent(context: Context): Intent {
            val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return if (clockIntent.resolveActivity(context.packageManager) != null) {
                clockIntent
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
        }

        private fun dpToPx(context: Context, dp: Int): Int =
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp.toFloat(),
                context.resources.displayMetrics
            ).toInt()
    }
}
