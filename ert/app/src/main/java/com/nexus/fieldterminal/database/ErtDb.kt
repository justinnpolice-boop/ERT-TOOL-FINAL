package com.nexus.fieldterminal.database

import android.content.Context
import androidx.room.*

@Entity(tableName = "institutions", indices = [Index(value = ["name", "latitude", "longitude"], unique = true)])
data class Institution(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val category: String, val address: String,
    val latitude: Double, val longitude: Double, val source: String, val updatedAt: Long
)

@Entity(tableName = "gps_history")
data class GpsPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double, val longitude: Double,
    val speed: Float?, val altitude: Double?, val accuracy: Float?, val timestamp: Long
)

@Entity(tableName = "system_logs")
data class LogRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val module: String, val level: String, val message: String, val timestamp: Long
)

@Entity(tableName = "audit")
data class AuditRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long, val operator: String, val kind: String, val maskedTerm: String,
    val reason: String, val mode: String, val status: String, val ok: Boolean
)

@Dao
interface ErtDao {
    @Insert suspend fun insertAudit(a: AuditRow)
    @Query("SELECT * FROM audit ORDER BY ts DESC LIMIT :n") suspend fun lastAudit(n: Int): List<AuditRow>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertInstitution(i: Institution): Long
    @Query("SELECT COUNT(*) FROM institutions") suspend fun countInstitutions(): Int
    @Insert suspend fun insertGps(p: GpsPoint)
    @Query("SELECT COUNT(*) FROM gps_history") suspend fun countGps(): Int
    @Query("DELETE FROM gps_history") suspend fun clearGps()
    @Query("SELECT * FROM institutions ORDER BY name") suspend fun allInstitutions(): List<Institution>
    @Query("DELETE FROM institutions") suspend fun clearInstitutions()
    @Insert suspend fun insertLog(l: LogRow)
}

@Database(entities = [Institution::class, GpsPoint::class, LogRow::class, AuditRow::class], version = 2, exportSchema = false)
abstract class ErtDb : RoomDatabase() {
    abstract fun dao(): ErtDao

    companion object {
        @Volatile private var inst: ErtDb? = null
        fun get(c: Context): ErtDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, ErtDb::class.java, "ert.db").fallbackToDestructiveMigration().build().also { inst = it }
        }
    }
}
