// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val items = mutableListOf<NewsItem>()
    private val visibleItems = mutableListOf<NewsItem>()
    private lateinit var adapter: NewsAdapter
    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var savedButton: TextView
    private lateinit var refreshButton: TextView
    private lateinit var accountButton: TextView
    private lateinit var categoryRow: LinearLayout
    private var current = NewsRepo.categories.keys.first()
    private var savedOnly = false
    private var requestId = 0

    private val ink = Color.rgb(19, 30, 55)
    private val backgroundColor = Color.rgb(246, 248, 252)
    private val muted = Color.rgb(104, 119, 142)
    private val accent = Color.rgb(187, 39, 61)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = Color.rgb(18, 30, 54)
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(18), dp(16), dp(14))
            setBackgroundColor(Color.rgb(18, 30, 54))
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@MainActivity).apply {
                text = "DVA NEWS"
                setTextColor(Color.WHITE)
                textSize = 19f
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.04f
            })
            addView(TextView(this@MainActivity).apply {
                text = "ताज़ा खबरें, मूल स्रोतों से"
                setTextColor(Color.rgb(184, 197, 218))
                textSize = 12f
                setPadding(0, dp(3), 0, 0)
            })
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        refreshButton = toolButton("↻", "रीफ़्रेश")
        refreshButton.setOnClickListener { load(current) }
        header.addView(refreshButton)
        savedButton = toolButton("☆", "सेव")
        savedButton.setOnClickListener {
            savedOnly = !savedOnly
            updateSavedButton()
            applyFilter()
        }
        header.addView(savedButton)
        accountButton = toolButton("♙", "खाता")
        accountButton.setOnClickListener { openAccount() }
        header.addView(accountButton)
        val about = toolButton("⋯", "जानकारी")
        about.setOnClickListener { about() }
        header.addView(about)
        root.addView(header)

        search = EditText(this).apply {
            isSingleLine = true
            textSize = 15f
            setTextColor(ink)
            setHintTextColor(muted)
            hint = "खबर, विषय या स्रोत खोजें"
            compoundDrawablePadding = dp(10)
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(Color.WHITE, 14)
            elevation = dp(2).toFloat()
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(52)).apply {
            setMargins(dp(16), dp(16), dp(16), dp(12))
        })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { applyFilter() }
            override fun afterTextChanged(s: Editable?) {}
        })

        categoryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(2), dp(12), dp(8))
        }
        refreshCategories()
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryRow)
        })

        status = TextView(this).apply {
            setTextColor(muted)
            textSize = 13f
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        root.addView(status)

        adapter = NewsAdapter()
        val list = ListView(this).apply {
            this.adapter = this@MainActivity.adapter
            divider = null
            clipToPadding = false
            setPadding(dp(10), 0, dp(10), dp(10))
            setOnItemClickListener { _, _, position, _ -> openArticle(visibleItems[position]) }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        updateSavedButton()
        load(current)
    }

    override fun onResume() {
        super.onResume()
        if (::accountButton.isInitialized) updateAccountButton()
    }

    private fun toolButton(symbol: String, description: String) = TextView(this).apply {
        text = "$symbol\n$description"
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        textSize = 11f
        setPadding(dp(8), dp(4), dp(8), dp(4))
        contentDescription = description
        isClickable = true
        isFocusable = true
    }

    private fun rounded(color: Int, radiusDp: Int, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun refreshCategories() {
        categoryRow.removeAllViews()
        NewsRepo.categories.keys.forEach { label ->
            val selected = label == current
            val chip = TextView(this).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, if (selected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (selected) Color.WHITE else ink)
                setPadding(dp(16), dp(9), dp(16), dp(9))
                background = rounded(if (selected) accent else Color.WHITE, 22,
                    if (selected) null else Color.rgb(226, 231, 240))
                setOnClickListener { load(label) }
            }
            categoryRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply {
                setMargins(dp(4), dp(3), dp(4), dp(3))
            })
        }
    }

    private fun load(label: String) {
        current = label
        refreshCategories()
        val thisRequest = ++requestId
        status.text = "$label • खबरें लोड हो रही हैं…"
        refreshButton.isEnabled = false
        Thread {
            val result = try {
                NewsRepo.fetch(label)
            } catch (_: Exception) {
                null
            }
            runOnUiThread {
                if (thisRequest != requestId) return@runOnUiThread
                refreshButton.isEnabled = true
                if (result == null) {
                    applyFilter()
                    status.text = if (items.isEmpty()) {
                        "खबरें लोड नहीं हुईं। इंटरनेट जाँचें और फिर कोशिश करें।"
                    } else {
                        "अपडेट नहीं हो सका • पिछली खबरें दिखा रहे हैं"
                    }
                } else {
                    items.clear()
                    items.addAll(result)
                    applyFilter()
                    if (result.isEmpty()) status.text = "$label • कोई खबर नहीं मिली"
                }
            }
        }.start()
    }

    private fun applyFilter() {
        val query = search.text.toString().trim().lowercase()
        val saved = NewsBookmarks.get(this)
        visibleItems.clear()
        visibleItems.addAll(items.filter { item ->
            (!savedOnly || item.link in saved) &&
                (query.isBlank() || listOf(item.title, item.source, item.description)
                    .any { it.contains(query, ignoreCase = true) })
        })
        adapter.notifyDataSetChanged()
        if (items.isNotEmpty()) {
            status.text = if (visibleItems.isEmpty()) {
                if (savedOnly) "सेव की गई खबरें नहीं मिलीं" else "इस खोज से कोई खबर नहीं मिली"
            } else {
                "${visibleItems.size} खबरें${if (savedOnly) " • सेव की गई" else ""}"
            }
        }
    }

    private fun updateSavedButton() {
        savedButton.text = if (savedOnly) "★\nसेव" else "☆\nसेव"
        savedButton.setTextColor(if (savedOnly) Color.rgb(255, 213, 106) else Color.WHITE)
    }

    private fun updateAccountButton() {
        val user = if (FirebaseServices.initialize(this)) FirebaseServices.auth().currentUser else null
        accountButton.text = if (user == null) "♙\nलॉगिन" else "✓\nअकाउंट"
    }

    private fun openAccount() {
        if (!FirebaseServices.initialize(this)) {
            startActivity(Intent(this, AuthActivity::class.java))
            return
        }
        val user = FirebaseServices.auth().currentUser
        if (user == null) {
            startActivity(Intent(this, AuthActivity::class.java))
            return
        }
        AlertDialog.Builder(this)
            .setTitle(user.displayName ?: "DVA सदस्य")
            .setMessage("${user.email.orEmpty()}\nUID: ${user.uid}\nईमेल सत्यापित: ${if (user.isEmailVerified) "हाँ" else "नहीं"}")
            .setPositiveButton("साइन आउट") { _, _ ->
                FirebaseServices.auth().signOut()
                updateAccountButton()
            }
            .setNegativeButton("बंद करें", null)
            .show()
    }

    private fun openArticle(item: NewsItem) {
        val uri = Uri.parse(item.link)
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "मूल खबर का सुरक्षित लिंक उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(this, "मूल खबर नहीं खुली", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openPosterOptions(item: NewsItem) {
        startActivity(Intent(this, NewsDetailActivity::class.java)
            .putExtra("title", item.title)
            .putExtra("source", item.source)
            .putExtra("description", item.description)
            .putExtra("published", item.published)
            .putExtra("link", item.link)
            .putExtra("category", current))
    }

    private fun about() {
        AlertDialog.Builder(this)
            .setTitle("DailyVibesAdda News")
            .setMessage("खबरें Google News की सार्वजनिक RSS फ़ीड से आती हैं; प्रकाशक स्रोत अलग-अलग हो सकते हैं। पूरी रिपोर्ट और संदर्भ के लिए मूल प्रकाशक का लिंक खोलें। पोस्टर साझा करने से पहले तथ्यों और सामग्री के अधिकारों की जाँच करें।")
            .setPositiveButton("ठीक है", null)
            .show()
    }

    private inner class NewsAdapter : BaseAdapter() {
        override fun getCount() = visibleItems.size
        override fun getItem(position: Int) = visibleItems[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val item = getItem(position)
            val card = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(15), dp(14), dp(15))
                background = rounded(Color.WHITE, 16, Color.rgb(231, 235, 242))
                elevation = dp(1).toFloat()
            }
            val top = LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                orientation = LinearLayout.HORIZONTAL
            }
            top.addView(TextView(this@MainActivity).apply {
                text = item.categoryChip(current)
                textSize = 11f
                setTextColor(accent)
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.04f
            }, LinearLayout.LayoutParams(0, -2, 1f))
            val favorite = TextView(this@MainActivity).apply {
                text = if (NewsBookmarks.contains(this@MainActivity, item.link)) "★" else "☆"
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(if (text == "★") Color.rgb(230, 166, 35) else muted)
                contentDescription = "खबर सेव करें"
                setPadding(dp(8), 0, dp(4), 0)
                setOnClickListener {
                    val nowSaved = NewsBookmarks.toggle(this@MainActivity, item.link)
                    text = if (nowSaved) "★" else "☆"
                    setTextColor(if (nowSaved) Color.rgb(230, 166, 35) else muted)
                    if (savedOnly) applyFilter()
                }
            }
            top.addView(favorite)
            card.addView(top)
            card.addView(TextView(this@MainActivity).apply {
                text = item.title
                textSize = 17f
                setTextColor(ink)
                setTypeface(typeface, Typeface.BOLD)
                maxLines = 3
                setPadding(0, dp(8), 0, dp(7))
            })
            val meta = listOf(item.source, item.published).filter { it.isNotBlank() }.joinToString("  •  ")
            card.addView(TextView(this@MainActivity).apply {
                text = meta.ifBlank { "स्रोत विवरण उपलब्ध नहीं" }
                textSize = 12f
                setTextColor(muted)
            })
            card.addView(TextView(this@MainActivity).apply {
                text = "पोस्टर बनाएँ"
                textSize = 13f
                setTextColor(accent)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.END
                setPadding(0, dp(10), 0, 0)
                setOnClickListener { openPosterOptions(item) }
            })
            return card.apply {
                setOnClickListener { openArticle(item) }
                isClickable = true
                isFocusable = true
            }.also {
                it.layoutParams = AbsListView.LayoutParams(-1, -2)
            }
        }
    }

    private fun NewsItem.categoryChip(category: String): String = category.uppercase()
}
