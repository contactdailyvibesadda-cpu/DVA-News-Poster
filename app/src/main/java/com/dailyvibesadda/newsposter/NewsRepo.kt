// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NewsItem(val title: String, val source: String, val link: String)

/** Categories -> Hindi Google News search queries (public RSS, HTTPS only). */
object NewsRepo {
    val categories = linkedMapOf(
        "बॉलीवुड" to "बॉलीवुड",
        "क्रिकेट" to "क्रिकेट",
        "राजनीति" to "राजनीति",
        "टेक्नोलॉजी" to "टेक्नोलॉजी",
        "खेल" to "खेल",
        "बिज़नेस" to "बिज़नेस",
        "प्रेरणादायक" to "प्रेरणादायक कहानी",
        "वायरल" to "वायरल"
    )

    fun fetch(categoryLabel: String): List<NewsItem> {
        val q = URLEncoder.encode(categories[categoryLabel] ?: categoryLabel, "UTF-8")
        val url = "https://news.google.com/rss/search?q=$q&hl=hi&gl=IN&ceid=IN:hi"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000; readTimeout = 15000
            setRequestProperty("User-Agent", "DVANewsPoster/1.0")
        }
        try {
            if (conn.responseCode != 200) throw RuntimeException("HTTP ${conn.responseCode}")
            return parse(conn.inputStream)
        } finally { conn.disconnect() }
    }

    private fun parse(input: java.io.InputStream): List<NewsItem> {
        val p = Xml.newPullParser()
        p.setInput(input, "UTF-8")
        val out = mutableListOf<NewsItem>()
        var inItem = false; var title = ""; var link = ""; var src = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> { inItem = true; title = ""; link = ""; src = "" }
                    "title" -> if (inItem) title = p.nextText().trim()
                    "link" -> if (inItem) link = p.nextText().trim()
                    "source" -> if (inItem) src = p.nextText().trim()
                }
                XmlPullParser.END_TAG -> if (p.name == "item") {
                    inItem = false
                    var t = title; var s = src
                    // Google News titles look like "Headline - Source"
                    val idx = t.lastIndexOf(" - ")
                    if (idx > 0) { if (s.isEmpty()) s = t.substring(idx + 3).trim(); t = t.substring(0, idx).trim() }
                    if (t.isNotEmpty() && link.startsWith("https://")) out.add(NewsItem(t, s, link))
                }
            }
            ev = p.next()
        }
        return out.take(40)
    }
}
