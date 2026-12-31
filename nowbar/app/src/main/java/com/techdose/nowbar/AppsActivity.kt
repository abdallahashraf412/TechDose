package com.techdose.nowbar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ListView

/** Choose which apps may show their notifications in the bar. New apps are on by default. */
class AppsActivity : Activity() {
    companion object {
        fun blocked(c: Context): Set<String> =
            c.getSharedPreferences("settings", Context.MODE_PRIVATE).getStringSet("blocked", emptySet())!!

        /** Apps whose notifications appear with their content hidden. */
        fun hidden(c: Context): Set<String> =
            c.getSharedPreferences("settings", Context.MODE_PRIVATE).getStringSet("private", emptySet())!!
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "تطبيقات الإشعارات"
        val apps = packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .sortedBy { it.second.lowercase() }
        val off = blocked(this).toMutableSet()
        val secret = hidden(this).toMutableSet()
        fun save() = getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putStringSet("blocked", HashSet(off)).putStringSet("private", HashSet(secret)).apply()

        // Each row: whether the app shows in the bar, and whether its content is hidden.
        val adapter = object : ArrayAdapter<Pair<String, String>>(this, 0, apps) {
            override fun getView(position: Int, old: View?, parent: ViewGroup): View {
                val (pkg, name) = apps[position]
                val row = old as? LinearLayout ?: LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(24, 20, 24, 20)
                    addView(CheckBox(context).apply { textSize = 17f })
                    addView(CheckBox(context).apply {
                        textSize = 14f
                        text = "إخفاء المحتوى لحد ما أفتح القفل"
                        setPadding(24, 8, 24, 8)
                    })
                }
                val shown = row.getChildAt(0) as CheckBox
                val private = row.getChildAt(1) as CheckBox
                shown.setOnCheckedChangeListener(null) // rows are reused while scrolling
                private.setOnCheckedChangeListener(null)
                shown.text = name
                shown.isChecked = pkg !in off
                private.isChecked = pkg in secret
                private.isEnabled = shown.isChecked
                shown.setOnCheckedChangeListener { _, on ->
                    if (on) off.remove(pkg) else off.add(pkg)
                    private.isEnabled = on
                    save()
                    if (!on && NoteListener.latest?.pkg == pkg) NoteListener.latest = null
                }
                private.setOnCheckedChangeListener { _, on ->
                    if (on) secret.add(pkg) else secret.remove(pkg)
                    save()
                }
                return row
            }
        }
        setContentView(ListView(this).apply {
            fitsSystemWindows = true
            this.adapter = adapter
        })
    }
}
