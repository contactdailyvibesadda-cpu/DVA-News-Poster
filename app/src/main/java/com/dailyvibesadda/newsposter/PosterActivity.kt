// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File

class PosterActivity : Activity() {
    private lateinit var preview: ImageView
    private lateinit var etHead: EditText
    private lateinit var etPoints: EditText
    private var source = ""; private var category = ""
    private var link = ""
    private var published = ""
    private var initialPointText = ""
    private var photo: Bitmap? = null
    private val pickCode = 11

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        source = intent.getStringExtra("source") ?: ""
        category = intent.getStringExtra("category") ?: ""
        link = intent.getStringExtra("link") ?: ""
        published = intent.getStringExtra("published") ?: ""
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(34), dp(14), dp(14)) }
        val sv = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#0B1030")); addView(col) }

        etHead = EditText(this).apply {
            setText(intent.getStringExtra("title") ?: ""); setTextColor(Color.WHITE); hint = "हेडलाइन"
            setHintTextColor(Color.GRAY)
        }
        etPoints = EditText(this).apply {
            hint = "मुख्य बिंदु (हर लाइन एक बिंदु) — सिर्फ़ स्रोत में लिखे तथ्य"; setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY); minLines = 3
            setText(buildPoints(intent.getStringExtra("description") ?: ""))
        }
        initialPointText = etPoints.text.toString()
        val etSource = EditText(this).apply { setText(source); hint = "स्रोत"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
        etSource.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { source = s.toString(); refresh() }
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
        })
        val w = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { refresh() }
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
        }
        etHead.addTextChangedListener(w); etPoints.addTextChangedListener(w)

        preview = ImageView(this).apply { adjustViewBounds = true; setBackgroundColor(Color.BLACK) }
        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

        col.addView(etHead); col.addView(etPoints); col.addView(etSource)
        col.addView(btn("फोटो चुनें (अपनी गैलरी से)") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), pickCode)
        })
        col.addView(btn("मूल खबर खोलें") { openArticle() })
        col.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(btn("Instagram / Edits पर शेयर करें") { share() })
        col.addView(btn("गैलरी में सेव करें") { save() })
        setContentView(sv)
        refresh()
        loadDetails()
    }

    private fun buildPoints(description: String): String {
        val clean = NewsRepo.cleanText(description)
        if (clean.isBlank()) return ""
        val sentences = clean.split(Regex("[।.!?\\n]+"))
            .map { it.trim() }
            .filter { it.length >= 8 }
            .distinct()
            .take(6)
        return if (sentences.isNotEmpty()) sentences.joinToString("\n") else clean.take(600)
    }

    private fun loadDetails() {
        if (link.isBlank()) return
        Thread {
            val base = NewsItem(
                etHead.text.toString(),
                source,
                link,
                intent.getStringExtra("description") ?: "",
                intent.getStringExtra("published") ?: ""
            )
            val detail = NewsRepo.fetchDetails(base)
            if (detail.description.isNotBlank() && detail.description != base.description) {
                runOnUiThread {
                    val points = buildPoints(detail.description)
                    if (points.isNotBlank() &&
                        (etPoints.text.isBlank() || etPoints.text.toString() == initialPointText)
                    ) etPoints.setText(points)
                }
            }
        }.start()
    }

    private fun openArticle() {
        if (link.isBlank()) {
            Toast.makeText(this, "मूल खबर का लिंक उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (_: Exception) {
            Toast.makeText(this, "लिंक नहीं खुला", Toast.LENGTH_SHORT).show()
        }
    }

    private fun points() = etPoints.text.toString().split("\n")
    private fun build(scale: Float): Bitmap {
        val sourceText = listOf(source, published).filter { it.isNotBlank() }.joinToString(" • ")
        return PosterRenderer.render(etHead.text.toString(), points(), sourceText, category, photo, BuildConfig.OWNER_NAME, scale)
    }
    private fun refresh() { preview.setImageBitmap(build(0.5f)) }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == pickCode && res == RESULT_OK) data?.data?.let { uri ->
            try {
                val o = BitmapFactory.Options().apply { inSampleSize = 2 }
                contentResolver.openInputStream(uri)?.use { photo = BitmapFactory.decodeStream(it, null, o) }
                refresh()
            } catch (e: Exception) { Toast.makeText(this, "फोटो नहीं खुली", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun share() {
        val dir = File(cacheDir, "posters").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val f = File(dir, "DVA_poster_${System.currentTimeMillis()}.png")
        f.outputStream().use { build(2f).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "पोस्टर शेयर करें"))
    }

    private fun save() {
        val v = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "DVA_poster_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DailyVibesAdda")
        }
        val u: Uri? = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)
        if (u == null) { Toast.makeText(this, "सेव नहीं हुआ", Toast.LENGTH_SHORT).show(); return }
        contentResolver.openOutputStream(u)?.use { build(2f).compress(Bitmap.CompressFormat.PNG, 100, it) }
        Toast.makeText(this, "Pictures/DailyVibesAdda में सेव हुआ", Toast.LENGTH_SHORT).show()
    }
}
