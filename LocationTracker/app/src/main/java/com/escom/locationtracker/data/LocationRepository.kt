package com.escom.locationtracker.data

import kotlinx.coroutines.flow.Flow

class LocationRepository(private val locationDao: LocationDao) {

    fun getAllLocations(): Flow<List<LocationEntity>> = locationDao.getAllLocations()

    suspend fun insertLocation(location: LocationEntity) =
        locationDao.insertLocation(location)

    suspend fun deleteAllLocations() = locationDao.deleteAllLocations()

    suspend fun getLocationCount(): Int = locationDao.getLocationCount()
}