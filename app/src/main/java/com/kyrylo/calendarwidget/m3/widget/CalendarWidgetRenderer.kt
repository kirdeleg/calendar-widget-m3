package com.kyrylo.calendarwidget.m3.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.kyrylo.calendarwidget.m3.data.model.IndicatorColorMode
import com.kyrylo.calendarwidget.m3.data.model.IndicatorStyle
import com.kyrylo.calendarwidget.m3.data.model.TodayMarkerShape
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * High-DPI Canvas renderer for crisp M3 Expressive shapes, gift icons (🎁),
 * event indicator strips, and header action buttons inside Jetpack Glance.
 */
object CalendarWidgetRenderer {

    private fun dpToPx(context: Context, dp: Float): Float {
        return dp * context.resources.displayMetrics.density
    }

    /**
     * Renders the M3 Expressive "Today" highlight badge (Circle, Squircle, or 8-sided Cookie)
     * with generous inner breathing room around the date digits.
     */
    fun renderTodayBadge(
        context: Context,
        sizeDp: Float,
        shape: TodayMarkerShape,
        fillColor: Int,
        canvasHeightDp: Float = sizeDp,
        centerYOffsetDp: Float = 0f,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val widthPx = (sizeDp * density).roundToInt().coerceAtLeast(36)
        val heightPx = (canvasHeightDp * density).roundToInt().coerceAtLeast(widthPx)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }

        val shapeSizePx = (sizeDp * density).coerceAtMost(min(widthPx, heightPx).toFloat())
        val pad = shapeSizePx * 0.025f
        val cx = widthPx / 2f
        val cy = (heightPx / 2f + centerYOffsetDp * density)
            .coerceIn(shapeSizePx / 2f, heightPx - shapeSizePx / 2f)

