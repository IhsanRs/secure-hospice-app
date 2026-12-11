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