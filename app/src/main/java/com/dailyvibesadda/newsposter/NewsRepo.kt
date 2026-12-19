// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.net.URLEncoder

data class NewsItem(
    val title: String,
    val source: String,
    val link: String,
    val description: String = "",
    val published: String = "",
    val attribution: String = "Wikinews contributors",
    val reuseTerms: String = "CC BY 2.5"
)

/** Fetches full articles from Wikinews, whose text is available under CC BY 2.5. */
object NewsRepo {
    const val LICENSE_NAME = "CC BY 2.5"
    const val LICENSE_URL = "https://creativecommons.org/licenses/by/2.5/"

    val categories = linkedMapOf(
        "बॉलीवुड" to "Bollywood",
        "क्रिकेट" to "cricket",
        "राजनीति" to "politics",
        "टेक्नोलॉजी" to "technology",
        "खेल" to "sports",
        "बिज़नेस" to "business",
        "प्रेरणादायक" to "inspiring people",
        "वायरल" to "viral",
        "हिंदी सरकारी" to ""
    )

    fun fetch(categoryLabel: String): List<NewsItem> {
        if (categoryLabel == "हिंदी सरकारी") return fetchPibHindi()
        val query = URLEncoder.encode(categories[categoryLabel] ?: categoryLabel, "UTF-8")
        val url = "https://en.wikinews.org/w/api.php?action=query&generator=search" +
            "&gsrsearch=$query&gsrnamespace=0&gsrlimit=30" +
            "&prop=extracts%7Cinfo&explaintext=1&exsectionformat=plain&inprop=url" +
            "&format=json&formatversion=2"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000; readTimeout = 20000
            setRequestProperty("User-Agent", "DailyVibesAddaNews/1.0 (Android)")
        }

        try {
            if (conn.responseCode != 200) throw RuntimeException("HTTP ${conn.responseCode}")
            val response = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val pages = JSONObject(response).optJSONObject("query")?.optJSONArray("pages")
                ?: return emptyList()
            return (0 until pages.length()).mapNotNull { index ->
                val page = pages.optJSONObject(index) ?: return@mapNotNull null
                val title = page.optString("title", "").trim()
                val article = cleanText(page.optString("extract", ""))
                val link = page.optString("fullurl", "")
                    .ifBlank { "https://en.wikinews.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}" }
                if (title.isBlank() || article.isBlank() || !link.startsWith("https://en.wikinews.org/")) {
                    null
                } else {
                    NewsItem(
                        title, "Wikinews • $LICENSE_NAME", link, article,
                        attribution = "Wikinews contributors",
                        reuseTerms = LICENSE_NAME
                    )
                }
            }
        } finally { conn.disconnect() }
    }

    private fun fetchPibHindi(): List<NewsItem> {
        val url = "https://pib.gov.in/RssMain.aspx?ModId=6&Lang=2"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 20000
            setRequestProperty("User-Agent", "DailyVibesAddaNews/1.0 (Android)")
        }
        try {
            if (conn.responseCode != 200) throw RuntimeException("PIB HTTP ${conn.responseCode}")
            return parsePibFeed(conn.inputStream)
        } finally {
            conn.disconnect()
        }
    }

    private fun parsePibFeed(input: java.io.InputStream): List<NewsItem> {
        val parser = android.util.Xml.newPullParser()
        parser.setInput(input, "UTF-8")
        val items = mutableListOf<NewsItem>()
        var inItem = false
        var title = ""
        var link = ""
        var description = ""
        var content = ""
        var published = ""
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "item" -> {
                        inItem = true
                        title = ""
                        link = ""
                        description = ""
                        content = ""
                        published = ""
                    }
                    "title" -> if (inItem) title = parser.nextText().trim()
                    "link" -> if (inItem) link = parser.nextText().trim()
                    "description" -> if (inItem) description = cleanText(parser.nextText())
                    "encoded" -> if (inItem) content = cleanText(parser.nextText())
                    "pubDate" -> if (inItem) published = parser.nextText().trim()
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name.substringAfter(':') == "item") {
                    inItem = false
                    val host = try {
                        URL(link).host.lowercase()
                    } catch (_: MalformedURLException) {
                        ""
                    }
                    val article = content.ifBlank { description }
                    if (title.isNotBlank() && article.isNotBlank() &&
                        (host == "pib.gov.in" || host.endsWith(".pib.gov.in"))
                    ) {
                        items.add(
                            NewsItem(
                                title = cleanText(title),
                                source = "प्रेस सूचना ब्यूरो • भारत सरकार",
                                link = link,
                                description = article,
                                published = cleanPublished(published),
                                attribution = "प्रेस सूचना ब्यूरो, भारत सरकार",
                                reuseTerms = "PIB सामग्री; साझा करने पर स्रोत का उल्लेख करें"
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }
        return items.take(40)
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
            .replace(Regex("(?m)^\\s*\\[\\d+\\]\\s*$"), "")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun cleanPublished(raw: String): String {
        val value = raw.trim()
        val match = Regex(
            "(\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{4}|[A-Za-z]{3},\\s+\\d{1,2}\\s+[A-Za-z]{3}\\s+\\d{4})"
        ).find(value)
        return match?.groupValues?.get(1) ?: value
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

object AdminSession {
    var isAuthenticated = false
        private set

    fun authenticate(passcode: String): Boolean {
        if (BuildConfig.ADMIN_PASSCODE.isBlank() || passcode != BuildConfig.ADMIN_PASSCODE) return false
        isAuthenticated = true
        return true
    }

    fun logout() {
        isAuthenticated = false
    }
}
