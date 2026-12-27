package com.techdose.nowbar

import android.accessibilityservice.AccessibilityService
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
    private var added = false

    private val tick = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 500)
        }
    }

    // No updates while the screen is off, to save battery.
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            handler.removeCallbacks(tick)
            if (i.action == Intent.ACTION_SCREEN_ON) handler.post(tick)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onServiceConnected() {
        title = label(16f, Color.WHITE)
        sub = label(12f, Color.LTGRAY)
        buttons = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F21C1C1E"))
                cornerRadius = dp(32).toFloat()
            }
            addView(title)
            addView(sub)
            addView(buttons)
        }
        gestures()

        val lp = WindowManager.LayoutParams(
            dp(280), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.y = dp(90)
        getSystemService(WindowManager::class.java).addView(bar, lp)
        added = true

        registerReceiver(screen, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        })
        if (getSystemService(PowerManager::class.java).isInteractive) handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (added) {
            unregisterReceiver(screen)
            getSystemService(WindowManager::class.java).removeView(bar)
        }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun label(size: Float, color: Int) = TextView(this).apply {
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    // Tap: open or close. Swipe sideways: change page.
    private fun gestures() {
        var x = 0f
        bar.setOnTouchListener { v: View, e: MotionEvent ->
            if (e.action == MotionEvent.ACTION_DOWN) x = e.rawX
            if (e.action == MotionEvent.ACTION_UP) {
                val dx = e.rawX - x
                if (abs(dx) > dp(50)) {
                    val all = pages()
                    val step = if (dx < 0) 1 else all.size - 1
                    page = all[(all.indexOf(page).coerceAtLeast(0) + step) % all.size]
                } else {
                    expanded = !expanded
                    v.performClick()
                }
                render()
            }
            true
        }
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

        var actions = listOf<Pair<String, () -> Unit>>()
        when (page) {
            Page.CLOCK -> {
                val battery = getSystemService(BatteryManager::class.java)
                title.text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                sub.text = "🔋 ${battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%" +
                    if (battery.isCharging) "  ⚡ بيشحن" else ""
            }
            Page.MUSIC -> {
                val data = music?.metadata
                title.text = data?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "موسيقى"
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
                sub.text = "تايمر"
                actions = listOf(
                    "+1 د" to { Clocks.addTimer(this, 1) },
                    "+5 د" to { Clocks.addTimer(this, 5) },
                    "✕" to { Clocks.cancelTimer(this) }
                )
            }
            Page.STOPWATCH -> {
                title.text = "⏱ " + Clocks.format(Clocks.stopwatch(this))
                sub.text = "ستوب ووتش"
                actions = listOf(
                    (if (Clocks.stopwatchRunning(this)) "⏸" else "▶") to { Clocks.toggleStopwatch(this) },
                    "↺" to { Clocks.resetStopwatch(this) }
                )
            }
            Page.NOTE -> {
                // Keep message contents private on the lock screen.
                val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
                title.text = if (locked) note?.app else note?.title
                sub.text = if (locked) "إشعار جديد" else note?.text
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
                    textSize = 18f
                    setTextColor(Color.WHITE)
                    setOnClickListener { run(); render() }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
        }
    }
}
