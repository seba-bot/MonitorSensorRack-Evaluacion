package cl.miguelmena.sensorrack

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DashboardActivity : AppCompatActivity() {

    private lateinit var dbHelper: RackDbHelper
    private lateinit var repository: TelemetriaRepository

    private lateinit var tvUsuarioActivo: TextView
    private lateinit var tvFuenteActual: TextView
    private lateinit var tvTelemetriaRack: TextView
    private lateinit var tvEstadoExtractor: TextView
    private lateinit var tvHistorial: TextView
    private lateinit var btnConsultarFirebase: Button
    private lateinit var btnConsultarSqlite: Button
    private lateinit var btnCerrarSesion: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        dbHelper = RackDbHelper(this)
        repository = TelemetriaRepository(dbHelper)

        tvUsuarioActivo = findViewById(R.id.tvUsuarioActivo)
        tvFuenteActual = findViewById(R.id.tvFuenteActual)
        tvTelemetriaRack = findViewById(R.id.tvTelemetriaRack)
        tvEstadoExtractor = findViewById(R.id.tvEstadoExtractor)
        tvHistorial = findViewById(R.id.tvHistorial)
        btnConsultarFirebase = findViewById(R.id.btnConsultarFirebase)
        btnConsultarSqlite = findViewById(R.id.btnConsultarSqlite)
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion)

        val correo = FirebaseAuth.getInstance().currentUser?.email ?: "Usuario autenticado"
        tvUsuarioActivo.text = "Usuario autorizado: $correo"

        btnConsultarFirebase.setOnClickListener {
            cargarDesdeNubeYSincronizar()
        }

        btnConsultarSqlite.setOnClickListener {
            cargarSoloDesdeSqlite()
        }

        btnCerrarSesion.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        cargarDesdeNubeYSincronizar()
    }


    fun cargarDesdeNubeYSincronizar() {
        lifecycleScope.launch {
            btnConsultarFirebase.isEnabled = false
            try {
                val registrosNube = repository.sincronizarYConsultarFirebase("sensor_rack", limite = 20)
                Log.d("Dashboard", "Registros desde Firebase: ${registrosNube.size}")
                mostrarRegistros(registrosNube, fuente = "FIREBASE (Nube + SQLite)")
            } catch (e: Exception) {
                Log.e("Dashboard", "Error al leer Firebase, usando SQLite", e)
                Toast.makeText(
                    this@DashboardActivity,
                    "No se pudo consultar Firebase; leyendo SQLite local",
                    Toast.LENGTH_SHORT
                ).show()
                cargarSoloDesdeSqlite()
            } finally {
                btnConsultarFirebase.isEnabled = true
            }
        }
    }


    fun cargarSoloDesdeSqlite() {
        val registrosLocales = repository.obtenerDesdeSqlite("sensor_rack", limite = 20)
        Log.d("Dashboard", "Registros desde SQLite: ${registrosLocales.size}")
        mostrarRegistros(registrosLocales, fuente = "SQLITE (Local)")
    }

    private fun mostrarRegistros(registros: List<TelemetriaRecord>, fuente: String) {
        tvFuenteActual.text = "Fuente: $fuente (${registros.size} registros)"

        val ultimo = registros.firstOrNull()
        if (ultimo != null) {
            tvTelemetriaRack.text = "Temperatura: ${ultimo.temperatura} °C | Humedad: ${ultimo.humedad} %"
            val estadoFan = if (ultimo.extractor) "ENCENDIDO" else "APAGADO"
            tvEstadoExtractor.text = "Extractor: $estadoFan | Modo: ${ultimo.modo}"
        } else {
            tvTelemetriaRack.text = "Temperatura: -- °C | Humedad: -- %"
            tvEstadoExtractor.text = "Extractor: -- | Modo: --"
        }

        if (registros.isEmpty()) {
            tvHistorial.text = "No hay registros disponibles en esta fuente."
            return
        }

        val sb = StringBuilder()
        for (item in registros.take(10)) {
            val hora = formatearTimestamp(item.timestampMs)
            val fan = if (item.extractor) "ON" else "OFF"
            sb.append("• [$hora] ${item.temperatura}°C | ${item.humedad}% | Fan:$fan (${item.modo})\n")
        }
        tvHistorial.text = sb.toString().trim()
    }

    private fun formatearTimestamp(tsMs: Long): String {
        if (tsMs < 1_000_000_000_000L) {
            return "t=${tsMs}ms"
        }
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(tsMs))
    }
}