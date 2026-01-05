package com.escom.locationtracker

import android.app.*
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.escom.locationtracker.data.AppDatabase
import com.escom.locationtracker.data.LocationEntity
import com.google.android.gms.location.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LocationTrackingService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var notificationManager: NotificationManager
    private lateinit var database: AppDatabase

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    // Intervalo de actualización (en milisegundos)
    private var updateInterval: Long = 60000L // 60 segundos por defecto

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        database = AppDatabase.getDatabase(this)

        createLocationCallback()
        createNotificationChannel()

        // Obtener intervalo desde las preferencias compartidas básicas
        val prefs = getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
        updateInterval = when (prefs.getString("update_interval", "60")) {
            "10" -> 10000L
            "60" -> 60000L
            "300" -> 300000L
            else -> 60000L
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Obtener intervalo si viene en el intent
        intent?.getLongExtra("update_interval", updateInterval)?.let {
            updateInterval = it
        }

        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
        startLocationUpdates()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    saveLocationToDatabase(location)
                }
            }
        }
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.create().apply {
            interval = updateInterval
            fastestInterval = 5000
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun saveLocationToDatabase(location: Location) {
        serviceScope.launch {
            val locationEntity = LocationEntity(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.accuracy
            )
            database.locationDao().insertLocation(locationEntity)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Rastreo de Ubicación",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Canal para notificaciones de rastreo de ubicación"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Rastreo Activo")
            .setContentText("Actualizando cada ${updateInterval / 1000} segundos")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation) // Ícono del sistema
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    companion object {
        const val CHANNEL_ID = "location_tracking_channel"
        const val NOTIFICATION_ID = 1

        fun startService(context: Context, interval: Long = 60000L) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                putExtra("update_interval", interval)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            context.stopService(intent)
        }
    }
}