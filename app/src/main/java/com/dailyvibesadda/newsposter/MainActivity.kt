// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val items = mutableListOf<NewsItem>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var status: TextView
    private var current = NewsRepo.categories.keys.first()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1030"))
            setPadding(0, dp(28), 0, 0)
        }
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        head.addView(TextView(this).apply {
            text = "DailyVibesAdda"; setTextColor(Color.WHITE); textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(Button(this).apply {
            text = "About"; setOnClickListener { about() }
        })
        root.addView(head)

        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(12), 0, dp(12), dp(8)) }
        NewsRepo.categories.keys.forEach { label ->
            chipRow.addView(TextView(this).apply {
                text = label; setTextColor(Color.WHITE); textSize = 16f
                setPadding(dp(16), dp(8), dp(16), dp(8))
                background = GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(Color.parseColor("#B3001B")) }
                setOnClickListener { load(label) }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
        root.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chipRow) })

        status = TextView(this).apply { setTextColor(Color.parseColor("#FFD166")); setPadding(dp(16), dp(4), dp(16), dp(4)) }
        root.addView(status)

        adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_2, android.R.id.text1, mutableListOf()) {
            override fun getView(pos: Int, cv: View?, parent: ViewGroup): View {
                val v = super.getView(pos, cv, parent)
                v.findViewById<TextView>(android.R.id.text1).apply { setTextColor(Color.WHITE); textSize = 17f; maxLines = 3 }
                v.findViewById<TextView>(android.R.id.text2).apply {
                    setTextColor(Color.parseColor("#FFC27A"))
                    val item = items.getOrNull(pos)
                    val parts = listOfNotNull(
                        item?.source?.takeIf { it.isNotBlank() },
                        item?.published?.takeIf { it.isNotBlank() },
                        item?.description?.takeIf { it.isNotBlank() }?.let { it.take(180) }
                    )
                    text = parts.joinToString(" • ")
                    maxLines = 4
                }
                return v
            }
        }
        val list = ListView(this).apply {
            this.adapter = this@MainActivity.adapter
            divider = null
            setOnItemClickListener { _, _, pos, _ ->
                val it = items[pos]
                startActivity(Intent(this@MainActivity, PosterActivity::class.java)
                    .putExtra("title", it.title)
                    .putExtra("source", it.source)
                    .putExtra("category", current)
                    .putExtra("description", it.description)
                    .putExtra("published", it.published)
                    .putExtra("link", it.link))
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        load(current)
    }

    private fun load(label: String) {
        current = label
        status.text = "$label की खबरें लोड हो रही हैं…"
        Thread {
            val res = try { NewsRepo.fetch(label) } catch (e: Exception) { null }
            runOnUiThread {
                items.clear()
                if (res == null) status.text = "खबरें नहीं मिलीं। इंटरनेट जाँचकर दोबारा कोशिश करें।"
                else { items.addAll(res); status.text = "$label • ${res.size} खबरें — पोस्टर बनाने के लिए टैप करें" }
                adapter.clear(); adapter.addAll(items.map { it.title }); adapter.notifyDataSetChanged()
            }
        }.start()
    }

    private fun about() {
        AlertDialog.Builder(this)
            .setTitle("DVA News Poster")
            .setMessage("© ${java.time.Year.now()} ${BuildConfig.OWNER_NAME} / DailyVibesAdda.\nAll rights reserved. यह ऐप और इसका कोड केवल मालिक की संपत्ति है; बिना अनुमति कॉपी, वितरण या बदलाव वर्जित है।\n\nखबरें सार्वजनिक RSS स्रोतों से ली जाती हैं; पोस्टर में सिर्फ़ वही तथ्य रखें जो स्रोत में हों।")
            .setPositiveButton("OK", null).show()
    }
}
