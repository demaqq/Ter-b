package com.example

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

fun installAppCheck(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) return
    // ./gradlew :app:installDebug -PfirebaseEmulator=10.0.2.2 uses the local Firebase emulators.
    val host = BuildConfig.FIREBASE_EMULATOR
    if (host.isNotEmpty()) {
        FirebaseAuth.getInstance().useEmulator(host, 9099)
        FirebaseFirestore.getInstance().useEmulator(host, 8080)
        return
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
