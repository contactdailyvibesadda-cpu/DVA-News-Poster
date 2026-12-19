// Copyright (c) DailyVibesAdda / app owner. All rights reserved. See LICENSE.
package com.dailyvibesadda.newsposter

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseServices {
    fun initialize(context: Context): Boolean {
        if (BuildConfig.FIREBASE_API_KEY.isBlank() ||
            BuildConfig.FIREBASE_APP_ID.isBlank() ||
            BuildConfig.FIREBASE_PROJECT_ID.isBlank()
        ) return false

        if (FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }) return true

        return try {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .build()
            ) != null
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun auth(): FirebaseAuth = FirebaseAuth.getInstance(FirebaseApp.getInstance())

    fun members(): FirebaseFirestore = FirebaseFirestore.getInstance(FirebaseApp.getInstance())
}
