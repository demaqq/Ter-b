package com.example.location

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.data.BackendException
import com.example.data.Backends
import com.example.data.Prefs
import com.example.model.GeoCoordinate
import com.example.model.TerbStrings
import com.example.util.Notifier
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Shares the courier's position while they carry an order, also when they switch
 * to Google Maps. It runs only between accepting and delivering, always with a
 * visible notification, and never needs the "allow all the time" permission.
 */
class CourierLocationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var orderIds: List<String> = emptyList()
    private var listening = false

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val l = result.lastLocation ?: return
            val backend = Backends.get(this@CourierLocationService)
            orderIds.forEach { id ->
                scope.launch {
                    try {
                        backend.updateCourierLocation(id, GeoCoordinate(l.latitude, l.longitude))
                    } catch (e: BackendException) {
                        // Delivered, cancelled or reassigned elsewhere: stop following the courier.
                        if (e.key == "err_order_changed") {
                            orderIds = orderIds - id
                            if (orderIds.isEmpty()) stopSelf()
                        }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        orderIds = intent?.getStringArrayListExtra(EXTRA_ORDERS).orEmpty()
        if (orderIds.isEmpty() || !LocationHelper.hasPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val lang = Prefs(this).language
        val notification = Notifier.builder(this, Notifier.LOCATION)
            .setContentTitle(TerbStrings.get("sharing_location", lang))
            .setContentText(TerbStrings.get("sharing_location_desc", lang))
            .setOngoing(true).build()
        try {
            ServiceCompat.startForeground(
                this, 1, notification,
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            )
        } catch (e: RuntimeException) {
            // Android refuses this when the app is no longer visible. It restarts the next time the courier opens Terb.
            stopSelf()
            return START_NOT_STICKY
        }
        if (!listening) {
            listening = true
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 15_000)
                .setMinUpdateDistanceMeters(25f).build()
            LocationServices.getFusedLocationProviderClient(this)
                .requestLocationUpdates(request, callback, Looper.getMainLooper())
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(callback)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_ORDERS = "orders"

        fun sync(context: Context, orderIds: List<String>) {
            val intent = Intent(context, CourierLocationService::class.java)
            if (orderIds.isEmpty() || !LocationHelper.hasPermission(context)) {
                context.stopService(intent)
            } else {
                // startService, not startForegroundService: Android kills an app that promised a foreground
                // service and is then refused one. This simply fails when the app is not visible.
                runCatching {
                    context.startService(intent.putStringArrayListExtra(EXTRA_ORDERS, ArrayList(orderIds)))
                }
            }
        }
    }
}
