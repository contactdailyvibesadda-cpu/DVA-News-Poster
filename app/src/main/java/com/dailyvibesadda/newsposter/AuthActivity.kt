// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source

class AuthActivity : Activity() {
    private lateinit var displayName: EditText
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var verifyEmailButton: TextView
    private lateinit var actionButtons: List<TextView>
    private val ink = Color.rgb(19, 30, 55)
    private val muted = Color.rgb(104, 119, 142)
    private val accent = Color.rgb(187, 39, 61)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = Color.rgb(18, 30, 54)
        window.navigationBarColor = Color.rgb(246, 248, 252)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(28))
        }
        content.addView(TextView(this).apply {
            text = "DVA सदस्य और एडमिन"
            textSize = 25f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
        })
        content.addView(TextView(this).apply {
            text = "सुरक्षित अकाउंट बनाएँ या अपने ईमेल से लॉगिन करें"
            textSize = 14f
            setTextColor(muted)
            setPadding(0, dp(7), 0, dp(20))
        })

        displayName = field("नाम", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        email = field("ईमेल", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        password = field("पासवर्ड (कम-से-कम 8 अक्षर)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        content.addView(displayName)
        content.addView(email, fieldMargins())
        content.addView(password, fieldMargins())

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(2), dp(14), dp(2), dp(8))
        }
        content.addView(status)

        val create = actionButton("नया सदस्य अकाउंट बनाएँ", true) { createMemberAccount() }
        val memberLogin = actionButton("सदस्य लॉगिन", false) { signIn("member") }
        val adminLogin = actionButton("एडमिन लॉगिन", false) { signIn("admin") }
        val resetPasswordButton = actionButton("पासवर्ड रीसेट ईमेल भेजें", false) { resetPassword() }
        verifyEmailButton = actionButton("सत्यापन ईमेल दोबारा भेजें", false) { resendVerification() }
        verifyEmailButton.visibility = View.GONE
        actionButtons = listOf(create, memberLogin, adminLogin, resetPasswordButton, verifyEmailButton)
        actionButtons.forEach { button ->
            content.addView(button, LinearLayout.LayoutParams(-1, dp(52)).apply {
                topMargin = dp(9)
            })
        }

        setContentView(ScrollView(this).apply { addView(content) })
        val ready = FirebaseServices.initialize(this)
        if (!ready) {
            status.text = "Firebase सेटअप अधूरा है। README में दिए project values जोड़ने के बाद लॉगिन चालू होगा।"
            displayName.isEnabled = false
            email.isEnabled = false
            password.isEnabled = false
            setBusy(true)
        }
    }

    private fun field(hintText: String, inputTypeValue: Int) = EditText(this).apply {
        hint = hintText
        inputType = inputTypeValue
        isSingleLine = true
        textSize = 15f
        setTextColor(ink)
        setHintTextColor(muted)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.rgb(225, 230, 238))
        }
    }

    private fun fieldMargins() = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = dp(12)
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

    private fun validEmail(): String? {
        val value = email.text.toString().trim()
        return value.takeIf { Patterns.EMAIL_ADDRESS.matcher(it).matches() }?.lowercase()
    }

    private fun createMemberAccount() {
        val name = displayName.text.toString().trim()
        val emailAddress = validEmail()
        val secret = password.text.toString()
        if (name.length !in 2..80) {
            status.text = "कृपया 2 से 80 अक्षरों के बीच अपना नाम दर्ज करें।"
            return
        }
        if (emailAddress == null) {
            status.text = "मान्य ईमेल पता दर्ज करें।"
            return
        }
        if (secret.length < 8) {
            status.text = "पासवर्ड कम-से-कम 8 अक्षरों का होना चाहिए।"
            return
        }

        setBusy(true)
        FirebaseServices.auth().createUserWithEmailAndPassword(emailAddress, secret)
            .addOnCompleteListener(this) createComplete@{ task ->
                password.text.clear()
                if (!task.isSuccessful) {
                    finishWith("अकाउंट नहीं बन सका। ईमेल जाँचें या पहले से अकाउंट हो तो लॉगिन करें।")
                    return@createComplete
                }
                val user = FirebaseServices.auth().currentUser
                if (user == null) {
                    finishWith("अकाउंट बना, लेकिन सदस्य प्रोफ़ाइल शुरू नहीं हो सकी। दोबारा लॉगिन करें।")
                    return@createComplete
                }
                val profile = mapOf(
                    "displayName" to name,
                    "email" to emailAddress,
                    "role" to "member",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                FirebaseServices.members().collection("members").document(user.uid).set(profile)
                    .addOnCompleteListener(this) memberProfileComplete@{ profileResult ->
                        if (!profileResult.isSuccessful) {
                            finishWith("अकाउंट बन गया, लेकिन सदस्य प्रोफ़ाइल सेव नहीं हुई। लॉगिन करते समय अपना नाम भरकर फिर कोशिश करें।")
                            return@memberProfileComplete
                        }
                        val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                        user.updateProfile(profileUpdate).addOnCompleteListener(this) profileComplete@{ profileTask ->
                            user.sendEmailVerification()
                                .addOnCompleteListener(this) verificationComplete@{ verification ->
                                    setBusy(false)
                                    verifyEmailButton.visibility = View.VISIBLE
                                    status.text = when {
                                        !verification.isSuccessful ->
                                            "अकाउंट बन गया, लेकिन सत्यापन ईमेल नहीं भेजा जा सका। दोबारा भेजने का विकल्प इस्तेमाल करें।"
                                        !profileTask.isSuccessful ->
                                            "अकाउंट बन गया। सदस्य सुविधाओं के लिए ईमेल सत्यापित करें। प्रोफ़ाइल नाम सुरक्षित है।"
                                        else ->
                                            "अकाउंट बन गया। सदस्य सुविधाओं के लिए ईमेल सत्यापित करें।"
                                    }
                                }
                        }
                    }
            }
    }

    private fun signIn(expectedRole: String) {
        val emailAddress = validEmail()
        val secret = password.text.toString()
        if (emailAddress == null) {
            status.text = "मान्य ईमेल पता दर्ज करें।"
            return
        }
        if (secret.isBlank()) {
            status.text = "पासवर्ड दर्ज करें।"
            return
        }

        setBusy(true)
        FirebaseServices.auth().signInWithEmailAndPassword(emailAddress, secret)
            .addOnCompleteListener(this) signInComplete@{ task ->
                password.text.clear()
                if (!task.isSuccessful) {
                    finishWith("लॉगिन नहीं हुआ। ईमेल और पासवर्ड जाँचें।")
                    return@signInComplete
                }
                val user = FirebaseServices.auth().currentUser
                if (user == null) {
                    finishWith("लॉगिन सत्र नहीं मिला। फिर कोशिश करें।")
                    return@signInComplete
                }
                user.reload().addOnCompleteListener(this) reloadComplete@{ reload ->
                    if (!reload.isSuccessful) {
                        finishWith("अकाउंट सत्यापित नहीं हो सका। इंटरनेट जाँचकर फिर कोशिश करें।")
                        return@reloadComplete
                    }
                    if (!user.isEmailVerified) {
                        setBusy(false)
                        verifyEmailButton.visibility = View.VISIBLE
                        status.text = "लॉगिन से पहले ईमेल सत्यापित करें।"
                        return@reloadComplete
                    }
                    user.getIdToken(true).addOnCompleteListener(this) tokenRefreshComplete@{ token ->
                        if (!token.isSuccessful) {
                            finishWith("सत्यापन अपडेट नहीं हो सका। इंटरनेट जाँचकर फिर कोशिश करें।")
                            return@tokenRefreshComplete
                        }
                        readRole(user, expectedRole)
                    }
                }
            }
    }

    private fun readRole(user: FirebaseUser, expectedRole: String) {
        FirebaseServices.members().collection("members").document(user.uid).get(Source.SERVER)
            .addOnCompleteListener(this) roleReadComplete@{ task ->
                if (!task.isSuccessful) {
                    finishWith("सदस्य प्रोफ़ाइल नहीं पढ़ी जा सकी। बाद में फिर कोशिश करें।")
                    return@roleReadComplete
                }
                val profile = task.result
                if (!profile.exists()) {
                    val name = user.displayName?.trim()?.takeIf { it.length in 2..80 }
                        ?: displayName.text.toString().trim().takeIf { it.length in 2..80 }
                    if (expectedRole != "member" || name == null) {
                        finishWith("सदस्य प्रोफ़ाइल उपलब्ध नहीं है। अपना नाम भरें और सदस्य लॉगिन फिर से करें।")
                        return@roleReadComplete
                    }
                    val memberProfile = mapOf(
                        "displayName" to name,
                        "email" to user.email.orEmpty(),
                        "role" to "member",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    FirebaseServices.members().collection("members").document(user.uid).set(memberProfile)
                        .addOnCompleteListener(this) recoveredProfile@{ recovered ->
                            if (!recovered.isSuccessful) {
                                finishWith("सदस्य प्रोफ़ाइल नहीं बन सकी। बाद में फिर कोशिश करें।")
                            } else {
                                startActivity(Intent(this, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                                finish()
                            }
                        }
                    return@roleReadComplete
                }
                val role = profile.getString("role")
                if (role != expectedRole) {
                    finishWith(
                        if (expectedRole == "admin") "इस अकाउंट को एडमिन अधिकार नहीं दिए गए हैं।"
                        else "यह एडमिन अकाउंट है। एडमिन लॉगिन चुनें।"
                    )
                    return@roleReadComplete
                }
                if (role == "admin") {
                    startActivity(Intent(this, AdminActivity::class.java))
                } else {
                    startActivity(Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                }
                finish()
            }
    }

    private fun resetPassword() {
        val emailAddress = validEmail()
        if (emailAddress == null) {
            status.text = "पासवर्ड रीसेट करने के लिए मान्य ईमेल पता दर्ज करें।"
            return
        }
        setBusy(true)
        FirebaseServices.auth().sendPasswordResetEmail(emailAddress)
            .addOnCompleteListener(this) resetComplete@{ task ->
                finishWith(
                    if (task.isSuccessful) "यदि इस ईमेल पर अकाउंट है, तो पासवर्ड रीसेट लिंक भेज दिया गया है।"
                    else "रीसेट ईमेल नहीं भेजा जा सका। बाद में फिर कोशिश करें।"
                )
            }
    }

    private fun resendVerification() {
        val user = FirebaseServices.auth().currentUser
        if (user == null) {
            status.text = "पहले अपना ईमेल और पासवर्ड डालकर लॉगिन करें।"
            return
        }
        setBusy(true)
        user.sendEmailVerification().addOnCompleteListener(this) verificationResent@{ task ->
            finishWith(
                if (task.isSuccessful) "सत्यापन ईमेल भेजा गया।"
                else "सत्यापन ईमेल नहीं भेजा जा सका। बाद में फिर कोशिश करें।"
            )
        }
    }

    private fun setBusy(busy: Boolean) {
        actionButtons.forEach { it.isEnabled = !busy }
        status.alpha = if (busy) 0.65f else 1f
    }

    private fun finishWith(message: String) {
        setBusy(false)
        status.text = message
    }
}
