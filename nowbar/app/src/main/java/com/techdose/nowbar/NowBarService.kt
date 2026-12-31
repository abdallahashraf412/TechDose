package com.techdose.nowbar

import android.accessibilityservice.AccessibilityService
import android.app.Dialog
import android.app.PendingIntent
import android.hardware.display.DisplayManager
import android.util.TypedValue
import android.view.Display
import android.os.Build
import android.view.GestureDetector
import android.view.Window
import android.widget.ImageView
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class Page { CLOCK, MUSIC, TIMER, STOPWATCH, NOTE }

class NowBarService : AccessibilityService() {
    private lateinit var bar: LinearLayout
    private lateinit var title: TextView
    private lateinit var sub: TextView
    private lateinit var buttons: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var page = Page.CLOCK
    private var expanded = false
    private var shownButtons = ""
    private var lastNote: String? = null
    private var wasPlaying = false
    private lateinit var dialog: Dialog
    private lateinit var glass: GradientDrawable
    private var blurred = false
    private var styledDark: Boolean? = null
    private lateinit var icon: ImageView
    private var shownIcon: String? = null
    private var hidden = false // swiped away until the screen turns on again
    private var added = false

    private val tick = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 300)
        }
    }

    // No updates while the screen is off, to save battery.
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            handler.removeCallbacks(tick)
            if (i.action == Intent.ACTION_SCREEN_ON) {
                hidden = false
                handler.post(tick)
            } else {
                dialog.dismiss()
            }
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // Measured from the lock screen: the flashlight and camera circles, as fractions of screen width.
    private val screenWidth get() = resources.displayMetrics.let { minOf(it.widthPixels, it.heightPixels) }
    private fun percent(key: String, def: Int) =
        screenWidth * getSharedPreferences("settings", Context.MODE_PRIVATE).getInt(key, def) / 100
    private val barWidth get() = percent("width", 40)
    private val barHeight get() = percent("height", 17)
    // Height above the bottom edge, adjustable in the app so it clears the fingerprint sensor.
    private val barBottom get() = screenWidth *
        getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("bottom", 45) / 100

    // AOD reports a "doze" display state, not "on".
    private fun screenFullyOn() =
        getSystemService(PowerManager::class.java).isInteractive &&
            getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)?.state == Display.STATE_ON

    private val displays = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayRemoved(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (id == Display.DEFAULT_DISPLAY && !screenFullyOn()) dialog.dismiss()
        }
    }

    override fun onServiceConnected() {
        title = label(16f, Color.WHITE)
        sub = label(12f, Color.parseColor("#D9FFFFFF"))
        val alexandria = resources.getFont(R.font.alexandria)
        title.typeface = alexandria
        title.fontVariationSettings = "'wght' 600"
        sub.typeface = alexandria
        sub.fontVariationSettings = "'wght' 400"
        icon = ImageView(this)
        buttons = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(title)
            addView(sub)
        }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
            addView(texts, LinearLayout.LayoutParams(0, WindowManager.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            })
        }
        bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(4), dp(14), dp(4))
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = barHeight
            addView(row)
            addView(buttons)
        }
        gestures()
        buildWindow()
        added = true

        registerReceiver(screen, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        })
        getSystemService(DisplayManager::class.java).registerDisplayListener(displays, handler)
        handler.post(tick)
    }

    // A dialog window, so Android 12+ can blur what is behind the pill only.
    private fun buildWindow() {
        dialog = Dialog(this, android.R.style.Theme_DeviceDefault_Dialog)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(bar)
        dialog.setCanceledOnTouchOutside(false)
        val window = dialog.window!!
        window.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        )
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)

        val blur = Build.VERSION.SDK_INT >= 31 &&
            getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
        blurred = blur
        val colors = Ui.barColors(this, blur)
        glass = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = barHeight / 2f
            setStroke(dp(1), 0x80FFFFFF.toInt())
        }
        window.setBackgroundDrawable(glass)
        window.setElevation(0f)
        window.setWindowAnimations(0) // a closing animation can freeze on screen in AOD
        if (Build.VERSION.SDK_INT >= 31) window.setBackgroundBlurRadius(dp(30))

        window.setLayout(barWidth, WindowManager.LayoutParams.WRAP_CONTENT)
        window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        window.attributes = window.attributes.apply {
            y = barBottom // from the real bottom edge of the screen
            if (Build.VERSION.SDK_INT >= 30) fitInsetsTypes = 0
        }
    }

    // Only on the lock screen.
    private fun update() {
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        if (locked && !hidden && screenFullyOn()) {
            render()
            dialog.window?.let { w ->
                if (w.attributes.y != barBottom || w.attributes.width != barWidth) {
                    w.attributes = w.attributes.apply { y = barBottom; width = barWidth }
                }
                if (bar.minimumHeight != barHeight) {
                    bar.minimumHeight = barHeight
                    glass.cornerRadius = barHeight / 2f
                }
            }
            if (!dialog.isShowing) dialog.show()
        } else if (dialog.isShowing) {
            dialog.dismiss()
        }
    }

    private fun hide() {
        hidden = true
        dialog.dismiss()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (added) {
            unregisterReceiver(screen)
            getSystemService(DisplayManager::class.java).unregisterDisplayListener(displays)
            dialog.dismiss()
        }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun label(size: Float, color: Int) = TextView(this).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, size) // fixed, so the pill keeps its height
        includeFontPadding = false
        setTextColor(color)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    // Tap: open the app. Long press: controls. Swipe sideways: next page. Swipe down: hide.
    private fun gestures() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                when (page) {
                    Page.MUSIC -> openMusic()
                    Page.NOTE -> openNote()
                    else -> toggle()
                }
                return true
            }

            override fun onLongPress(e: MotionEvent) = toggle()

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) > abs(vy)) {
                    val all = pages()
                    val step = if (vx < 0) 1 else all.size - 1
                    page = all[(all.indexOf(page).coerceAtLeast(0) + step) % all.size]
                    render()
                } else if (vy > 0) {
                    hide()
                }
                return true
            }
        })
        bar.setOnTouchListener { _: View, e: MotionEvent -> detector.onTouchEvent(e) }
    }

    private fun toggle() {
        expanded = !expanded
        render()
    }

    private fun openMusic() {
        val music = media() ?: return
        open(music.sessionActivity ?: launcher(music.packageName))
    }

    private fun openNote() {
        val note = NoteListener.latest ?: return
        open(note.open ?: launcher(note.pkg))
        NoteListener.latest = null
    }

    private fun launcher(pkg: String): PendingIntent? =
        packageManager.getLaunchIntentForPackage(pkg)?.let {
            PendingIntent.getActivity(this, 2, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

    private fun open(target: PendingIntent?) {
        if (target == null) return
        OpenActivity.target = target
        startActivity(Intent(this, OpenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        hide() // so it does not cover the PIN pad
    }

    private fun media(): MediaController? = try {
        val list = getSystemService(MediaSessionManager::class.java)
            .getActiveSessions(ComponentName(this, NoteListener::class.java))
        list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
    } catch (e: SecurityException) {
        null // notification access not granted yet
    }

    private fun pages(): List<Page> = Page.values().filter {
        when (it) {
            Page.MUSIC -> media() != null
            Page.NOTE -> NoteListener.latest != null
            else -> true
        }
    }

    private fun render() {
        val music = media()
        val playing = music?.playbackState?.state == PlaybackState.STATE_PLAYING
        val note = NoteListener.latest

        // Jump to something new: music that just started, or a new notification.
        if (playing && !wasPlaying) page = Page.MUSIC
        wasPlaying = playing
        val noteId = note?.let { it.key + it.title + it.text }
        if (noteId != null && noteId != lastNote) page = Page.NOTE
        lastNote = noteId
        if (page !in pages()) page = Page.CLOCK

        bar.layoutDirection = Lang.direction(this)
        if (styledDark != Ui.dark(this)) {
            styledDark = Ui.dark(this)
            glass.colors = Ui.barColors(this, blurred)
            title.setTextColor(Ui.text(this))
            sub.setTextColor(Ui.faded(this))
            shownButtons = "" // rebuild them in the new colour
        }
        var actions = listOf<Pair<String, () -> Unit>>()
        sub.maxLines = 1
        val source = when (page) {
            Page.MUSIC -> music?.packageName
            Page.NOTE -> note?.pkg
            else -> null
        } ?: packageName
        if (source != shownIcon) {
            shownIcon = source
            icon.setImageDrawable(
                try { packageManager.getApplicationIcon(source) }
                catch (e: Exception) { getDrawable(R.mipmap.ic_launcher) }
            )
        }
        when (page) {
            Page.CLOCK -> {
                val battery = getSystemService(BatteryManager::class.java)
                title.text = SimpleDateFormat("h:mm a", if (Lang.arabic(this)) Locale.getDefault() else Locale.ENGLISH).format(Date())
                sub.text = "🔋 ${battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%" +
                    if (battery.isCharging) Lang.tr(this, "  ⚡ بيشحن", "  ⚡ Charging") else ""
            }
            Page.MUSIC -> {
                val data = music?.metadata
                title.text = data?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: Lang.tr(this, "موسيقى", "Music")
                sub.text = data?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
                actions = listOf(
                    "⏮" to { music?.transportControls?.skipToPrevious() ?: Unit },
                    (if (playing) "⏸" else "▶") to {
                        if (playing) music?.transportControls?.pause() else music?.transportControls?.play()
                        Unit
                    },
                    "⏭" to { music?.transportControls?.skipToNext() ?: Unit }
                )
            }
            Page.TIMER -> {
                val left = Clocks.timerLeft(this)
                title.text = "⏲ " + Clocks.format(left)
                sub.text = Lang.tr(this, "تايمر", "Timer")
                actions = listOf(
                    Lang.tr(this, "+1 د", "+1 min") to { Clocks.addTimer(this, 1) },
                    Lang.tr(this, "+5 د", "+5 min") to { Clocks.addTimer(this, 5) },
                    "✕" to { Clocks.cancelTimer(this) }
                )
            }
            Page.STOPWATCH -> {
                title.text = "⏱ " + Clocks.format(Clocks.stopwatch(this))
                sub.text = Lang.tr(this, "ستوب ووتش", "Stopwatch")
                actions = listOf(
                    (if (Clocks.stopwatchRunning(this)) "⏸" else "▶") to { Clocks.toggleStopwatch(this) },
                    "↺" to { Clocks.resetStopwatch(this) }
                )
            }
            Page.NOTE -> {
                // Message contents stay private unless the user turned them on.
                val show = getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("content", true) &&
                    note?.pkg !in AppsActivity.hidden(this)
                title.text = if (show) note?.title else note?.app
                sub.text = if (show) note?.text else Lang.tr(this, "إشعار جديد", "New notification")
                sub.maxLines = 2
                actions = listOf("✕" to { NoteListener.latest = null })
            }
        }

        // Rebuild buttons only when they change, so taps are not lost between ticks.
        val key = if (expanded) page.name + actions.joinToString { it.first } + music?.packageName else ""
        if (key != shownButtons) {
            shownButtons = key
            buttons.removeAllViews()
            if (expanded) actions.forEach { (text, run) ->
                buttons.addView(Button(this, null, android.R.attr.borderlessButtonStyle).apply {
                    this.text = text
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minimumWidth = 0
                    setTextColor(Ui.text(context))
                    setOnClickListener { run(); update() }
                }, LinearLayout.LayoutParams(0, dp(40), 1f))
            }
        }
    }
}
