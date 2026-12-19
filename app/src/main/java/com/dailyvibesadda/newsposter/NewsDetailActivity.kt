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
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class NewsDetailActivity : Activity() {
    private lateinit var item: NewsItem
    private lateinit var summary: TextView
    private lateinit var summaryStatus: TextView
    private lateinit var articleStatus: TextView
    private lateinit var articleWebView: WebView
    private lateinit var browserButton: TextView
    private lateinit var posterButton: TextView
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
        toolbar.addView(TextView(this).apply {
            text = "↻"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = "लेख रीफ़्रेश करें"
            setOnClickListener { loadArticle() }
        }, LinearLayout.LayoutParams(dp(40), dp(48)))
        saveButton = TextView(this).apply {
            textSize = 23f
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
            contentDescription = "खबर सेव करें"
            setOnClickListener { toggleSaved() }
        }
        toolbar.addView(saveButton)
        toolbar.addView(TextView(this).apply {
            text = "↗"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(8), 0, 0, 0)
            contentDescription = "खबर शेयर करें"
            setOnClickListener { shareArticle() }
        })
        screen.addView(toolbar)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(8))
        }
        val category = intent.getStringExtra("category").orEmpty()
        if (category.isNotBlank()) {
            header.addView(TextView(this).apply {
                text = category.uppercase()
                textSize = 12f
                setTextColor(accent)
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.06f
            })
        }
        header.addView(TextView(this).apply {
            text = item.title
            textSize = 22f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 4
            setPadding(0, dp(7), 0, dp(7))
        })
        val meta = listOf(item.source, item.published).filter { it.isNotBlank() }.joinToString("  •  ")
        header.addView(TextView(this).apply {
            text = meta.ifBlank { "सार्वजनिक समाचार फ़ीड" }
            textSize = 12f
            setTextColor(muted)
        })

        val detailCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(231, 235, 242))
            }
        }
        detailCard.addView(TextView(this).apply {
            text = "खबर का सार"
            textSize = 14f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
        })
        summaryStatus = TextView(this).apply {
            text = "प्रकाशक से उपलब्ध अतिरिक्त जानकारी देखी जा रही है…"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(3), 0, dp(4))
        }
        detailCard.addView(summaryStatus)
        summary = TextView(this).apply {
            text = NewsRepo.cleanText(item.description).ifBlank {
                "इस खबर के लिए RSS फ़ीड में अलग सारांश उपलब्ध नहीं है।"
            }
            textSize = 14f
            setTextColor(Color.rgb(55, 67, 87))
            setLineSpacing(dp(2).toFloat(), 1f)
            maxLines = 4
        }
        detailCard.addView(summary)
        header.addView(detailCard, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
        })
        articleStatus = TextView(this).apply {
            text = "प्रकाशक का पूरा लेख ऐप में लोड हो रहा है…"
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(18), dp(7), dp(18), dp(5))
        }
        screen.addView(header)
        screen.addView(articleStatus)

        articleWebView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest
                ): Boolean = request.url.scheme != "https"

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    articleStatus.text = "प्रकाशक का पूरा लेख ऐप में लोड हो रहा है…"
                    browserButton.visibility = View.GONE
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    articleStatus.text = "पूरी रिपोर्ट • ${item.source.ifBlank { "मूल प्रकाशक" }}"
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) showArticleLoadError()
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true &&
                        errorResponse?.statusCode?.let { it >= 400 } == true
                    ) showArticleLoadError()
                }
            }
        }
        screen.addView(articleWebView, LinearLayout.LayoutParams(-1, 0, 1f))

        browserButton = actionButton("ब्राउज़र में खोलें") { openArticle() }.apply {
            visibility = View.GONE
        }
        screen.addView(browserButton, LinearLayout.LayoutParams(-1, dp(46)).apply {
            setMargins(dp(18), dp(6), dp(18), dp(6))
        })
        posterButton = actionButton("खबर से पोस्टर बनाएँ") { createPoster() }.apply {
            visibility = if (AdminAuth.isAdmin) View.VISIBLE else View.GONE
        }
        screen.addView(posterButton, LinearLayout.LayoutParams(-1, dp(50)).apply {
            setMargins(dp(18), dp(6), dp(18), dp(10))
        })
        setContentView(screen)

        updateSaveButton()
        loadPublisherSummary()
        loadArticle()
    }

    override fun onResume() {
        super.onResume()
        if (::posterButton.isInitialized) {
            posterButton.visibility = if (AdminAuth.isAdmin) View.VISIBLE else View.GONE
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::articleWebView.isInitialized && articleWebView.canGoBack()) {
            articleWebView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::articleWebView.isInitialized) {
            articleWebView.stopLoading()
            articleWebView.destroy()
        }
        super.onDestroy()
    }

    private fun actionButton(label: String, action: () -> Unit) =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ink)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), Color.rgb(220, 226, 236))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    private fun loadArticle() {
        val uri = runCatching { Uri.parse(item.link) }.getOrNull()
        if (uri == null || uri.scheme != "https") {
            showArticleLoadError()
            return
        }
        browserButton.visibility = View.GONE
        articleStatus.text = "प्रकाशक का पूरा लेख ऐप में लोड हो रहा है…"
        articleWebView.loadUrl(uri.toString())
    }

    private fun showArticleLoadError() {
        articleStatus.text = "प्रकाशक का लेख लोड नहीं हुआ। कुछ साइटें ऐप के भीतर पढ़ने की अनुमति नहीं देतीं।"
        browserButton.visibility = View.VISIBLE
    }

    private fun loadPublisherSummary() {
        if (item.link.isBlank() || Uri.parse(item.link).scheme != "https") {
            summaryStatus.text = "मूल रिपोर्ट का लिंक उपलब्ध नहीं है"
            return
        }
        Thread {
            val detailed = NewsRepo.fetchDetails(item)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val text = NewsRepo.cleanText(detailed.description)
                if (text.isNotBlank()) {
                    summary.text = text
                    summaryStatus.text = "उपलब्ध रिपोर्ट विवरण"
                } else {
                    summaryStatus.text = "फ़ीड में उपलब्ध सारांश"
                }
            }
        }.start()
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
        if (!AdminAuth.isAdmin) {
            posterButton.visibility = View.GONE
            Toast.makeText(this, "पोस्टर केवल Admin बना सकते हैं", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, PosterActivity::class.java)
            .putExtra("title", item.title)
            .putExtra("source", item.source)
            .putExtra("category", intent.getStringExtra("category").orEmpty())
            .putExtra("description", item.description)
            .putExtra("published", item.published)
            .putExtra("link", item.link))
    }
}
