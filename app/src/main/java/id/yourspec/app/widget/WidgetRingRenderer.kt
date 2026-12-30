package id.yourspec.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import id.yourspec.app.data.util.DeviceBrandStyle
import kotlin.math.min

/**
 * Renders crisp anti-aliased battery icons, segmented memory/storage bars,
 * and rounded brand logo badges into Bitmaps for RemoteViews home-screen widgets.
 */
object WidgetRingRenderer {

    /**
     * Renders a clean horizontal battery icon with terminal nub, rounded fill level,
     * and optional charging bolt overlay.
     */
    fun renderHorizontalBatteryIcon(
        context: Context,
        percent: Int,
        isCharging: Boolean,
        fillColor: Int,
        shellColor: Int,
        trackColor: Int,
        widthDp: Float = 56f,
        heightDp: Float = 28f
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val wPx = (widthDp * density).toInt().coerceAtLeast(48)
        val hPx = (heightDp * density).toInt().coerceAtLeast(24)

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePx = (1.8f * density)
        val capW = 4.0f * density
        val capGap = 2.0f * density
        val bodyRight = wPx - capW - capGap - strokePx / 2f
        val bodyRect = RectF(strokePx / 2f, strokePx / 2f, bodyRight, hPx - strokePx / 2f)
        val bodyRadius = hPx * 0.24f

        // Subtle inner track
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(bodyRect, bodyRadius, bodyRadius, trackPaint)

        // Inner fill level
        val clamped = percent.coerceIn(0, 100)
        val innerPad = 3.0f * density
        val innerLeft = bodyRect.left + innerPad
        val innerTop = bodyRect.top + innerPad
        val innerRight = bodyRect.right - innerPad
        val innerBottom = bodyRect.bottom - innerPad
        val availW = (innerRight - innerLeft).coerceAtLeast(1f)
        val fillW = (availW * clamped / 100f).coerceAtLeast(if (clamped > 0) innerPad * 1.4f else 0f)
        if (fillW > 0f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            val fillRect = RectF(innerLeft, innerTop, (innerLeft + fillW).coerceAtMost(innerRight), innerBottom)
            val fillRadius = (innerBottom - innerTop) * 0.22f
            canvas.drawRoundRect(fillRect, fillRadius, fillRadius, fillPaint)
        }

        // Crisp outer shell border
        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = shellColor
        }
        canvas.drawRoundRect(bodyRect, bodyRadius, bodyRadius, shellPaint)

