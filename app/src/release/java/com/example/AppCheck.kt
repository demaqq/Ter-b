package com.example

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** Lets Firebase tell the real app from scripts. Turn on enforcement in the Firebase console after launch. */
fun installAppCheck(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) return
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
