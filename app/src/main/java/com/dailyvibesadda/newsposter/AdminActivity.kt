// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.google.firebase.firestore.Source

class AdminActivity : Activity() {
    private val ink = Color.rgb(19, 30, 55)
    private val accent = Color.rgb(187, 39, 61)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = Color.rgb(18, 30, 54)
        window.navigationBarColor = Color.rgb(246, 248, 252)
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        val message = TextView(this).apply {
            text = "एडमिन अधिकार सत्यापित हो रहे हैं…"
            textSize = 17f
            setTextColor(ink)
            gravity = Gravity.CENTER
        }
        content.addView(message, LinearLayout.LayoutParams(-1, -2))

        val signOut = TextView(this).apply {
            text = "साइन आउट"
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(accent)
                cornerRadius = dp(13).toFloat()
            }
            setOnClickListener {
                FirebaseServices.auth().signOut()
                finish()
            }
        }
        content.addView(signOut, LinearLayout.LayoutParams(-1, dp(52)).apply {
            topMargin = dp(20)
        })
        setContentView(content)

        if (!FirebaseServices.initialize(this)) {
            finish()
            return
        }
        val user = FirebaseServices.auth().currentUser
        if (user == null || !user.isEmailVerified) {
            FirebaseServices.auth().signOut()
            finish()
            return
        }
        FirebaseServices.members().collection("members").document(user.uid).get(Source.SERVER)
            .addOnSuccessListener(this) { profile ->
                if (profile.getString("role") != "admin") {
                    FirebaseServices.auth().signOut()
                    finish()
                    return@addOnSuccessListener
                }
                message.text = "एडमिन लॉगिन सफल\n${user.email.orEmpty()}\n\nDVA एडमिन"
            }
            .addOnFailureListener(this) {
                message.text = "एडमिन प्रोफ़ाइल सत्यापित नहीं हो सकी।"
            }
    }
}
