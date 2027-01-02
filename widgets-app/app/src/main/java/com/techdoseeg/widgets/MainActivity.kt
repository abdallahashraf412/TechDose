package com.techdoseeg.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.VideoView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class MainActivity : Activity() {
    private var screen = 0 // 0 home, 1 clocks, 2 customize, 3 settings
    private var face = 0
    private var arabic = true
    private var accent = 0
    private var shell: FrameLayout? = null
    private val dp by lazy { resources.displayMetrics.density }
    private val prefs by lazy { getSharedPreferences("app", MODE_PRIVATE) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        arabic = prefs.getBoolean("arabic", true)
        accent = COLORS[prefs.getInt("accent", 1)]
        screen = state?.getInt("screen") ?: 0
        face = state?.getInt("face") ?: 0
        render(true)
        loadWeather(false)
        if (state == null) intro()
    }

    /** The launch film, over the first screen; a tap skips it. */
    private fun intro() {
        val cover = FrameLayout(this).apply { setBackgroundColor(0xFF03050A.toInt()); isClickable = true }
        val video = VideoView(this)
        var gone = false
        fun close() {
            if (gone) return
            gone = true
            cover.animate().alpha(0f).setDuration(300).withEndAction { video.stopPlayback(); (cover.parent as? ViewGroup)?.removeView(cover) }.start()
        }
        video.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
        video.setOnCompletionListener { close() }
        video.setOnErrorListener { _, _, _ -> close(); true }
        cover.setOnClickListener { close() }
        video.setVideoURI(Uri.parse("android.resource://$packageName/${R.raw.intro}"))
        cover.addView(video, FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER))
        addContentView(cover, ViewGroup.LayoutParams(MATCH, MATCH))
        video.start()
    }

    private fun loadWeather(force: Boolean) {
        Thread {
            if (Weather.fetch(applicationContext, force)) runOnUiThread {
                FACES.filter { it.weather }.forEach { refresh(this, it) }
                if (!isDestroyed) render(false)
            }
        }.start()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt("screen", screen)
        out.putInt("face", face)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (screen == 0) super.onBackPressed() else go(0)
    }

    private fun t(ar: String, en: String) = if (arabic) ar else en
    private fun px(v: Int) = (v * dp).toInt()
    private fun go(to: Int) { screen = to; render(true) }

    private fun render(animate: Boolean) {
        val body = column().apply { setPadding(px(12), px(16), px(12), px(8)) }
        when (screen) {
            0 -> home(body)
            1 -> clocks(body)
            2 -> customize(body)
            else -> settings(body)
        }
        val root = column().apply {
            setBackgroundColor(BG)
            layoutDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            fitsSystemWindows = true
        }
        root.addView(ScrollView(this).apply { addView(body); isVerticalScrollBarEnabled = false }, LinearLayout.LayoutParams(MATCH, 0, 1f))
        root.addView(nav(), LinearLayout.LayoutParams(MATCH, WRAP).apply { setMargins(px(12), 0, px(12), px(8)) })
        val host = shell ?: FrameLayout(this).also { shell = it; setContentView(it) }
        val old = (host.getChildAt(0) as? ViewGroup)?.getChildAt(0) as? ScrollView
        val scroll = if (animate) 0 else old?.scrollY ?: 0
        host.removeAllViews()
        host.addView(root)
        (root.getChildAt(0) as ScrollView).let { s -> s.post { s.scrollTo(0, scroll) } }
        if (animate) for (i in 0 until body.childCount) body.getChildAt(i).run {
            alpha = 0f; scaleX = 0.88f; scaleY = 0.88f
            animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(i * 70L).setDuration(450).setInterpolator(OvershootInterpolator()).start()
        }
    }

    // ---- pieces
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; clipChildren = false; clipToPadding = false }

    private fun text(s: String, size: Int = 14, color: Int = TEXT, weight: Int = 400) = TextView(this).apply {
        text = s
        textSize = size.toFloat()
        setTextColor(color)
        typeface = resources.getFont(R.font.alexandria)
        fontVariationSettings = "'wght' $weight"
    }

    private fun card(radius: Int = 30) = column().apply {
        background = Neu(dp, radius.toFloat(), true)
        setPadding(px(22), px(22), px(22), px(22))
    }

    private fun LinearLayout.add(v: View, h: Int = WRAP, top: Int = 0) =
        addView(v, LinearLayout.LayoutParams(MATCH, if (h == WRAP) WRAP else px(h)).apply { topMargin = px(top) })

    private fun button(label: String, primary: Boolean, click: () -> Unit) = text(label, 14, if (primary) ON_ACCENT else TEXT, 600).apply {
        gravity = Gravity.CENTER
        minHeight = px(52)
        background = if (primary) GradientDrawable().apply { setColor(accent); cornerRadius = 26 * dp } else Neu(dp, 24f, true)
        if (!primary) setPadding(px(16), px(8), px(16), px(8))
        isFocusable = true
        setOnClickListener { click() }
    }

    private fun LinearLayout.header(title: String, sub: String) {
        add(text(title, 26, TEXT, 600).apply { setPadding(px(10), 0, px(10), 0) })
        add(text(sub, 12, MUTED).apply { setPadding(px(10), 0, px(10), px(8)) })
    }

    private fun preview(f: Face, height: Int) = FrameLayout(this).apply {
        background = Neu(dp, 24f, false)
        val host = FrameLayout(this@MainActivity)
        val v = buildViews(applicationContext, f).apply(applicationContext, host)
        host.addView(v, FrameLayout.LayoutParams(px(height - 16), px(height - 16), Gravity.CENTER))
        addView(host, FrameLayout.LayoutParams(MATCH, px(height)))
    }

    private fun pin(f: Face) {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported || !manager.requestPinAppWidget(ComponentName(this, f.provider), null, null)) {
            Toast.makeText(this, t("اضغط مطوّل على الشاشة الرئيسية ← الأدوات ← TD Widgets", "Long-press home screen → Widgets → TD Widgets"), Toast.LENGTH_LONG).show()
        }
    }

    // ---- screens
    private fun home(b: LinearLayout) {
        b.header("TD Widgets", t("ويدجتس أندرويد من TechDoseEG", "Android widgets by TechDoseEG"))
        val hero = card(34)
        val time = column().apply { background = Neu(dp, 26f, false); setPadding(px(18), px(16), px(18), px(16)) }
        time.add(TextClock(this).apply { format12Hour = "h:mm"; format24Hour = "HH:mm"; textSize = 48f; setTextColor(TEXT); typeface = resources.getFont(R.font.alexandria); gravity = Gravity.CENTER })
        time.add(TextClock(this).apply { format12Hour = "EEEE، d MMMM"; format24Hour = "EEEE، d MMMM"; textSize = 12f; setTextColor(MUTED); typeface = resources.getFont(R.font.alexandria); gravity = Gravity.CENTER })
        hero.add(time)
        hero.add(button(t("أضف للشاشة الرئيسية", "Add to home screen"), true) { pin(FACES[0]) }, top = 14)
        b.add(hero)
        val pair = row()
        listOf(
            Triple(t("الويدجتس", "Widgets"), t("٢٢ ويدجت", "22 widgets"), 1),
            Triple(t("الإعدادات", "Settings"), t("اللغة والتحديث", "Language, refresh"), 3)
        ).forEach { (title, sub, to) ->
            val c = card(40)
            c.add(text(title, 16, TEXT, 600).apply { gravity = Gravity.CENTER })
            c.add(text(sub, 11, MUTED).apply { gravity = Gravity.CENTER })
            c.setOnClickListener { go(to) }
            pair.addView(c, LinearLayout.LayoutParams(0, px(120), 1f))
        }
        b.add(pair, top = 8)
    }

    private fun clocks(b: LinearLayout) {
        b.header(t("كل الويدجتس", "All widgets"), t("اختار شكل واضغط للتخصيص", "Pick a face to customize"))
        FACES.chunked(2).forEachIndexed { r, pair ->
            val line = row()
            pair.forEachIndexed { i, f ->
                val c = card(30).apply { setPadding(px(18), px(18), px(18), px(16)) }
                c.add(preview(f, 136))
                c.add(text(t(f.ar, f.en), 13).apply { gravity = Gravity.CENTER }, top = 8)
                val click = View.OnClickListener { face = r * 2 + i; go(2) }
                c.setOnClickListener(click)
                // the inflated widget has its own tap action; cover it
                c.getChildAt(0).let { p -> (p as FrameLayout).addView(View(this).apply { setOnClickListener(click) }, FrameLayout.LayoutParams(MATCH, MATCH)) }
                line.addView(c, LinearLayout.LayoutParams(0, WRAP, 1f))
            }
            b.add(line)
        }
    }

    private fun customize(b: LinearLayout) {
        val f = FACES[face]
        val look = Look(this, f)
        fun changed() { refresh(this, f); render(false) }
        b.header(t("تخصيص", "Customize"), t(f.ar, f.en))
        val stage = card(32)
        stage.add(preview(f, 190))
        b.add(stage)
        fun segment(title: String, names: List<String>, selected: Int, set: (Int) -> Unit) {
            if (title.isNotEmpty()) b.add(text(title, 12, MUTED).apply { setPadding(px(10), 0, px(10), 0) }, top = 10)
            val well = row().apply { background = Neu(dp, 28f, false); setPadding(px(4), px(4), px(4), px(4)) }
            names.forEachIndexed { i, n ->
                val item = text(n, 12, if (i == selected) ON_ACCENT else TEXT).apply {
                    gravity = Gravity.CENTER
                    if (i == selected) background = GradientDrawable().apply { setColor(accent); cornerRadius = 24 * dp }
                    isSelected = i == selected
                    setOnClickListener { set(i); changed() }
                }
                well.addView(item, LinearLayout.LayoutParams(0, px(48), 1f))
            }
            val wrap = column().apply { setPadding(px(8), px(4), px(8), 0) }
            wrap.add(well)
            b.add(wrap)
        }
        fun names(vararg pairs: Pair<String, String>) = pairs.map { t(it.first, it.second) }
        if (f.sizes.isNotEmpty() || f.drawn) segment(t("حجم الخط", "Text size"), listOf("XS", "S", "M", "L", "XL"), look.size) { look.size = it }
        if (f.formats.isNotEmpty()) segment(t("صيغة الوقت", "Time format"), listOf(t("تلقائي", "Auto"), "12h", "24h"), look.format) { look.format = it }
        if (R.id.d in f.sizes) segment(t("التاريخ", "Date"), names("مخفي" to "Hide", "ظاهر" to "Show"), look.date) { look.date = it }
        if (!f.drawn && f.key != "analog") segment(t("المحاذاة", "Alignment"), names("البداية" to "Start", "النص" to "Center", "النهاية" to "End"), look.align) { look.align = it }
        CARDS.chunked(4).forEachIndexed { r, row4 ->
            segment(if (r == 0) t("خلفية الكارت", "Card background") else "", row4.map { t(it.first, it.second) }, look.card - r * 4) { look.card = r * 4 + it }
        }
        segment(t("شكل الحواف", "Corners"), names("حادة" to "Sharp", "ناعمة" to "Soft", "دائرية" to "Round"), look.corner) { look.corner = it }
        segment(t("المسافة الداخلية", "Padding"), names("صغيرة" to "Tight", "عادية" to "Normal", "واسعة" to "Wide"), look.padding) { look.padding = it }
        b.add(text(t("شفافية الخلفية", "Background opacity"), 12, MUTED).apply { setPadding(px(10), 0, px(10), 0) }, top = 10)
        b.add(SeekBar(this).apply {
            max = 100
            progress = look.opacity
            contentDescription = t("شفافية الخلفية", "Background opacity")
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, v: Int, user: Boolean) {}
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) { look.opacity = s.progress; changed() }
            })
        }, 48)
        if (f.key != "analog") {
            b.add(text(t("لون الويدجت", "Widget colour"), 12, MUTED).apply { setPadding(px(10), 0, px(10), 0) }, top = 10)
            palette(b, look.color) { look.color = it; changed() }
        }
        b.add(button(t("رجّع الافتراضي", "Reset"), false) { look.reset(); changed() }, top = 12)
        b.add(button(t("أضف للشاشة الرئيسية", "Add to home screen"), true) { refresh(this, f); pin(f) }, top = 16)
    }

    private fun palette(b: LinearLayout, selected: Int, pick: (Int) -> Unit) {
        COLORS.indices.chunked(6).forEach { line ->
            val dots = row()
            line.forEach { i ->
                val dot = View(this).apply {
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(COLORS[i]); setStroke(px(if (i == selected) 3 else 9), if (i == selected) TEXT else BG) }
                    contentDescription = t(COLOR_NAMES[i].first, COLOR_NAMES[i].second)
                    isSelected = i == selected
                    setOnClickListener { pick(i) }
                }
                dots.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                dots.addView(dot, LinearLayout.LayoutParams(px(48), px(48)))
                dots.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            }
            b.add(dots, top = 4)
        }
    }

    private fun settings(b: LinearLayout) {
        b.header(t("الإعدادات", "Settings"), "TD Widgets · " + packageManager.getPackageInfo(packageName, 0).versionName)
        b.add(button(if (arabic) "English" else "العربية", false) {
            arabic = !arabic
            prefs.edit().putBoolean("arabic", arabic).apply()
            render(true)
        })
        b.add(button(t("تحديث الويدجتس دلوقتي", "Refresh widgets now"), false) {
            FACES.forEach { refresh(this, it) }
            loadWeather(true)
            Toast.makeText(this, t("اتحدّثت", "Refreshed"), Toast.LENGTH_SHORT).show()
        })
        b.add(text(t("لون التطبيق", "App colour"), 12, MUTED).apply { setPadding(px(10), 0, px(10), 0) }, top = 10)
        palette(b, prefs.getInt("accent", 1)) { prefs.edit().putInt("accent", it).apply(); accent = COLORS[it]; render(false) }
        b.add(button(t("طبّق اللون ده على كل الويدجتس", "Use this colour on all widgets"), false) {
            FACES.forEach { Look(this, it).color = prefs.getInt("accent", 1); refresh(this, it) }
            Toast.makeText(this, t("اتطبّق", "Applied"), Toast.LENGTH_SHORT).show()
        }, top = 6)
        b.add(button(t("رجّع كل الويدجتس للافتراضي", "Reset all widgets"), false) {
            FACES.forEach { Look(this, it).reset(); refresh(this, it) }
            Toast.makeText(this, t("اترجّعت", "Reset done"), Toast.LENGTH_SHORT).show()
        })
        b.add(text(t("مدينة الطقس", "Weather city"), 12, MUTED).apply { setPadding(px(10), 0, px(10), 0) }, top = 10)
        CITIES.chunked(3).forEachIndexed { r, names ->
            val line = row().apply { setPadding(0, 0, 0, 0) }
            names.forEachIndexed { i, city ->
                val index = r * 3 + i
                val on = Weather.city(this) == index
                val chip = button(t(city.ar, city.en), on) { Weather.setCity(this, index); loadWeather(true); render(false) }
                line.addView(chip, LinearLayout.LayoutParams(0, px(60), 1f).apply { setMargins(px(4), px(2), px(4), px(2)) })
            }
            b.add(line)
        }
        b.add(text(t("بيانات الطقس من MET Norway", "Weather data from MET Norway"), 11, MUTED).apply { gravity = Gravity.CENTER })
        val about = card(32)
        about.add(ImageView(this).apply { setImageResource(R.drawable.logo); contentDescription = "TechDose" }, 72)
        about.add(text(t("عبدالله أشرف", "Abdallah Ashraf"), 16, TEXT, 600).apply { gravity = Gravity.CENTER })
        about.add(text(t("Tech Dose صفحة مصرية بتشرح التكنولوجيا بالعامية.", "Tech Dose explains technology in plain Egyptian Arabic."), 12, MUTED).apply { gravity = Gravity.CENTER })
        about.add(button(t("تابع TechDoseEG على فيسبوك", "Follow TechDoseEG on Facebook"), true) {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/TechDoseEG"))) }
        }, top = 14)
        b.add(about)
    }

    private fun nav(): LinearLayout {
        val bar = row().apply { background = Neu(dp, 34f, true); setPadding(px(14), px(14), px(14), px(14)) }
        listOf(t("الرئيسية", "Home") to 0, t("الويدجتس", "Widgets") to 1, t("الإعدادات", "Settings") to 3).forEach { (label, to) ->
            val on = screen == to || (screen == 2 && to == 1)
            val item = text(label, 13, if (on) ON_ACCENT else TEXT, if (on) 600 else 400).apply {
                gravity = Gravity.CENTER
                if (on) background = GradientDrawable().apply { setColor(accent); cornerRadius = 24 * dp }
                setOnClickListener { go(to) }
            }
            bar.addView(item, LinearLayout.LayoutParams(0, px(48), 1f))
        }
        return bar
    }
}
