// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class NewsDetailActivity : Activity() {
    private lateinit var item: NewsItem
    private lateinit var saveButton: TextView
    private val ink = Color.rgb(19, 30, 55)
    private val muted = Color.rgb(104, 119, 142)
    private val accent = Color.rgb(187, 39, 61)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        item = NewsItem(
            intent.getStringExtra("title") ?: "",
            intent.getStringExtra("source") ?: "",
            intent.getStringExtra("link") ?: "",
            intent.getStringExtra("description") ?: "",
            intent.getStringExtra("published") ?: ""
        )
        window.statusBarColor = Color.rgb(18, 30, 54)
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        val toolbar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(16), dp(8))
            setBackgroundColor(Color.rgb(18, 30, 54))
        }
        toolbar.addView(TextView(this).apply {
            text = "‹"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = "वापस"
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        toolbar.addView(TextView(this).apply {
            text = "खबर का विवरण"
            textSize = 17f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        saveButton = TextView(this).apply {
            textSize = 23f
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
            contentDescription = "खबर सेव करें"
            setOnClickListener { toggleSaved() }
        }
        toolbar.addView(saveButton)
        val shareButton = TextView(this).apply {
            text = "↗"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(8), 0, 0, 0)
            contentDescription = "खबर शेयर करें"
            setOnClickListener { shareArticle() }
        }
        toolbar.addView(shareButton)
        screen.addView(toolbar)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(24))
        }
        val category = intent.getStringExtra("category").orEmpty()
        if (category.isNotBlank()) {
            content.addView(TextView(this).apply {
                text = category.uppercase()
                textSize = 12f
                setTextColor(accent)
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.06f
            })
        }
        content.addView(TextView(this).apply {
            text = item.title
            textSize = 25f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(10), 0, dp(14))
        })
        val meta = listOf(item.source, item.published).filter { it.isNotBlank() }.joinToString("  •  ")
        content.addView(TextView(this).apply {
            text = meta.ifBlank { "सार्वजनिक समाचार फ़ीड" }
            textSize = 13f
            setTextColor(muted)
        })

        content.addView(TextView(this).apply {
            text = "पूरी खबर और सभी विवरण मूल प्रकाशक की वेबसाइट पर उपलब्ध हैं। DVA News केवल शीर्षक और स्रोत जानकारी दिखाता है।"
            textSize = 15f
            setTextColor(muted)
            setPadding(dp(2), dp(24), dp(2), dp(10))
        })
        content.addView(actionButton("प्रकाशक की पूरी खबर पढ़ें", true) { openArticle() },
            LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(8) })
        content.addView(actionButton("खबर से पोस्टर बनाएँ", false) { createPoster() },
            LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        val scroll = ScrollView(this).apply { addView(content) }
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(screen)

        updateSaveButton()
    }

    private fun actionButton(label: String, primary: Boolean, action: () -> Unit) =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (primary) Color.WHITE else ink)
            background = GradientDrawable().apply {
                setColor(if (primary) accent else Color.WHITE)
                cornerRadius = dp(13).toFloat()
                if (!primary) setStroke(dp(1), Color.rgb(220, 226, 236))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    private fun updateSaveButton() {
        val saved = NewsBookmarks.contains(this, item.link)
        saveButton.text = if (saved) "★" else "☆"
        saveButton.setTextColor(if (saved) Color.rgb(255, 213, 106) else Color.WHITE)
    }

    private fun toggleSaved() {
        val saved = NewsBookmarks.toggle(this, item.link)
        updateSaveButton()
        Toast.makeText(this, if (saved) "सेव की गई खबरों में जोड़ा" else "सेव की गई खबरों से हटाया", Toast.LENGTH_SHORT).show()
    }

    private fun shareArticle() {
        val shareText = listOf(item.title, item.link).filter { it.isNotBlank() }.joinToString("\n")
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }, "खबर शेयर करें"))
    }

    private fun openArticle() {
        if (item.link.isBlank()) {
            Toast.makeText(this, "मूल खबर का लिंक उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)))
        } catch (_: Exception) {
            Toast.makeText(this, "लिंक नहीं खुला", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createPoster() {
        startActivity(Intent(this, PosterActivity::class.java)
            .putExtra("title", item.title)
            .putExtra("source", item.source)
            .putExtra("category", intent.getStringExtra("category").orEmpty())
            .putExtra("description", item.description)
            .putExtra("published", item.published)
            .putExtra("link", item.link))
    }
}
