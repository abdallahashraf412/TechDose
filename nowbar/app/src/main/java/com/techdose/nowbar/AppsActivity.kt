package com.techdose.nowbar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.Switch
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
        Ui.theme(this)
        super.onCreate(savedInstanceState)
        val apps = packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .sortedBy { it.second.lowercase() }
        val visible = apps.toMutableList() // what the search currently matches
        val off = blocked(this).toMutableSet()
        val secret = hidden(this).toMutableSet()
        fun save() = getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putStringSet("blocked", HashSet(off)).putStringSet("private", HashSet(secret)).apply()

        val all = CheckBox(this).apply {
            text = Lang.tr(context, "تحديد الكل", "Select all")
            textSize = 16f
            setTextColor(Ui.text(context))
            typeface = resources.getFont(R.font.alexandria)
            minHeight = Ui.dp(context, 46)
            Ui.tint(context, this)
        }
        var syncing = false // set while the code itself changes the box
        fun syncAll() {
            syncing = true
            all.isChecked = visible.isNotEmpty() && visible.none { it.first in off }
            syncing = false
        }
        syncAll()

        // Each row: whether the app shows in the bar, and whether its content is hidden.
        val icons = HashMap<String, Drawable>()
        val adapter = object : ArrayAdapter<Pair<String, String>>(this, 0, visible) {
            override fun getView(position: Int, old: View?, parent: ViewGroup): View {
                val (pkg, name) = visible[position]
                val row = old as? LinearLayout ?: newRow()
                val views = row.tag as Row
                views.icon.setImageDrawable(icons.getOrPut(pkg) { packageManager.getApplicationIcon(pkg) })
                views.shown.setOnCheckedChangeListener(null) // rows are reused while scrolling
                views.private.setOnCheckedChangeListener(null)
                views.shown.text = name
                views.shown.isChecked = pkg !in off
                views.private.isChecked = pkg in secret
                views.private.isEnabled = views.shown.isChecked
                views.shown.setOnCheckedChangeListener { _, on ->
                    if (on) off.remove(pkg) else off.add(pkg)
                    views.private.isEnabled = on
                    save()
                    syncAll()
                    if (!on && NoteListener.latest?.pkg == pkg) NoteListener.latest = null
                }
                views.private.setOnCheckedChangeListener { _, on ->
                    if (on) secret.add(pkg) else secret.remove(pkg)
                    save()
                }
                return row
            }
        }
        all.setOnCheckedChangeListener { _, on ->
            if (syncing) return@setOnCheckedChangeListener
            val packages = visible.map { it.first }
            if (on) off.removeAll(packages.toSet()) else off.addAll(packages)
            save()
            if (!on && NoteListener.latest?.pkg in packages) NoteListener.latest = null
            adapter.notifyDataSetChanged()
        }
        val list = ListView(this).apply {
            this.adapter = adapter
            divider = ColorDrawable(Color.TRANSPARENT)
            dividerHeight = Ui.dp(context, 10)
            selector = ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, Ui.dp(context, 10), 0, Ui.dp(context, 20))
        }
        val search = EditText(this).apply {
            hint = Lang.tr(context, "🔍 ابحث عن تطبيق", "🔍 Search apps")
            textSize = 15f
            setTextColor(Ui.text(context))
            setHintTextColor(Ui.faded(context))
            typeface = resources.getFont(R.font.alexandria)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = Ui.glass(context, 24)
            setPadding(Ui.dp(context, 18), Ui.dp(context, 12), Ui.dp(context, 18), Ui.dp(context, 12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val query = s.toString().trim()
                    visible.clear()
                    visible.addAll(apps.filter { it.second.contains(query, ignoreCase = true) })
                    adapter.notifyDataSetChanged()
                    syncAll()
                }
            })
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            val arrow = if (Lang.arabic(context)) "→" else "←"
            addView(Ui.button(context, arrow) { finish() }, LinearLayout.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 48)))
            addView(Ui.label(context, Lang.tr(context, "تطبيقات الإشعارات", "Notification apps"), 20f, 700).apply {
                setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 14), 0)
            })
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = Lang.direction(context)
            background = Ui.backdrop(this@AppsActivity)
            setPadding(Ui.dp(context, 16), Ui.dp(context, 14), Ui.dp(context, 16), 0)
            isFocusableInTouchMode = true // so the keyboard does not open by itself
            addView(header)
            addView(search, Ui.spaced(context, 14))
            addView(Ui.card(context).apply { addView(all) }, Ui.spaced(context, 14))
            addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        })
    }

    private class Row(val icon: ImageView, val shown: Switch, val private: Switch)

    private fun newRow(): LinearLayout {
        val icon = ImageView(this)
        val shown = Ui.switch(this, "")
        val private = Ui.switch(this, Lang.tr(this, "إخفاء المحتوى لحد ما أفتح القفل", "Hide content until I unlock"), 12f)
        return Ui.card(this).apply {
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(icon, LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)))
                addView(shown, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = Ui.dp(context, 12)
                })
            })
            addView(private, Ui.spaced(context, 2))
            tag = Row(icon, shown, private)
        }
    }
}
