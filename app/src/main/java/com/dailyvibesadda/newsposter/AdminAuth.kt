// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object AdminAuth {
    @Volatile
    private var signedInAdminEmail: String? = null

    val isConfigured: Boolean
        get() = BuildConfig.FIREBASE_API_KEY.isNotBlank() && allowedEmails.isNotEmpty()

    val isAdmin: Boolean
        get() = signedInAdminEmail != null

    private val allowedEmails: Set<String>
        get() = BuildConfig.ADMIN_EMAILS.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

    fun signIn(email: String, password: String) {
        if (!isConfigured) {
            throw IllegalStateException("Firebase Authentication अभी कॉन्फ़िगर नहीं है")
        }

        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail !in allowedEmails) {
            throw IllegalArgumentException("यह ईमेल पोस्टर एडमिन के लिए अधिकृत नहीं है")
        }

        val endpoint = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword" +
            "?key=${URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")}"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        try {
            val requestBody = JSONObject()
                .put("email", normalizedEmail)
                .put("password", password)
                .put("returnSecureToken", true)
                .toString()
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(requestBody) }

            val responseCode = connection.responseCode
            val responseStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val response = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                .orEmpty()
            if (responseCode !in 200..299) {
                throw IllegalArgumentException(authenticationError(response))
            }

            val authenticatedEmail = JSONObject(response).optString("email").trim().lowercase()
            if (authenticatedEmail !in allowedEmails || authenticatedEmail != normalizedEmail) {
                throw IllegalArgumentException("यह ईमेल पोस्टर एडमिन के लिए अधिकृत नहीं है")
            }
            signedInAdminEmail = authenticatedEmail
        } finally {
            connection.disconnect()
        }
    }

    fun signOut() {
        signedInAdminEmail = null
    }

    private fun authenticationError(response: String): String {
        val code = runCatching {
            JSONObject(response).getJSONObject("error").optString("message")
        }.getOrDefault("")
        return when (code) {
            "EMAIL_NOT_FOUND", "INVALID_PASSWORD", "INVALID_LOGIN_CREDENTIALS" ->
                "ईमेल या पासवर्ड सही नहीं है"
            "USER_DISABLED" -> "यह एडमिन खाता बंद है"
            "API_KEY_INVALID", "INVALID_API_KEY" -> "Firebase API key जाँचें"
            else -> "Firebase में साइन-इन नहीं हो सका। इंटरनेट और Firebase सेटिंग जाँचें।"
        }
    }
}
