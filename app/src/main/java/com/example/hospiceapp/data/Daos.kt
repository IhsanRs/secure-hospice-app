package com.example.hospiceapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StaffDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(staff: Staff): Long

    @Update
    suspend fun update(staff: Staff)

    @Query("SELECT * FROM staff WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): Staff?

    @Query("SELECT COUNT(*) FROM staff")
    suspend fun count(): Int

    @Query("SELECT * FROM staff ORDER BY fullName")
    fun observeAll(): Flow<List<Staff>>

    @Query("UPDATE staff SET failedAttempts = 0 WHERE id = :id")
    suspend fun resetFailedAttempts(id: Long)
}

@Dao
interface PatientDao {
    @Insert
    suspend fun insert(patient: Patient): Long

    @Update
    suspend fun update(patient: Patient)

    @Query("SELECT * FROM patients WHERE id = :id")
    suspend fun getById(id: Long): Patient?

    @Query("SELECT * FROM patients ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<Patient>>

    @Query(
        "SELECT * FROM patients WHERE firstName LIKE '%' || :q || '%' " +
                "OR lastName LIKE '%' || :q || '%' ORDER BY lastName"
    )
    fun search(q: String): Flow<List<Patient>>
}


data class AppointmentView(
    val id: Long,
    val patientName: String,
    val staffName: String,
    val startTime: Long,
    val endTime: Long,
    val type: String,
    val status: String,
    val notes: String
)

@Dao
interface AppointmentDao {
    @Insert
    suspend fun insert(appointment: Appointment): Long

    @Query("UPDATE appointments SET status = 'CANCELLED' WHERE id = :id")
    suspend fun cancel(id: Long)


    @Query(
        "SELECT COUNT(*) FROM appointments " +
                "WHERE status = 'SCHEDULED' AND id != :excludeId " +
                "AND (staffId = :staffId OR patientId = :patientId) " +
                "AND startTime < :endTime AND endTime > :startTime"
    )
    suspend fun countClashes(
        staffId: Long,
        patientId: Long,
        startTime: Long,
        endTime: Long,
        excludeId: Long
    ): Int

    @Query(
        "SELECT a.id AS id, " +
                "p.firstName || ' ' || p.lastName AS patientName, " +
                "s.fullName AS staffName, " +
                "a.startTime AS startTime, a.endTime AS endTime, " +
                "a.type AS type, a.status AS status, a.notes AS notes " +
                "FROM appointments a " +
                "JOIN patients p ON p.id = a.patientId " +
                "JOIN staff s ON s.id = a.staffId " +
                "ORDER BY a.startTime"
    )
    fun observeAll(): Flow<List<AppointmentView>>
}

data class CareRecordRow(
    val id: Long,
    val patientId: Long,
    val type: String,
    val contentEncrypted: String,
    val authorName: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class EncryptedExport(
    val id: Long,
    val patientId: Long,
    val type: String,
    val contentEncrypted: String
)

@Dao
interface CareRecordDao {
    @Insert
    suspend fun insert(record: CareRecord): Long

    @Query("SELECT type FROM care_records WHERE id = :id")
    suspend fun getType(id: Long): String?

    @Query(
        "UPDATE care_records SET contentEncrypted = :content, updatedAt = :updatedAt, " +
                "updatedByStaffId = :staffId WHERE id = :id"
    )
    suspend fun updateContent(id: Long, content: String, updatedAt: Long, staffId: Long)

    @Query(
        "SELECT r.id AS id, r.patientId AS patientId, r.type AS type, " +
                "r.contentEncrypted AS contentEncrypted, s.fullName AS authorName, " +
                "r.createdAt AS createdAt, r.updatedAt AS updatedAt " +
                "FROM care_records r JOIN staff s ON s.id = r.authorStaffId " +
                "WHERE r.patientId = :patientId ORDER BY r.createdAt DESC"
    )
    fun observeForPatient(patientId: Long): Flow<List<CareRecordRow>>

    @Query("SELECT id, patientId, type, contentEncrypted FROM care_records WHERE patientId = :patientId")
    suspend fun exportForPatient(patientId: Long): List<EncryptedExport>
}

@Dao
interface AuditDao {
    @Insert
    suspend fun insert(entry: AuditLog)

    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<AuditLog>>
}