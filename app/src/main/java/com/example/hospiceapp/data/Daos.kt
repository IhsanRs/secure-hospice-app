package com.example.hospiceapp.data

import androidx.room.*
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

    // Parameterised query: user input is bound, never concatenated into SQL
    @Query(
        "SELECT * FROM patients WHERE firstName LIKE '%' || :q || '%' " +
                "OR lastName LIKE '%' || :q || '%' ORDER BY lastName"
    )
    fun search(q: String): Flow<List<Patient>>
}