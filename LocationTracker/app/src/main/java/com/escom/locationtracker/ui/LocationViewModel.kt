package com.escom.locationtracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.escom.locationtracker.data.AppDatabase
import com.escom.locationtracker.data.LocationEntity
import kotlinx.coroutines.launch

class LocationViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)

    // LiveData para las ubicaciones
    private val _locations = MutableLiveData<List<LocationEntity>>()
    val locations: LiveData<List<LocationEntity>> = _locations

    // Estado del rastreo
    private val _isTracking = MutableLiveData(false)
    val isTracking: LiveData<Boolean> = _isTracking

    // Ubicación actual
    private val _currentLocation = MutableLiveData<Pair<Double, Double>?>()
    val currentLocation: LiveData<Pair<Double, Double>?> = _currentLocation

    // Precisión
    private val _accuracy = MutableLiveData<Float>()
    val accuracy: LiveData<Float> = _accuracy

    init {
        loadLocations()
    }

    private fun loadLocations() {
        viewModelScope.launch {
            val locationsList = database.locationDao().getAllLocations()
            _locations.value = locationsList
        }
    }

    fun getAllLocations(): LiveData<List<LocationEntity>> = locations

    fun startTracking() {
        _isTracking.value = true
    }

    fun stopTracking() {
        _isTracking.value = false
    }

    fun updateCurrentLocation(latitude: Double, longitude: Double, acc: Float) {
        _currentLocation.value = Pair(latitude, longitude)
        _accuracy.value = acc
    }

    fun deleteAllLocations() {
        viewModelScope.launch {
            database.locationDao().deleteAllLocations()
            loadLocations() // Recargar después de borrar
        }
    }

    fun refreshLocations() {
        loadLocations()
    }
}