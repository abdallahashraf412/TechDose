package com.techdose.nowbar

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        box.addView(TextView(this).apply {
            text = Lang.tr(this@MainActivity, "TD Now Bar\n\nبيظهر على شاشة القفل بس\nضغطة: تفتح التطبيق\nضغطة طويلة: الأزرار\nسحب يمين أو شمال: الصفحة اللي بعدها\nسحب لتحت: إخفاء\n", "TD Now Bar\n\nShows on the lock screen only\nTap: open the app\nLong press: controls\nSwipe sideways: next page\nSwipe down: hide\n")
            textSize = 18f
            gravity = Gravity.CENTER
        })
        fun button(label: String, action: () -> Unit) = box.addView(Button(this).apply {
            text = label
            setOnClickListener { action() }
        })
        // The button names the language it switches to.
        button(Lang.tr(this, "English", "العربية")) {
            Lang.toggle(this)
            recreate()
        }
        button(Lang.tr(this, "١. السماح بالإعدادات المقيدة (أندرويد ١٣+)", "1. Allow restricted settings (Android 13+)")) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
        button(Lang.tr(this, "٢. تشغيل الشريط (إمكانية الوصول)", "2. Turn on the bar (Accessibility)")) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        button(Lang.tr(this, "٣. الوصول للإشعارات والموسيقى", "3. Notification and music access")) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        button(Lang.tr(this, "اختيار تطبيقات الإشعارات", "Choose notification apps")) { startActivity(Intent(this, AppsActivity::class.java)) }
        val settings = getSharedPreferences("settings", MODE_PRIVATE)
        box.addView(CheckBox(this).apply {
            text = Lang.tr(this@MainActivity, "إظهار محتوى الإشعارات على شاشة القفل", "Show notification content on the lock screen")
            isChecked = settings.getBoolean("content", true)
            setOnCheckedChangeListener { _, on -> settings.edit().putBoolean("content", on).apply() }
        })
        // Every slider shows 0 at its default, in the middle: right adds, left subtracts.
        fun slider(label: String, key: String, def: Int, range: Int) {
            val caption = TextView(this).apply { gravity = Gravity.CENTER }
            val seek = SeekBar(this).apply {
                max = range * 2
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            fun show(offset: Int) {
                val number = if (offset > 0) "+$offset" else "$offset"
                caption.text = "\n$label: \u2066$number\u2069"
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
            val reset = Button(this).apply {
                text = Lang.tr(this@MainActivity, "افتراضي", "Default")
                setOnClickListener {
                    settings.edit().remove(key).apply()
                    seek.progress = range
                }
            }
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                addView(seek, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(reset)
            }
            box.addView(caption)
            box.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        slider(Lang.tr(this, "مكان الشريط", "Position"), "bottom", 45, 45)
        slider(Lang.tr(this, "العرض", "Width"), "width", 40, 30)
        slider(Lang.tr(this, "الطول", "Height"), "height", 17, 10)
        box.layoutDirection = Lang.direction(this)
        setContentView(ScrollView(this).apply { addView(box) })
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
