// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.util.Xml
import android.content.Context
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NewsItem(
    val title: String,
    val source: String,
    val link: String,
    val description: String = "",
    val published: String = ""
)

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
        var description = ""; var published = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> { inItem = true; title = ""; link = ""; src = ""; description = ""; published = "" }
                    "title" -> if (inItem) title = p.nextText().trim()
                    "link" -> if (inItem) link = p.nextText().trim()
                    "source" -> if (inItem) src = p.nextText().trim()
                    "description" -> if (inItem) description = cleanText(p.nextText())
                    "pubDate" -> if (inItem) published = cleanPublished(p.nextText())
                }
                XmlPullParser.END_TAG -> if (p.name == "item") {
                    inItem = false
                    var t = title; var s = src
                    // Google News titles look like "Headline - Source"
                    val idx = t.lastIndexOf(" - ")
                    if (idx > 0) { if (s.isEmpty()) s = t.substring(idx + 3).trim(); t = t.substring(0, idx).trim() }
                    if (t.isNotEmpty() && link.startsWith("https://")) out.add(
                        NewsItem(t, s, link, description, published)
                    )
                }
            }

            object NewsBookmarks {
                private const val PREFS = "saved_news"
                private const val KEY_LINKS = "links"

                fun get(context: Context): Set<String> =
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .getStringSet(KEY_LINKS, emptySet())
                        ?.toSet()
                        ?: emptySet()

                fun contains(context: Context, link: String): Boolean = link in get(context)

                fun toggle(context: Context, link: String): Boolean {
                    if (link.isBlank()) return false
                    val links = get(context).toMutableSet()
                    val saved = if (links.remove(link)) false else {
                        links.add(link)
                        true
                    }
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putStringSet(KEY_LINKS, links)
                        .apply()
                    return saved
                }
            }
            ev = p.next()
        }
        return out.take(40)
    }

    /** Fetch a short article summary from public article metadata when it is available. */
    fun fetchDetails(item: NewsItem): NewsItem {
        if (item.description.length >= 180) return item
        val conn = (URL(item.link).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) DVA/1.0")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
        }
        return try {
            if (conn.responseCode != 200) return item
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(8192)
                val content = StringBuilder()
                while (content.length < 500_000) {
                    val count = reader.read(buffer, 0, minOf(buffer.size, 500_000 - content.length))
                    if (count < 0) break
                    content.append(buffer, 0, count)
                }
                content.toString()
            }
            val detail = extractMetaDescription(html)
            if (detail.isBlank()) item else item.copy(description = detail)
        } catch (_: Exception) {
            item
        } finally {
            conn.disconnect()
        }
    }

    private fun extractMetaDescription(html: String): String {
        val metaPattern = Regex(
            "<meta[^>]+(?:property|name)=[\"'](?:og:description|description)[\"'][^>]+content=[\"']([^\"']*)[\"']",
            RegexOption.IGNORE_CASE
        )
        val reversePattern = Regex(
            "<meta[^>]+content=[\"']([^\"']*)[\"'][^>]+(?:property|name)=[\"'](?:og:description|description)[\"']",
            RegexOption.IGNORE_CASE
        )
        val raw = metaPattern.find(html)?.groupValues?.get(1)
            ?: reversePattern.find(html)?.groupValues?.get(1)
            ?: ""
        return cleanText(raw).take(1200)
    }

    fun cleanText(raw: String): String {
        return raw
            .replace(Regex("(?is)<(script|style).*?>.*?</\\1>"), " ")
            .replace(Regex("(?i)<br\\s*/?>|</p>|</div>|</li>"), "\n")
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("&#x([0-9a-f]+);?", RegexOption.IGNORE_CASE)) {
                it.groupValues[1].toIntOrNull(16)?.let { value -> value.toChar().toString() } ?: " "
            }
            .replace(Regex("&#([0-9]+);?")) {
                it.groupValues[1].toIntOrNull()?.let { value -> value.toChar().toString() } ?: " "
            }
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace(Regex("[\\t\\r\\f]+"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .replace(Regex("[ ]{2,}"), " ")
            .trim()
    }

    private fun cleanPublished(raw: String): String {
        val value = raw.trim()
        return try {
            val match = Regex(
                "(\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{4}|[A-Za-z]{3},\\s+\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{4})"
            ).find(value)
            match?.groupValues?.get(1) ?: value
        } catch (_: Exception) {
            value
        }
    }
}
