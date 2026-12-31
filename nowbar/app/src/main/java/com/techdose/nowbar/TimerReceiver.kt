package com.techdose.nowbar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel("timer", Lang.tr(c, "التايمر", "Timer"), NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        )
        channel.enableVibration(true)
        nm.createNotificationChannel(channel)
        nm.notify(
            1, Notification.Builder(c, "timer")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(Lang.tr(c, "التايمر خلص", "Timer finished"))
                .setAutoCancel(true)
                .build()
        )
    }
}
