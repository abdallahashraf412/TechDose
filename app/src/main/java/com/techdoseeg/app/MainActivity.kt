package com.techdoseeg.app

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.techdoseeg.app.data.WidgetPrefs
import com.techdoseeg.app.data.WidgetStyle
import com.techdoseeg.app.ui.WidgetPreviewHelper

class MainActivity : AppCompatActivity() {

    private lateinit var tabHome: View
    private lateinit var tabClocks: View
    private lateinit var tabAbout: View
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var galleryContainer: LinearLayout
    private lateinit var placedContainer: LinearLayout
    private lateinit var placedEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tabHome = findViewById(R.id.tab_home)
        tabClocks = findViewById(R.id.tab_clocks)
        tabAbout = findViewById(R.id.tab_about)
        bottomNav = findViewById(R.id.bottom_nav)
        galleryContainer = findViewById(R.id.clocks_gallery_container)
        placedContainer = findViewById(R.id.placed_widgets_container)
        placedEmpty = findViewById(R.id.placed_widgets_empty)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            bottomNav.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        findViewById<MaterialButton>(R.id.btn_explore_clocks).setOnClickListener {
            bottomNav.selectedItemId = R.id.nav_clocks
        }

        findViewById<View>(R.id.btn_header_fb).setOnClickListener { openFacebook() }
        findViewById<View>(R.id.btn_follow_facebook).setOnClickListener { openFacebook() }

        bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
    }

    override fun onResume() {
        super.onResume()
        renderClockGallery()
        renderPlacedWidgets()
    }

    private fun showTab(menuId: Int) {
        tabHome.visibility = if (menuId == R.id.nav_home) View.VISIBLE else View.GONE
        tabClocks.visibility = if (menuId == R.id.nav_clocks) View.VISIBLE else View.GONE
        tabAbout.visibility = if (menuId == R.id.nav_about) View.VISIBLE else View.GONE
    }

    private fun renderClockGallery() {
        galleryContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        WidgetStyle.entries.forEachIndexed { index, style ->
            val card = inflater.inflate(R.layout.item_clock_gallery_card, galleryContainer, false)
            val stage = card.findViewById<FrameLayout>(R.id.card_preview_stage)
            val config = WidgetPrefs.loadDefault(this, style)

            WidgetPreviewHelper.bindPreview(this, stage, style, config, compact = true)

            card.findViewById<TextView>(R.id.card_style_title).text = getString(style.nameRes)
            card.findViewById<TextView>(R.id.card_style_desc).text = getString(style.descRes)
            card.findViewById<TextView>(R.id.card_style_index).text =
                String.format("0%d", index + 1)

            card.findViewById<MaterialButton>(R.id.btn_card_customize).setOnClickListener {
                startActivity(
                    Intent(this, WidgetConfigActivity::class.java).apply {
                        putExtra(WidgetConfigActivity.EXTRA_STYLE_KEY, style.key)
                    }
                )
            }

            card.findViewById<MaterialButton>(R.id.btn_card_add).setOnClickListener {
                requestPinWidget(style)
            }

            galleryContainer.addView(card)
        }
    }

    private fun renderPlacedWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val inflater = LayoutInflater.from(this)
        placedContainer.removeAllViews()

        val placedItems = WidgetStyle.entries.flatMap { style ->
            manager.getAppWidgetIds(ComponentName(this, style.providerClass)).map { id ->
                style to id
            }
        }

        if (placedItems.isEmpty()) {
            placedEmpty.visibility = View.VISIBLE
            return
        }

        placedEmpty.visibility = View.GONE
        placedItems.forEach { (style, widgetId) ->
            val row = inflater.inflate(R.layout.item_placed_widget, placedContainer, false)
            val config = WidgetPrefs.loadForWidget(this, widgetId, style)
            row.findViewById<TextView>(R.id.item_title).text = getString(style.nameRes)
            row.findViewById<TextView>(R.id.item_summary).text =
                "${getString(config.timeFormat.labelRes)} · ${getString(config.fit.labelRes)} · ${config.tapSummary(this)}"
            row.setOnClickListener {
                startActivity(
                    Intent(this, WidgetConfigActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                )
            }
            placedContainer.addView(row)
        }
    }

    private fun requestPinWidget(style: WidgetStyle) {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, style.providerClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val accepted = manager.requestPinAppWidget(provider, null, null)
            val msg = if (accepted) R.string.pin_requested else R.string.pin_not_supported
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.pin_not_supported, Toast.LENGTH_LONG).show()
        }
    }

    private fun openFacebook() {
        val url = getString(R.string.facebook_url)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, url, Toast.LENGTH_SHORT).show()
        }
    }
}
