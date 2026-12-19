// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/** Draws a 1080px-wide news poster, scaled by [scale] (2f = 2160px wide). */
object PosterRenderer {
    const val DISCLAIMER = "Article text may be edited for this poster. Review the source and reuse terms above before sharing."

    private fun tp(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun layout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.25f)
            .build()

    private fun drawLayout(canvas: Canvas, value: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        value.draw(canvas)
        canvas.restore()
    }

    fun render(
        headline: String,
        points: List<String>,
        source: String,
        category: String,
        photo: Bitmap?,
        owner: String,
        scale: Float = 2f
    ): Bitmap {
        val red = Color.parseColor("#B3001B")
        val headlineLayout = layout(headline, tp(50f, Color.parseColor("#0E0E0E"), true), 940)
        val bodyText = points.filter { it.isNotBlank() }.joinToString("\n\n")
            .ifBlank { "इस लेख का विस्तृत विवरण उपलब्ध नहीं है।" }
        val bodyLayout = layout(bodyText, tp(32f, Color.parseColor("#1B1B1B"), false), 936)
        val sourceLayout = source.takeIf { it.isNotBlank() }
            ?.let { layout("स्रोत: $it", tp(28f, red, true), 976) }
        val footer = if (owner.isBlank()) "© DailyVibesAdda" else "© DailyVibesAdda • $owner"
        val disclaimerLayout = layout(DISCLAIMER, tp(18f, Color.parseColor("#444444"), false), 976)
        val cardTop = 770f
        val cardHeight = headlineLayout.height + 60f
        val bodyTop = cardTop + cardHeight + 44f
        val sourceTop = bodyTop + bodyLayout.height + 42f
        val footerTop = sourceTop + (sourceLayout?.height ?: 0) + if (sourceLayout == null) 0f else 22f
        val disclaimerTop = footerTop + 84f
        val posterHeight = maxOf(1920f, disclaimerTop + disclaimerLayout.height + 48f)
        val bmp = Bitmap.createBitmap((1080 * scale).toInt(), (posterHeight * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        c.drawColor(Color.parseColor("#F4F1EA"))

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = red
        c.drawRect(0f, 90f, 1080f, 190f, fill)
        fill.color = Color.WHITE
        c.drawCircle(96f, 140f, 36f, fill)
        val logoPaint = tp(26f, red, true)
        c.drawText("DVA", 96f - logoPaint.measureText("DVA") / 2, 150f, logoPaint)
        c.drawText("DailyVibesAdda", 150f, 154f, tp(40f, Color.WHITE, true))
        if (category.isNotBlank()) {
            val categoryPaint = tp(28f, red, true)
            val categoryWidth = categoryPaint.measureText(category) + 44
            fill.color = Color.WHITE
            c.drawRoundRect(1032f - categoryWidth, 108f, 1032f, 172f, 8f, 8f, fill)
            c.drawText(category, 1032f - categoryWidth + 22, 150f, categoryPaint)
        }

        val hero = RectF(0f, 190f, 1080f, 800f)
        if (photo != null) {
            val imageScale = maxOf(hero.width() / photo.width, hero.height() / photo.height)
            val width = photo.width * imageScale
            val height = photo.height * imageScale
            c.save()
            c.clipRect(hero)
            c.drawBitmap(
                photo, null,
                RectF(hero.centerX() - width / 2, hero.centerY() - height / 2,
                    hero.centerX() + width / 2, hero.centerY() + height / 2),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            c.restore()
        } else {
            fill.shader = LinearGradient(
                0f, 190f, 1080f, 800f,
                Color.parseColor("#111845"), red, Shader.TileMode.CLAMP
            )
            c.drawRect(hero, fill)
            fill.shader = null
            drawLayout(c, layout(category, tp(150f, Color.parseColor("#33FFFFFF"), true), 1000), 40f, 420f)
        }

        fill.color = Color.parseColor("#33000000")
        c.drawRect(52f, cardTop + 8, 1032f, cardTop + cardHeight + 8, fill)
        fill.color = Color.WHITE
        c.drawRect(48f, cardTop, 1032f, cardTop + cardHeight, fill)
        fill.color = red
        c.drawRect(48f, cardTop, 62f, cardTop + cardHeight, fill)
        drawLayout(c, headlineLayout, 88f, cardTop + 28f)
        drawLayout(c, bodyLayout, 92f, bodyTop)
        if (sourceLayout != null) drawLayout(c, sourceLayout, 52f, sourceTop)

        fill.color = Color.parseColor("#111111")
        c.drawRect(0f, footerTop, 1080f, footerTop + 68f, fill)
        c.drawText(footer, 52f, footerTop + 46f, tp(26f, Color.WHITE, true))
        drawLayout(c, disclaimerLayout, 52f, disclaimerTop)
        return bmp
    }
}
