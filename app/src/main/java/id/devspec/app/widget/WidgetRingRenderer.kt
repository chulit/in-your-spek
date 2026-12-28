package id.devspec.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import id.devspec.app.data.util.DeviceBrandStyle
import kotlin.math.min

/**
 * Renders anti-aliased radial instrument arc gauges and rounded brand logo badges
 * into crisp Bitmaps for RemoteViews home-screen widgets.
 */
object WidgetRingRenderer {

    fun renderArcRing(
        context: Context,
        percent: Int,
        centerText: String,
        activeColor: Int,
        trackColor: Int,
        textColor: Int,
        sizeDp: Float = 66f,
        strokeDp: Float = 6.5f,
        sweepDeg: Float = 260f
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(48)
        val strokePx = strokeDp * density

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val pad = strokePx / 2f + 2f * density * 0.5f
        val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)
        val startAngle = 90f + (360f - sweepDeg) / 2f

        // Background track arc
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            color = trackColor
        }
        canvas.drawArc(rect, startAngle, sweepDeg, false, trackPaint)

        // Active value arc
        val clamped = percent.coerceIn(0, 100)
        if (clamped > 0) {
            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                color = activeColor
            }
            val valueSweep = (sweepDeg * clamped / 100f).coerceAtLeast(4f)
            canvas.drawArc(rect, startAngle, valueSweep, false, activePaint)
        }

        // Centered tabular readout
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
            textSize = sizePx * (if (centerText.length >= 4) 0.25f else 0.29f)
        }
        val fm = textPaint.fontMetrics
        val baseline = (sizePx / 2f) - (fm.ascent + fm.descent) / 2f + (sizePx * 0.01f)
        canvas.drawText(centerText, sizePx / 2f, baseline, textPaint)

        return bmp
    }

    /**
     * Renders a clean rounded brand logo badge matching the in-app BrandLogoBadge:
     * full-bleed (e.g. POCO) with zero white border, tinted vector on brand bg,
     * or crisp transparent WebP on white pill.
     */
    fun renderBrandBadge(
        context: Context,
        style: DeviceBrandStyle,
        widthDp: Float = 38f,
        heightDp: Float = 26f,
        cornerDp: Float = 7f
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val wPx = (widthDp * density).toInt().coerceAtLeast(32)
        val hPx = (heightDp * density).toInt().coerceAtLeast(22)
        val rPx = cornerDp * density

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, wPx.toFloat(), hPx.toFloat())
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val logoRes = style.logoRes
        val drawable: Drawable? = logoRes?.let { ContextCompat.getDrawable(context, it)?.mutate() }

        when {
            drawable != null && style.logoFullBleed -> {
                val srcBmp = drawableToBitmap(drawable, wPx * 2, hPx * 2)
                val shader = BitmapShader(srcBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val scale = maxOf(wPx.toFloat() / srcBmp.width, hPx.toFloat() / srcBmp.height)
                val dx = (wPx - srcBmp.width * scale) / 2f
                val dy = (hPx - srcBmp.height * scale) / 2f
                val matrix = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(dx, dy)
                }
                shader.setLocalMatrix(matrix)
                bgPaint.shader = shader
                canvas.drawRoundRect(rect, rPx, rPx, bgPaint)
            }
            drawable != null && style.logoTintable -> {
                bgPaint.color = style.badgeBgColor.toInt()
                canvas.drawRoundRect(rect, rPx, rPx, bgPaint)
                val padX = (wPx * 0.14f).toInt()
                val padY = (hPx * 0.18f).toInt()
                val availW = (wPx - padX * 2).coerceAtLeast(1)
                val availH = (hPx - padY * 2).coerceAtLeast(1)
                val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: availW
                val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: availH
                val scale = min(availW.toFloat() / iw, availH.toFloat() / ih)
                val dw = (iw * scale).toInt()
                val dh = (ih * scale).toInt()
                val left = (wPx - dw) / 2
                val top = (hPx - dh) / 2
                drawable.setTint(style.badgeTextColor.toInt())
                drawable.setBounds(left, top, left + dw, top + dh)
                drawable.draw(canvas)
            }
            drawable != null -> {
                bgPaint.color = Color.WHITE
                canvas.drawRoundRect(rect, rPx, rPx, bgPaint)
                val padX = (wPx * 0.12f).toInt()
                val padY = (hPx * 0.16f).toInt()
                val availW = (wPx - padX * 2).coerceAtLeast(1)
                val availH = (hPx - padY * 2).coerceAtLeast(1)
                val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: availW
                val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: availH
                val scale = min(availW.toFloat() / iw, availH.toFloat() / ih)
                val dw = (iw * scale).toInt()
                val dh = (ih * scale).toInt()
                val left = (wPx - dw) / 2
                val top = (hPx - dh) / 2
                drawable.setBounds(left, top, left + dw, top + dh)
                drawable.draw(canvas)
            }
            else -> {
                bgPaint.color = style.badgeBgColor.toInt()
                canvas.drawRoundRect(rect, rPx, rPx, bgPaint)
                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = style.badgeTextColor.toInt()
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textSize = hPx * 0.38f
                }
                val fm = txtPaint.fontMetrics
                canvas.drawText(
                    style.badgeText.take(6),
                    wPx / 2f,
                    (hPx / 2f) - (fm.ascent + fm.descent) / 2f,
                    txtPaint
                )
            }
        }
        return bmp
    }

    private fun drawableToBitmap(drawable: Drawable, width: Int, height: Int): Bitmap {
        val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: width
        val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: height
        val bmp = Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawable.setBounds(0, 0, iw, ih)
        drawable.draw(c)
        return bmp
    }
}
