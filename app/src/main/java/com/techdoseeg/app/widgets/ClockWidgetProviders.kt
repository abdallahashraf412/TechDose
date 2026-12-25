package com.techdoseeg.app.widgets

import com.techdoseeg.app.data.WidgetStyle

class SimpleClockWidgetProvider : BaseClockWidgetProvider() {
    override val style: WidgetStyle = WidgetStyle.SIMPLE
}

class NothingClockWidgetProvider : BaseClockWidgetProvider() {
    override val style: WidgetStyle = WidgetStyle.NOTHING
}

class MaterialYouClockWidgetProvider : BaseClockWidgetProvider() {
    override val style: WidgetStyle = WidgetStyle.MATERIAL_YOU
}

class IosClockWidgetProvider : BaseClockWidgetProvider() {
    override val style: WidgetStyle = WidgetStyle.IOS
}

class CustomClockWidgetProvider : BaseClockWidgetProvider() {
    override val style: WidgetStyle = WidgetStyle.CUSTOM
}
