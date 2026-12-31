package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.model.GeoCoordinate
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object LocationHelper {
    val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun hasPermission(context: Context) = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /** Null when location is off, refused or takes too long. The caller must tell the user, never guess a place. */
    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): GeoCoordinate? {
        if (!hasPermission(context)) return null
        val cancel = CancellationTokenSource()
        return runCatching {
            withTimeoutOrNull(15_000) {
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancel.token).await()
            }?.let { GeoCoordinate(it.latitude, it.longitude) }
        }.getOrNull().also { cancel.cancel() }
    }
}
