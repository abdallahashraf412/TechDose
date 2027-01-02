package com.techdoseeg.widgets

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

const val BG = 0xFF1F222B.toInt()
const val WELL = 0xFF1C1F27.toInt()
const val TEXT = 0xFFEEF0F5.toInt()
const val MUTED = 0xFFA3A9B8.toInt()
const val ORANGE = 0xFFFF7A45.toInt()
const val ON_ORANGE = 0xFF17110D.toInt()

/** Soft-UI surface: raised (two outer shadows) or pressed in (two inner shadows). */
class Neu(private val dp: Float, private val radius: Float, private val raised: Boolean, private val fill: Int = if (raised) BG else WELL) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val inset = if (raised) 8 * dp else 0f
        val r = RectF(bounds).apply { inset(inset, inset) }
        val round = radius * dp
        paint.style = Paint.Style.FILL
        paint.color = fill
        if (raised) {
            paint.setShadowLayer(8 * dp, -3 * dp, -3 * dp, 0xFF2C303C.toInt())
            canvas.drawRoundRect(r, round, round, paint)
            paint.setShadowLayer(9 * dp, 4 * dp, 4 * dp, 0xFF111318.toInt())
            canvas.drawRoundRect(r, round, round, paint)
            paint.clearShadowLayer()
            return
        }
        canvas.drawRoundRect(r, round, round, paint)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(r, round, round, Path.Direction.CW) })
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6 * dp
        paint.color = fill
        val outer = RectF(r).apply { inset(-3 * dp, -3 * dp) }
        paint.setShadowLayer(6 * dp, 3 * dp, 3 * dp, 0xFF101217.toInt())
        canvas.drawRoundRect(outer, round, round, paint)
        paint.setShadowLayer(5 * dp, -2 * dp, -2 * dp, 0xFF2C303C.toInt())
        canvas.drawRoundRect(outer, round, round, paint)
        paint.clearShadowLayer()
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
