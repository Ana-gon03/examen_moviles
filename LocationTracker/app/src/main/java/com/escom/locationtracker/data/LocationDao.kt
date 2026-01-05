package com.escom.locationtracker.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface LocationDao {

    @Insert
    suspend fun insertLocation(location: LocationEntity)

    @Query("SELECT * FROM locations ORDER BY timestamp DESC")
    fun getAllLocations(): LiveData<List<LocationEntity>>

    @Query("DELETE FROM locations")
    suspend fun deleteAllLocations()

    @Query("SELECT COUNT(*) FROM locations")
    suspend fun getLocationCount(): Int
}