        // Terminal nub on the right
        val capH = hPx * 0.42f
        val capTop = (hPx - capH) / 2f
        val capRect = RectF(bodyRect.right + capGap, capTop, wPx.toFloat() - 0.5f, capTop + capH)
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = shellColor
        }
        canvas.drawRoundRect(capRect, capW * 0.45f, capW * 0.45f, capPaint)

        // Charging bolt overlay centered inside battery body
        if (isCharging) {
            val cx = bodyRect.centerX()
            val cy = bodyRect.centerY()
            val bh = (innerBottom - innerTop) * 0.78f
            val bw = bh * 0.62f
            val path = Path().apply {
                moveTo(cx + bw * 0.14f, cy - bh * 0.50f)
                lineTo(cx - bw * 0.42f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.02f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.14f, cy + bh * 0.50f)
                lineTo(cx + bw * 0.42f, cy - bh * 0.06f)
                lineTo(cx + bw * 0.02f, cy - bh * 0.06f)
                close()
            }
            val boltOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.0f * density
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(165, 16, 20, 26)
            }
            val boltFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            canvas.drawPath(path, boltOutline)
            canvas.drawPath(path, boltFill)
        }

        return bmp
    }

    /**
     * Renders a compact vertical battery icon for narrow side-by-side layouts (4x1 & 2x1).
     */
    fun renderVerticalBatteryIcon(
        context: Context,
        percent: Int,
        isCharging: Boolean,
        fillColor: Int,
        shellColor: Int,
        trackColor: Int,
        widthDp: Float = 24f,
        heightDp: Float = 38f
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val wPx = (widthDp * density).toInt().coerceAtLeast(24)
        val hPx = (heightDp * density).toInt().coerceAtLeast(36)

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePx = 1.6f * density
        val capH = 3.2f * density
        val capGap = 1.6f * density
        val bodyTop = capH + capGap + strokePx / 2f
        val bodyRect = RectF(strokePx / 2f, bodyTop, wPx - strokePx / 2f, hPx - strokePx / 2f)
        val bodyRadius = wPx * 0.22f

        // Terminal nub on top
        val capW = wPx * 0.44f
        val capLeft = (wPx - capW) / 2f
        val capRect = RectF(capLeft, 0.5f, capLeft + capW, capH)
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = shellColor
        }
        canvas.drawRoundRect(capRect, capH * 0.45f, capH * 0.45f, capPaint)

        // Track
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(bodyRect, bodyRadius, bodyRadius, trackPaint)

        // Fill from bottom up
        val clamped = percent.coerceIn(0, 100)
        val innerPad = 2.6f * density
        val innerLeft = bodyRect.left + innerPad
        val innerRight = bodyRect.right - innerPad
        val innerTop = bodyRect.top + innerPad
        val innerBottom = bodyRect.bottom - innerPad
        val availH = (innerBottom - innerTop).coerceAtLeast(1f)
        val fillH = (availH * clamped / 100f).coerceAtLeast(if (clamped > 0) innerPad * 1.4f else 0f)
        if (fillH > 0f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            val fillRect = RectF(innerLeft, (innerBottom - fillH).coerceAtLeast(innerTop), innerRight, innerBottom)
            canvas.drawRoundRect(fillRect, (innerRight - innerLeft) * 0.18f, (innerRight - innerLeft) * 0.18f, fillPaint)
        }

        // Shell border
        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = shellColor
        }
        canvas.drawRoundRect(bodyRect, bodyRadius, bodyRadius, shellPaint)

        if (isCharging) {
            val cx = bodyRect.centerX()
            val cy = bodyRect.centerY()
            val bh = availH * 0.56f
            val bw = bh * 0.62f
            val path = Path().apply {
                moveTo(cx + bw * 0.14f, cy - bh * 0.50f)
                lineTo(cx - bw * 0.42f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.02f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.14f, cy + bh * 0.50f)
                lineTo(cx + bw * 0.42f, cy - bh * 0.06f)
                lineTo(cx + bw * 0.02f, cy - bh * 0.06f)
                close()
            }
            val boltOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * density
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(165, 16, 20, 26)
            }
            val boltFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            canvas.drawPath(path, boltOutline)
            canvas.drawPath(path, boltFill)
        }

        return bmp
    }

    /**
     * Renders a crisp segmented horizontal bar (e.g., for Memory / Storage utilization)
     * with clean rounded blocks that look far more intuitive than circular rings.
     */
    fun renderSegmentedBar(
        context: Context,
        percent: Int,
        activeColor: Int,
        trackColor: Int,
        widthDp: Float = 84f,
        heightDp: Float = 10f,
        segments: Int = 10
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val wPx = (widthDp * density).toInt().coerceAtLeast(60)
        val hPx = (heightDp * density).toInt().coerceAtLeast(8)

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val clamped = percent.coerceIn(0, 100)
        val gap = 2.0f * density
        val segW = (wPx - gap * (segments - 1)) / segments.toFloat()
        val radius = (hPx * 0.36f).coerceAtMost(segW * 0.4f)
        val filledCount = ((clamped / 100f) * segments).toInt().coerceIn(0, segments)
        val partial = ((clamped / 100f) * segments) - filledCount

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = activeColor
        }

        for (i in 0 until segments) {
            val left = i * (segW + gap)
            val rect = RectF(left, 0f, left + segW, hPx.toFloat())
            canvas.drawRoundRect(rect, radius, radius, trackPaint)
            when {
                i < filledCount -> canvas.drawRoundRect(rect, radius, radius, activePaint)
                i == filledCount && partial > 0.12f -> {
                    val clip = RectF(left, 0f, left + segW * partial, hPx.toFloat())
                    canvas.save()
                    canvas.clipRect(clip)
                    canvas.drawRoundRect(rect, radius, radius, activePaint)
                    canvas.restore()
                }
            }
        }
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
