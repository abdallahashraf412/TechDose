package com.techdose.nowbar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.ListView

/** Choose which apps may show their notifications in the bar. New apps are on by default. */
class AppsActivity : Activity() {
    companion object {
        fun blocked(c: Context): Set<String> =
            c.getSharedPreferences("settings", Context.MODE_PRIVATE).getStringSet("blocked", emptySet())!!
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

        val adapter = object : ArrayAdapter<Pair<String, String>>(this, 0, apps) {
            override fun getView(position: Int, old: View?, parent: ViewGroup): View {
                val (pkg, name) = apps[position]
                val row = old as? CheckBox ?: CheckBox(context).apply {
                    textSize = 17f
                    setPadding(24, 28, 24, 28)
                }
                row.setOnCheckedChangeListener(null) // rows are reused while scrolling
                row.text = name
                row.isChecked = pkg !in off
                row.setOnCheckedChangeListener { _, on ->
                    if (on) off.remove(pkg) else off.add(pkg)
                    getSharedPreferences("settings", MODE_PRIVATE).edit().putStringSet("blocked", HashSet(off)).apply()
                    if (!on && NoteListener.latest?.pkg == pkg) NoteListener.latest = null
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