        when (shape) {
            TodayMarkerShape.CIRCLE -> {
                val radius = (shapeSizePx / 2f) - pad
                canvas.drawCircle(cx, cy, radius, paint)
            }

            TodayMarkerShape.SQUIRCLE -> {
                val half = (shapeSizePx / 2f) - pad
                val corner = shapeSizePx * 0.34f
                canvas.drawRoundRect(RectF(cx - half, cy - half, cx + half, cy + half), corner, corner, paint)
            }

            TodayMarkerShape.COOKIE -> {
                val polygon = RoundedPolygon.star(
                    numVerticesPerRadius = 8,
                    radius = 1f,
                    innerRadius = 0.89f,
                    rounding = CornerRounding(radius = 0.28f),
                )
                drawNormalizedPolygonCentered(canvas, polygon, cx, cy, shapeSizePx - pad * 2f, paint)
            }
        }
        return bitmap
    }

    /**
     * Renders the hamburger menu icon (`☰`), clean & unboxed for Month Classic M3
     * or inside a soft expressive pill for M3 Expressive.
     */
    fun renderMenuButton(
        context: Context,
        sizeDp: Float,
        iconColor: Int,
        containerColor: Int?,
    ): Bitmap {
        val px = dpToPx(context, sizeDp).roundToInt().coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hasContainer = containerColor != null
        if (hasContainer) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = containerColor!!
                style = Paint.Style.FILL
            }
            val r = px * 0.38f
            canvas.drawRoundRect(RectF(1f, 1f, px - 1f, px - 1f), r, r, bgPaint)
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.STROKE
            strokeWidth = px * if (hasContainer) 0.062f else 0.068f
            strokeCap = Paint.Cap.ROUND
        }
        val inset = if (hasContainer) 0.27f else 0.16f
        val left = px * inset
        val right = px * (1f - inset)
        val cy = px * 0.50f
        val gap = px * if (hasContainer) 0.14f else 0.175f
        canvas.drawLine(left, cy - gap, right, cy - gap, strokePaint)
        canvas.drawLine(left, cy, right, cy, strokePaint)
        canvas.drawLine(left, cy + gap, right, cy + gap, strokePaint)

        return bitmap
    }

    /**
     * Renders the prominent `+` Add Event FAB:
     * - Large crisp circle with subtle elevation shadow for Month Classic M3 / AMOLED (overlapping header)
     * - Expressive scalloped Cookie/Wave ("Хвиля") shape for all inline header themes!
     */
    fun renderAddFab(
        context: Context,
        sizeDp: Float,
        bgColor: Int,
        iconColor: Int,
        circular: Boolean,
        withShadow: Boolean,
    ): Bitmap {
        val px = dpToPx(context, sizeDp).roundToInt().coerceAtLeast(44)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val margin = if (withShadow) px * 0.08f else px * 0.02f
        val rect = RectF(margin, margin, px - margin, px - margin)

        val cookiePolygon = if (!circular) {
            RoundedPolygon.star(
                numVerticesPerRadius = 8,
                radius = 1f,
                innerRadius = 0.87f,
                rounding = CornerRounding(radius = 0.28f),
            )
        } else {
            null
        }

        if (withShadow) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(0x000000, 62)
                style = Paint.Style.FILL
            }
            val shadowOffsetY = px * 0.045f
            if (circular) {
                val shadowRect = RectF(rect.left, rect.top + shadowOffsetY, rect.right, rect.bottom + shadowOffsetY)
                canvas.drawOval(shadowRect, shadowPaint)
            } else {
                drawNormalizedPolygonCentered(
                    canvas = canvas,
                    polygon = cookiePolygon!!,
                    cx = rect.centerX(),
                    cy = rect.centerY() + shadowOffsetY,
                    targetSizePx = rect.width(),
                    paint = shadowPaint,
                )
            }
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        if (circular) {
            canvas.drawOval(rect, bgPaint)
        } else {
            drawNormalizedPolygonCentered(
                canvas = canvas,
                polygon = cookiePolygon!!,
                cx = rect.centerX(),
                cy = rect.centerY(),
                targetSizePx = rect.width(),
                paint = bgPaint,
            )
        }

        val plusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.STROKE
            strokeWidth = rect.width() * if (circular) 0.056f else 0.066f
            strokeCap = Paint.Cap.ROUND
        }
        val cx = rect.centerX()
        val cy = rect.centerY()
        val arm = rect.width() * if (circular) 0.21f else 0.195f
        canvas.drawLine(cx - arm, cy, cx + arm, cy, plusPaint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, plusPaint)

        return bitmap
    }

    /**
     * Renders the crisp indicator strip tightly hugging the day number above it:
     * signature birthday gift icon (🎁) + up to 4 clearly legible colored event dots or M3 bars.
     * On [isToday], uses high-contrast colors against [WidgetPalette.todayBg] so the gift icon
     * and dots remain crystal clear inside the Today highlight.
     */
    fun renderDayIndicators(
        context: Context,
        hasBirthday: Boolean,
        eventColors: List<Int>,
        indicatorStyle: IndicatorStyle,
        colorMode: IndicatorColorMode,
        palette: WidgetPalette,
        dimmed: Boolean,
        isToday: Boolean = false,
    ): Bitmap? {
        if (!hasBirthday && eventColors.isEmpty()) return null

        val widthDp = 38f
        val heightDp = 9f
        val scale = context.resources.displayMetrics.density.coerceIn(1.5f, 3.5f)
        val w = (widthDp * scale).roundToInt().coerceAtLeast(52)
        val h = (heightDp * scale).roundToInt().coerceAtLeast(15)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val alphaFactor = if (dimmed) 0.62f else 1f
        val maxDots = if (hasBirthday) 3 else 4
        val resolvedColors = eventColors.take(maxDots).mapIndexed { idx, original ->
            val base = when (colorMode) {
                IndicatorColorMode.CALENDAR_COLORS -> original
                IndicatorColorMode.DYNAMIC_M3 -> palette.dynamicDotColors[idx % palette.dynamicDotColors.size]
            }
            val contrasted = if (isToday) {
                val contrast = ColorUtils.calculateContrast(
                    ColorUtils.setAlphaComponent(base, 255),
                    ColorUtils.setAlphaComponent(palette.todayBg, 255),
                )
                if (contrast < 2.8) palette.todayText else base
            } else {
                base
            }
            applyAlphaFactor(contrasted, alphaFactor)
        }

        val giftSize = h * 0.88f
        val dotRadius = h * 0.26f
        val barWidth = h * 0.92f
        val barHeight = h * 0.34f
        val gap = h * 0.28f

        val dotItemWidth = if (indicatorStyle == IndicatorStyle.DOTS) dotRadius * 2f else barWidth
        var totalWidth = 0f
        if (hasBirthday) totalWidth += giftSize
        if (resolvedColors.isNotEmpty()) {
            totalWidth += resolvedColors.size * dotItemWidth + (resolvedColors.size - 1) * gap
            if (hasBirthday) totalWidth += gap
        }

        val fitScale = if (totalWidth > w - 2f) (w - 2f) / totalWidth else 1f
        val scaledTotal = totalWidth * fitScale
        var x = (w - scaledTotal) / 2f
        val cy = h * 0.45f

        if (hasBirthday) {
            val gSize = giftSize * fitScale
            val rawGift = if (isToday) palette.todayText else palette.giftColor
            val giftColor = applyAlphaFactor(rawGift, alphaFactor)
            drawGiftBoxIcon(canvas, x, (cy - gSize / 2f).coerceAtLeast(0f), gSize, giftColor)
            x += gSize + gap * fitScale
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        resolvedColors.forEach { color ->
            paint.color = color
            if (indicatorStyle == IndicatorStyle.DOTS) {
                val r = dotRadius * fitScale
                canvas.drawCircle(x + r, cy, r, paint)
                x += (r * 2f) + gap * fitScale
            } else {
                val bw = barWidth * fitScale
                val bh = barHeight * fitScale
                canvas.drawRoundRect(
                    RectF(x, cy - bh / 2f, x + bw, cy + bh / 2f),
                    bh / 2f,
                    bh / 2f,
                    paint,
                )
                x += bw + gap * fitScale
            }
        }

        return bitmap
    }

    private fun drawGiftBoxIcon(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        color: Int,
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val bowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.13f).coerceAtLeast(1.4f)
            strokeCap = Paint.Cap.ROUND
        }

        val cx = left + size / 2f
        val ribbonHalf = size * 0.085f
        val corner = size * 0.10f

        val bowY = top + size * 0.17f
        val loopR = size * 0.135f
        canvas.drawCircle(cx - loopR * 0.95f, bowY, loopR, bowPaint)
        canvas.drawCircle(cx + loopR * 0.95f, bowY, loopR, bowPaint)

        val lidTop = top + size * 0.28f
        val lidBottom = top + size * 0.48f
        canvas.drawRoundRect(RectF(left + size * 0.04f, lidTop, cx - ribbonHalf, lidBottom), corner, corner, fillPaint)
        canvas.drawRoundRect(RectF(cx + ribbonHalf, lidTop, left + size * 0.96f, lidBottom), corner, corner, fillPaint)

        val bodyTop = top + size * 0.54f
        val bodyBottom = top + size * 0.96f
        canvas.drawRoundRect(RectF(left + size * 0.10f, bodyTop, cx - ribbonHalf, bodyBottom), corner, corner, fillPaint)
        canvas.drawRoundRect(RectF(cx + ribbonHalf, bodyTop, left + size * 0.90f, bodyBottom), corner, corner, fillPaint)
    }

    private fun drawNormalizedPolygonCentered(
        canvas: Canvas,
        polygon: RoundedPolygon,
        cx: Float,
        cy: Float,
        targetSizePx: Float,
        paint: Paint,
    ) {
        val path = polygon.toPath()
        val bounds = RectF()
        path.computeBounds(bounds, true)
        val scale = min(targetSizePx / bounds.width(), targetSizePx / bounds.height())
        val matrix = Matrix().apply {
            postTranslate(-bounds.centerX(), -bounds.centerY())
            postScale(scale, scale)
            postTranslate(cx, cy)
        }
        path.transform(matrix)
        canvas.drawPath(path, paint)
    }

    private fun applyAlphaFactor(argb: Int, factor: Float): Int {
        val origA = (argb ushr 24) and 0xFF
        val newA = (origA * factor).roundToInt().coerceIn(0, 255)
        return ColorUtils.setAlphaComponent(argb, newA)
    }
}
