// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/** Draws a 1080x1920 (9:16) news-style poster, scaled by [scale] (2f = 2160x3840). */
object PosterRenderer {
    const val DISCLAIMER = "This content is used under Section 52(1) (b) of the Indian Copyright Act which allows the use of copyrighted material for reporting current events, teaching, research, and news. We do not claim ownership; full credit goes to the original creator. The claims mentioned are based on circulating reports and have not been independently verified."

    private fun tp(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, w: Int, p: TextPaint, maxLines: Int = 10, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): Int {
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, w)
            .setAlignment(align).setLineSpacing(0f, 1.25f).setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        c.save(); c.translate(x, y); l.draw(c); c.restore()
        return l.height
    }

    fun render(headline: String, points: List<String>, source: String, category: String, photo: Bitmap?, owner: String, scale: Float = 2f): Bitmap {
        val bmp = Bitmap.createBitmap((1080 * scale).toInt(), (1920 * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.scale(scale, scale)
        val red = Color.parseColor("#B3001B")
        c.drawColor(Color.parseColor("#F4F1EA"))

        // Top bar + DVA logo
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = red; c.drawRect(0f, 90f, 1080f, 190f, fill)
        fill.color = Color.WHITE; c.drawCircle(96f, 140f, 36f, fill)
        c.drawText("DVA", 96f - tp(26f, red, true).measureText("DVA") / 2, 150f, tp(26f, red, true))
        c.drawText("DailyVibesAdda", 150f, 154f, tp(40f, Color.WHITE, true))
        if (category.isNotBlank()) {
            val cp = tp(28f, red, true); val cw = cp.measureText(category) + 44
            fill.color = Color.WHITE; c.drawRoundRect(1032f - cw, 108f, 1032f, 172f, 8f, 8f, fill)
            c.drawText(category, 1032f - cw + 22, 150f, cp)
        }

        // Hero photo (user-picked) or branded gradient
        val hero = RectF(0f, 190f, 1080f, 800f)
        if (photo != null) {
            val s = maxOf(hero.width() / photo.width, hero.height() / photo.height)
            val w = photo.width * s; val h = photo.height * s
            c.save(); c.clipRect(hero)
            c.drawBitmap(photo, null, RectF(hero.centerX() - w / 2, hero.centerY() - h / 2, hero.centerX() + w / 2, hero.centerY() + h / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            c.restore()
        } else {
            fill.shader = LinearGradient(0f, 190f, 1080f, 800f, Color.parseColor("#111845"), Color.parseColor("#B3001B"), Shader.TileMode.CLAMP)
            c.drawRect(hero, fill); fill.shader = null
            val big = tp(150f, Color.parseColor("#33FFFFFF"), true)
            text(c, category, 40f, 420f, 1000, big, 1, Layout.Alignment.ALIGN_CENTER)
        }

        // Headline card
        val hp = tp(50f, Color.parseColor("#0E0E0E"), true)
        val hl = StaticLayout.Builder.obtain(headline, 0, headline.length, hp, 940).setLineSpacing(0f, 1.3f).setMaxLines(4)
            .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        val cardTop = 770f; val cardH = hl.height + 60f
        fill.color = Color.parseColor("#33000000"); c.drawRect(52f, cardTop + 8, 1032f, cardTop + cardH + 8, fill)
        fill.color = Color.WHITE; c.drawRect(48f, cardTop, 1032f, cardTop + cardH, fill)
        fill.color = red; c.drawRect(48f, cardTop, 62f, cardTop + cardH, fill)
        c.save(); c.translate(88f, cardTop + 28f); hl.draw(c); c.restore()

        // Key points
        var y = cardTop + cardH + 44f
        val pp = tp(32f, Color.parseColor("#1B1B1B"), false)
        for (pt in points.filter { it.isNotBlank() }.take(6)) {
            fill.color = red; c.drawRect(52f, y + 14f, 68f, y + 30f, fill)
            val h = text(c, pt.trim(), 92f, y, 936, pp, 3)
            y += h + 18f
            if (y > 1560f) break
        }

        // Source + footer
        if (source.isNotBlank()) text(c, "स्रोत: $source", 52f, 1590f, 976, tp(28f, red, true), 1)
        fill.color = Color.parseColor("#111111"); c.drawRect(0f, 1652f, 1080f, 1720f, fill)
        val footer = if (owner.isBlank()) "© DailyVibesAdda" else "© DailyVibesAdda • $owner"
        c.drawText(footer, 52f, 1698f, tp(26f, Color.WHITE, true))
        text(c, DISCLAIMER, 52f, 1736f, 976, tp(18f, Color.parseColor("#444444"), false), 8)
        return bmp
    }
}
