package com.techdose.nowbar

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/** Timer and stopwatch state, saved so it survives the service being restarted. */
object Clocks {
    private fun prefs(c: Context) = c.getSharedPreferences("clocks", Context.MODE_PRIVATE)

    // Wall-clock end time, so it stays correct while the phone sleeps.
    fun timerLeft(c: Context): Long = (prefs(c).getLong("end", 0) - System.currentTimeMillis()).coerceAtLeast(0)

    fun addTimer(c: Context, minutes: Int) {
        val end = System.currentTimeMillis() + timerLeft(c) + minutes * 60_000L
        prefs(c).edit().putLong("end", end).apply()
        val am = c.getSystemService(AlarmManager::class.java)
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, alarm(c))
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, alarm(c))
        }
    }

    fun cancelTimer(c: Context) {
        prefs(c).edit().remove("end").apply()
        c.getSystemService(AlarmManager::class.java).cancel(alarm(c))
    }

    private fun alarm(c: Context) = PendingIntent.getBroadcast(
        c, 1, Intent(c, TimerReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
    )

    fun stopwatchRunning(c: Context) = prefs(c).getLong("start", 0) != 0L

    fun stopwatch(c: Context): Long {
        val p = prefs(c)
        val start = p.getLong("start", 0)
        val saved = p.getLong("saved", 0)
        return if (start == 0L) saved else saved + SystemClock.elapsedRealtime() - start
    }

    fun toggleStopwatch(c: Context) {
        val e = prefs(c).edit()
        if (stopwatchRunning(c)) e.putLong("saved", stopwatch(c)).putLong("start", 0)
        else e.putLong("start", SystemClock.elapsedRealtime())
        e.apply()
    }

    fun resetStopwatch(c: Context) {
        prefs(c).edit().putLong("start", 0).putLong("saved", 0).apply()
    }

    fun format(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
        else "%02d:%02d".format(s / 60, s % 60)
    }
}
