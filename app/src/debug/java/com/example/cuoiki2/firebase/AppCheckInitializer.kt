package com.example.cuoiki2.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug-only App Check initializer.
 * Installs Firebase App Check Debug Provider without hardcoding any debug token.
 * The runtime debug secret is printed to Logcat under tag "DebugAppCheckProvider"
 * so the developer can register it manually in Firebase Console -> App Check.
 */
object AppCheckInitializer {
    private const val TAG = "AppCheckInitializer"

    fun init(context: Context) {
        try {
            Firebase.appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "Firebase App Check Debug Provider installed.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to install App Check Debug Provider: ${e.message}")
        }
    }
}
