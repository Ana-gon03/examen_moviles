package com.escom.locationtracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.escom.locationtracker.ui.LocationViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: LocationViewModel
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    // Views
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView
    private lateinit var tvAccuracy: TextView
    private lateinit var statusIcon: ImageView
    private lateinit var statusText: TextView
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnHistory: Button
    private lateinit var btnClear: Button
    private lateinit var rgInterval: RadioGroup
    private lateinit var switchNotification: Switch

    // Permisos
    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val LOCATION_PERMISSION_REQUEST = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LocationViewModel::class.java]

        // Inicializar cliente de ubicación
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Inicializar vistas
        initializeViews()

        // Configurar observadores
        setupObservers()

        // Configurar listeners
        setupListeners()

        // Verificar permisos
        checkLocationPermissions()
    }

    private fun initializeViews() {
        tvLatitude = findViewById(R.id.tvLatitude)
        tvLongitude = findViewById(R.id.tvLongitude)
        tvAccuracy = findViewById(R.id.tvAccuracy)
        statusIcon = findViewById(R.id.statusIcon)
        statusText = findViewById(R.id.statusText)
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnHistory = findViewById(R.id.btnHistory)
        btnClear = findViewById(R.id.btnClear)
        rgInterval = findViewById(R.id.rgInterval)
        switchNotification = findViewById(R.id.switchNotification)
    }

    private fun setupObservers() {
        viewModel.isTracking.observe(this) { isTracking ->
            updateTrackingUI(isTracking)
        }

        viewModel.currentLocation.observe(this) { location ->
            location?.let {
                tvLatitude.text = String.format("%.6f", it.first)
                tvLongitude.text = String.format("%.6f", it.second)
            }
        }

        viewModel.accuracy.observe(this) { accuracy ->
            tvAccuracy.text = String.format("%.1f m", accuracy)
        }
    }

    private fun setupListeners() {
        btnStart.setOnClickListener {
            if (checkLocationPermissions()) {
                startLocationTracking()
            }
        }

        btnStop.setOnClickListener {
            stopLocationTracking()
        }

        btnHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }

        btnClear.setOnClickListener {
            showClearHistoryDialog()
        }

        rgInterval.setOnCheckedChangeListener { _, checkedId ->
            val interval = when (checkedId) {
                R.id.rb10s -> "10"
                R.id.rb60s -> "60"
                R.id.rb5min -> "300"
                else -> "60"
            }
            getSharedPreferences("location_prefs", MODE_PRIVATE)
                .edit()
                .putString("update_interval", interval)
                .apply()
        }

        // Cargar intervalo guardado
        val savedInterval = getSharedPreferences("location_prefs", MODE_PRIVATE)
            .getString("update_interval", "60") ?: "60"

        when (savedInterval) {
            "10" -> rgInterval.check(R.id.rb10s)
            "60" -> rgInterval.check(R.id.rb60s)
            "300" -> rgInterval.check(R.id.rb5min)
        }
    }

    private fun checkLocationPermissions(): Boolean {
        return if (hasLocationPermissions()) {
            true
        } else {
            requestLocationPermissions()
            false
        }
    }

    private fun hasLocationPermissions(): Boolean {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocationGranted && coarseLocationGranted
    }

    private fun requestLocationPermissions() {
        ActivityCompat.requestPermissions(
            this,
            locationPermissions,
            LOCATION_PERMISSION_REQUEST
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                startLocationTracking()
            } else {
                Toast.makeText(this, "Permisos de ubicación denegados", Toast.LENGTH_LONG).show()
            }
        }
    }

    // En MainActivity.kt, en startLocationTracking():
    private fun startLocationTracking() {
        if (!hasLocationPermissions()) {
            requestLocationPermissions()
            return
        }

        val interval = when {
            findViewById<RadioButton>(R.id.rb10s).isChecked -> 10000L
            findViewById<RadioButton>(R.id.rb60s).isChecked -> 60000L
            findViewById<RadioButton>(R.id.rb5min).isChecked -> 300000L
            else -> 60000L
        }

        LocationTrackingService.startService(this, interval)
        viewModel.startTracking()
        getCurrentLocation()
    }

    // En stopLocationTracking():
    private fun stopLocationTracking() {
        LocationTrackingService.stopService(this)
        viewModel.stopTracking()
    }


    private fun getCurrentLocation() {
        if (!hasLocationPermissions()) return

        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    location?.let {
                        viewModel.updateCurrentLocation(
                            it.latitude,
                            it.longitude,
                            it.accuracy
                        )
                    }
                }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun updateTrackingUI(isTracking: Boolean) {
        if (isTracking) {
            statusIcon.setImageResource(R.drawable.ic_location_on)
            statusText.text = "Rastreo Activo"
            btnStart.isEnabled = false
            btnStop.isEnabled = true
        } else {
            statusIcon.setImageResource(R.drawable.ic_location_off)
            statusText.text = "Rastreo Inactivo"
            btnStart.isEnabled = true
            btnStop.isEnabled = false
        }
    }

    private fun showClearHistoryDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Limpiar Historial")
            .setMessage("¿Estás seguro de que deseas eliminar todo el historial de ubicaciones?")
            .setPositiveButton("Sí") { _, _ ->
                viewModel.deleteAllLocations()
                Toast.makeText(this, "Historial eliminado", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Detener servicio si la actividad se cierra
        stopLocationTracking()
    }
}