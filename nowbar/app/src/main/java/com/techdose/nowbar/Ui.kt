package com.techdose.nowbar

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/** The app's glass look, in dark and light. */
object Ui {
    const val ACCENT = 0xFF1FA8F0.toInt()

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun dark(c: Context) = prefs(c).getBoolean("dark", true)
    fun setDark(c: Context, on: Boolean) = prefs(c).edit().putBoolean("dark", on).apply()

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun text(c: Context) = if (dark(c)) Color.WHITE else 0xFF111522.toInt()
    fun faded(c: Context) = if (dark(c)) 0xB3FFFFFF.toInt() else 0xA6111522.toInt()

    /** Glass colours of the floating bar. */
    fun barColors(c: Context, blur: Boolean): IntArray = when {
        dark(c) && blur -> intArrayOf(0x55FFFFFF, 0x22FFFFFF, 0x33000000)
        dark(c) -> intArrayOf(0x73FFFFFF, 0x59404048, 0x66202026)
        blur -> intArrayOf(0xB3FFFFFF.toInt(), 0x80FFFFFF.toInt(), 0x99FFFFFF.toInt())
        else -> intArrayOf(0xF2FFFFFF.toInt(), 0xD9EEF2F8.toInt(), 0xE6FFFFFF.toInt())
    }

    // Call before super.onCreate.
    fun theme(a: Activity) {
        a.setTheme(
            if (dark(a)) android.R.style.Theme_DeviceDefault_NoActionBar
            else android.R.style.Theme_DeviceDefault_Light_NoActionBar
        )
    }

    /** Paints the system bars and returns the colourful backdrop the glass sits on. */
    fun backdrop(a: Activity): Drawable {
        val dark = dark(a)
        val base = if (dark) 0xFF0B0E17.toInt() else 0xFFE9EEF7.toInt()
        a.window.statusBarColor = base
        a.window.navigationBarColor = base
        var flags = 0
        if (!dark) {
            flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 27) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        a.window.decorView.systemUiVisibility = flags
        val alpha = if (dark) 0x66000000 else 0x55000000
        return Blobs(base, intArrayOf(alpha or 0x1FA8F0, alpha or 0x7C4DFF, alpha or 0x14C8B4))
    }

    private class Blobs(val base: Int, val colors: IntArray) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val spots = listOf(0.9f to 0.08f, 0.05f to 0.45f, 0.85f to 0.9f)
        override fun draw(canvas: Canvas) {
            canvas.drawColor(base)
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            spots.forEachIndexed { i, (x, y) ->
                paint.shader = RadialGradient(x * w, y * h, w * 0.75f, colors[i], colors[i] and 0x00FFFFFF, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(filter: ColorFilter?) {}
        override fun getOpacity() = PixelFormat.OPAQUE
    }

    /** Translucent panel with a bright rim; ripples when pressed. */
    fun glass(c: Context, radius: Int = 26, tint: Int? = null): Drawable {
        val dark = dark(c)
        val colors = when {
            tint != null -> intArrayOf(tint, (tint and 0x00FFFFFF) or 0xB3000000.toInt())
            dark -> intArrayOf(0x33FFFFFF, 0x14FFFFFF, 0x1FFFFFFF)
            else -> intArrayOf(0xE6FFFFFF.toInt(), 0x8CFFFFFF.toInt(), 0xB3FFFFFF.toInt())
        }
        val shape = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = dp(c, radius).toFloat()
            setStroke(dp(c, 1), if (dark) 0x4DFFFFFF else 0xFFFFFFFF.toInt())
        }
        return RippleDrawable(ColorStateList.valueOf(0x331FA8F0), shape, null)
    }

    private fun font(c: Context, v: TextView, weight: Int) {
        v.typeface = c.resources.getFont(R.font.alexandria)
        v.fontVariationSettings = "'wght' $weight"
    }

    fun label(c: Context, value: String, size: Float = 15f, weight: Int = 400, color: Int = text(c)) =
        TextView(c).apply {
            text = value
            textSize = size
            setTextColor(color)
            font(c, this, weight)
        }

    fun card(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12))
        background = glass(c)
    }

    fun button(c: Context, value: String, accent: Boolean = false, action: () -> Unit) =
        label(c, value, 14f, 600, if (accent) Color.WHITE else text(c)).apply {
            gravity = Gravity.CENTER
            minHeight = dp(c, 46)
            setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8))
            background = glass(c, 23, if (accent) ACCENT else null)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    fun tint(c: Context, button: CompoundButton) {
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        if (button is Switch) {
            button.thumbTintList = ColorStateList(states, intArrayOf(ACCENT, if (dark(c)) 0xFFBFC5D2.toInt() else Color.WHITE))
            button.trackTintList = ColorStateList(states, intArrayOf(ACCENT, faded(c)))
        } else {
            button.buttonTintList = ColorStateList(states, intArrayOf(ACCENT, faded(c)))
        }
    }

    fun switch(c: Context, value: String, size: Float = 15f) = Switch(c).apply {
        text = value
        textSize = size
        setTextColor(text(c))
        font(c, this, 400)
        minHeight = dp(c, 46)
        showText = false
        tint(c, this)
    }

    /** Full width, with a gap above. */
    fun spaced(c: Context, top: Int = 12) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(c, top) }
}
