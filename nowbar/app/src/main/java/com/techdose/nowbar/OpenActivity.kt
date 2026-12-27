package com.techdose.nowbar

import android.app.Activity
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/** Invisible screen: asks the user to unlock, then opens the app. */
class OpenActivity : Activity() {
    companion object {
        var target: PendingIntent? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    }

    private var asked = false

    override fun onResume() {
        super.onResume()
        if (asked) return
        asked = true
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = launch()
            override fun onDismissCancelled() = finish()
            override fun onDismissError() {
                if (keyguard.isKeyguardLocked) finish() else launch()
            }
        })
    }

    private fun launch() {
        try {
            val options = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= 34) {
                options.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            }
            target?.send(this, 0, null, null, null, null, options.toBundle())
        } catch (e: PendingIntent.CanceledException) {
            // The app removed it; nothing to open.
        }
        target = null
        finish()
    }
}
