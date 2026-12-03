package cl.miguelmena.sensorrack

import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class TelemetriaRepository(private val dbHelper: RackDbHelper) {

    private val dbUrl = "https://sensor-rack-iot-default-rtdb.firebaseio.com"
    private val database = FirebaseDatabase.getInstance(dbUrl)

    fun obtenerDesdeSqlite(deviceId: String = "sensor_rack", limite: Int = 50): List<TelemetriaRecord> {
        return dbHelper.consultarTelemetria(deviceId, limite)
    }

    suspend fun sincronizarYConsultarFirebase(
        deviceId: String = "sensor_rack",
        limite: Int = 50
    ): List<TelemetriaRecord> {
        val ref = database.getReference("telemetria").child(deviceId)
        val snapshot = ref.orderByChild("timestamp_ms").limitToLast(limite).get().await()

        val resultados = mutableListOf<TelemetriaRecord>()
        for (child in snapshot.children) {
            val temp = (child.child("temperatura").value as? Number)?.toDouble() ?: continue
            val hum = (child.child("humedad").value as? Number)?.toDouble() ?: continue
            val ext = child.child("extractor").getValue(Boolean::class.java) ?: false
            val modo = child.child("modo").getValue(String::class.java) ?: "AUTO"
            val ts = (child.child("timestamp_ms").value as? Number)?.toLong() ?: 0L
            val dev = child.child("device_id").getValue(String::class.java) ?: deviceId

            val record = TelemetriaRecord(
                deviceId = dev,
                temperatura = temp,
                humedad = hum,
                extractor = ext,
                modo = modo,
                timestampMs = ts
            )
            dbHelper.insertarTelemetria(record)
            resultados.add(record)
        }
        return resultados.sortedByDescending { it.timestampMs }
    }
}