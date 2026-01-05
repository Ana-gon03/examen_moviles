package com.escom.locationtracker.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.escom.locationtracker.R
import com.escom.locationtracker.data.LocationEntity
import java.text.SimpleDateFormat
import java.util.*

class LocationAdapter : ListAdapter<LocationEntity, LocationAdapter.LocationViewHolder>(LocationDiffCallback()) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

    class LocationViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val tvDateTime: TextView = view.findViewById(R.id.tvDateTime)
        val tvLat: TextView = view.findViewById(R.id.tvLat)
        val tvLon: TextView = view.findViewById(R.id.tvLon)
        val tvAcc: TextView = view.findViewById(R.id.tvAcc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LocationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_location, parent, false)
        return LocationViewHolder(view)
    }

    override fun onBindViewHolder(holder: LocationViewHolder, position: Int) {
        val location = getItem(position)

        holder.tvDateTime.text = dateFormat.format(Date(location.timestamp))
        holder.tvLat.text = "Lat: ${String.format("%.6f", location.latitude)}"
        holder.tvLon.text = "Lon: ${String.format("%.6f", location.longitude)}"
        holder.tvAcc.text = "Precisión: ${String.format("%.1f", location.accuracy)} m"
    }
}

class LocationDiffCallback : DiffUtil.ItemCallback<LocationEntity>() {
    override fun areItemsTheSame(oldItem: LocationEntity, newItem: LocationEntity): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: LocationEntity, newItem: LocationEntity): Boolean {
        return oldItem == newItem
    }
}