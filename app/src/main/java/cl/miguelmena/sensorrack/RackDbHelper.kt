package cl.miguelmena.sensorrack

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class TelemetriaRecord(
    val id: Long = 0,
    val deviceId: String,
    val temperatura: Double,
    val humedad: Double,
    val extractor: Boolean,
    val modo: String,
    val timestampMs: Long
)

class RackDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "rack_telemetria.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_TELEMETRIA = "telemetria"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLE_TELEMETRIA (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                device_id TEXT NOT NULL,
                temperatura REAL NOT NULL,
                humedad REAL NOT NULL,
                extractor INTEGER NOT NULL,
                modo TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL UNIQUE
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TELEMETRIA")
        onCreate(db)
    }

    fun insertarTelemetria(record: TelemetriaRecord): Long {
        val values = ContentValues().apply {
            put("device_id", record.deviceId)
            put("temperatura", record.temperatura)
            put("humedad", record.humedad)
            put("extractor", if (record.extractor) 1 else 0)
            put("modo", record.modo)
            put("timestamp_ms", record.timestampMs)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_TELEMETRIA,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    fun consultarTelemetria(deviceId: String = "sensor_rack", limite: Int = 50): List<TelemetriaRecord> {
        val lista = mutableListOf<TelemetriaRecord>()
        readableDatabase.query(
            TABLE_TELEMETRIA,
            null,
            "device_id = ?",
            arrayOf(deviceId),
            null,
            null,
            "timestamp_ms DESC",
            limite.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                lista.add(
                    TelemetriaRecord(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        deviceId = cursor.getString(cursor.getColumnIndexOrThrow("device_id")),
                        temperatura = cursor.getDouble(cursor.getColumnIndexOrThrow("temperatura")),
                        humedad = cursor.getDouble(cursor.getColumnIndexOrThrow("humedad")),
                        extractor = cursor.getInt(cursor.getColumnIndexOrThrow("extractor")) == 1,
                        modo = cursor.getString(cursor.getColumnIndexOrThrow("modo")),
                        timestampMs = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp_ms"))
                    )
                )
            }
        }
        return lista
    }
}