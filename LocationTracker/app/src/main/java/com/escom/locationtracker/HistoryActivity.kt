package com.escom.locationtracker

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.escom.locationtracker.data.LocationEntity  // ¡Falta este import!
import com.escom.locationtracker.ui.LocationViewModel
import java.text.SimpleDateFormat
import java.util.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var viewModel: LocationViewModel
    private lateinit var listView: ListView
    private lateinit var emptyTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // Configurar toolbar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Historial de Ubicaciones"

        // Inicializar vistas
        listView = findViewById(R.id.listView)
        emptyTextView = findViewById(R.id.emptyTextView)

        // Inicializar ViewModel
        viewModel = ViewModelProvider(this)[LocationViewModel::class.java]

        // Configurar ListView
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        listView.adapter = adapter

        // Observar las ubicaciones
        viewModel.locations.observe(this) { locations ->
            if (locations.isEmpty()) {
                emptyTextView.text = "No hay ubicaciones registradas"
                adapter.clear()
            } else {
                emptyTextView.text = ""
                val items = locations.map { location ->
                    formatLocation(location)
                }
                adapter.clear()
                adapter.addAll(items)
            }
        }
    }

    private fun formatLocation(location: LocationEntity): String {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        return "📍 ${dateFormat.format(Date(location.timestamp))}\n" +
                "Lat: ${String.format("%.6f", location.latitude)}\n" +
                "Lon: ${String.format("%.6f", location.longitude)}\n" +
                "Precisión: ${String.format("%.1f", location.accuracy)} m"
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}