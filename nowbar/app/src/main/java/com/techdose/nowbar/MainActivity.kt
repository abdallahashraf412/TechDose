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
            text = "TD Now Bar\n\nبيظهر على شاشة القفل بس\nضغطة: تفتح التطبيق\nضغطة طويلة: الأزرار\nسحب يمين أو شمال: الصفحة اللي بعدها\nسحب لتحت: إخفاء\n"
            textSize = 18f
            gravity = Gravity.CENTER
        })
        fun button(label: String, action: () -> Unit) = box.addView(Button(this).apply {
            text = label
            setOnClickListener { action() }
        })
        button("١. السماح بالإعدادات المقيدة (أندرويد ١٣+)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
        button("٢. تشغيل الشريط (إمكانية الوصول)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        button("٣. الوصول للإشعارات والموسيقى") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        val settings = getSharedPreferences("settings", MODE_PRIVATE)
        box.addView(CheckBox(this).apply {
            text = "إظهار محتوى الإشعارات على شاشة القفل"
            isChecked = settings.getBoolean("content", true)
            setOnCheckedChangeListener { _, on -> settings.edit().putBoolean("content", on).apply() }
        })
        box.addView(TextView(this).apply {
            text = "\nمكان الشريط (يمين = أعلى)"
            gravity = Gravity.CENTER
        })
        box.addView(SeekBar(this).apply {
            max = 100
            progress = settings.getInt("bottom", 45)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    settings.edit().putInt("bottom", value).apply()
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        setContentView(box)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
