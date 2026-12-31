package com.techdose.nowbar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar

class MainActivity : Activity() {
    private fun tr(ar: String, en: String) = Lang.tr(this, ar, en)
    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        Ui.theme(this)
        super.onCreate(savedInstanceState)
        val settings = getSharedPreferences("settings", MODE_PRIVATE)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = Lang.direction(this@MainActivity)
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        fun section(title: String?, fill: LinearLayout.() -> Unit) {
            if (title != null) {
                page.addView(Ui.label(this, title, 13f, 600, Ui.ACCENT).apply {
                    setPadding(dp(10), dp(20), dp(10), 0)
                })
            }
            page.addView(Ui.card(this).apply(fill), Ui.spaced(this, 8))
        }

        section(null) {
            gravity = Gravity.CENTER_HORIZONTAL
            addView(ImageView(context).apply { setImageResource(R.mipmap.ic_launcher) }, LinearLayout.LayoutParams(dp(84), dp(84)))
            addView(Ui.label(context, "TD Now Bar", 24f, 700).apply { gravity = Gravity.CENTER }, Ui.spaced(context, 8))
            addView(Ui.label(
                context,
                tr(
                    "بيظهر على شاشة القفل بس\nضغطة: تفتح التطبيق · ضغطة طويلة: الأزرار\nسحب يمين أو شمال: الصفحة · سحب لتحت: إخفاء",
                    "Shows on the lock screen only\nTap: open app · Long press: controls\nSwipe sideways: page · Swipe down: hide"
                ), 12f, 400, Ui.faded(context)
            ).apply { gravity = Gravity.CENTER }, Ui.spaced(context, 4))
        }

        section(tr("المظهر", "Appearance")) {
            addView(Ui.switch(context, tr("الوضع الداكن", "Dark mode")).apply {
                isChecked = Ui.dark(context)
                setOnCheckedChangeListener { _, on ->
                    Ui.setDark(context, on)
                    recreate()
                }
            })
            // The button names the language it switches to.
            addView(Ui.button(context, tr("English", "العربية")) {
                Lang.toggle(context)
                recreate()
            }, Ui.spaced(context, 6))
        }

        section(tr("التفعيل", "Setup")) {
            fun step(value: String, action: String) = addView(Ui.button(context, value) {
                val intent = Intent(action)
                if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }, Ui.spaced(context, 6))
            step(tr("١. السماح بالإعدادات المقيدة", "1. Allow restricted settings"), Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            step(tr("٢. تشغيل الشريط (إمكانية الوصول)", "2. Turn on the bar (Accessibility)"), Settings.ACTION_ACCESSIBILITY_SETTINGS)
            step(tr("٣. الوصول للإشعارات والموسيقى", "3. Notification and music access"), Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }

        section(tr("الإشعارات", "Notifications")) {
            addView(Ui.button(context, tr("اختيار التطبيقات", "Choose apps"), true) {
                startActivity(Intent(context, AppsActivity::class.java))
            }, Ui.spaced(context, 4))
            addView(Ui.switch(context, tr("إظهار المحتوى على شاشة القفل", "Show content on lock screen"), 14f).apply {
                isChecked = settings.getBoolean("content", true)
                setOnCheckedChangeListener { _, on -> settings.edit().putBoolean("content", on).apply() }
            }, Ui.spaced(context, 8))
        }

        // Every slider shows 0 at its default, in the middle: right adds, left subtracts.
        fun LinearLayout.slider(name: String, key: String, def: Int, range: Int) {
            val caption = Ui.label(context, name, 14f, 600)
            val seek = SeekBar(context).apply {
                max = range * 2
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                thumbTintList = android.content.res.ColorStateList.valueOf(Ui.ACCENT)
                progressTintList = thumbTintList
            }
            fun show(offset: Int) {
                val number = if (offset > 0) "+$offset" else "$offset"
                caption.text = "$name: \u2066$number\u2069"
            }
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    show(value - range)
                    if (fromUser) settings.edit().putInt(key, def + value - range).apply()
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
            val start = (settings.getInt(key, def) - def).coerceIn(-range, range)
            seek.progress = start + range
            show(start)
            val reset = Ui.button(context, tr("افتراضي", "Default")) {
                settings.edit().remove(key).apply()
                seek.progress = range
            }
            val row = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                addView(seek, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(reset)
            }
            addView(caption, Ui.spaced(context, 8))
            addView(row, Ui.spaced(context, 2))
        }

        section(tr("شكل الشريط", "Bar layout")) {
            slider(tr("المكان", "Position"), "bottom", 45, 45)
            slider(tr("العرض", "Width"), "width", 40, 30)
            slider(tr("الطول", "Height"), "height", 17, 10)
        }

        setContentView(ScrollView(this).apply {
            background = Ui.backdrop(this@MainActivity)
            isFillViewport = true
            addView(page)
        })
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
