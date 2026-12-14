package com.example.hospiceapp.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Role { ADMIN, DOCTOR, NURSE, HCA, RECEPTIONIST }

@Entity(tableName = "staff", indices = [Index(value = ["username"], unique = true)])
data class Staff(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val fullName: String,
    val role: String,
    val passwordHash: String,
    val salt: String,
    val isActive: Boolean = true,
    val failedAttempts: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long? = null
)

@Entity(tableName = "patients")
data class Patient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val dateOfBirth: String,
    val phone: String,
    val nextOfKinName: String,
    val nextOfKinPhone: String,
    val admissionDate: String,
    val careTeam: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "appointments",
    foreignKeys = [
        ForeignKey(entity = Patient::class, parentColumns = ["id"], childColumns = ["patientId"]),
        ForeignKey(entity = Staff::class, parentColumns = ["id"], childColumns = ["staffId"])
    ],
    indices = [Index("patientId"), Index("staffId"), Index("startTime")]
)
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val staffId: Long,
    val startTime: Long,
    val endTime: Long,
    val type: String,                 // APPOINTMENT or VISIT
    val notes: String = "",
    val status: String = "SCHEDULED", // SCHEDULED or CANCELLED
    val createdByStaffId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

enum class RecordType { SYMPTOM, OBSERVATION, NOTE, CARE_PLAN }

@Entity(
    tableName = "care_records",
    foreignKeys = [
        ForeignKey(entity = Patient::class, parentColumns = ["id"], childColumns = ["patientId"]),
        ForeignKey(entity = Staff::class, parentColumns = ["id"], childColumns = ["authorStaffId"])
    ],
    indices = [Index("patientId"), Index("authorStaffId")]
)
data class CareRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val authorStaffId: Long,
    val type: String,
    val contentEncrypted: String,   // AES-GCM ciphertext, never plain text
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedByStaffId: Long = 0
)

@Entity(tableName = "audit_log", indices = [Index("timestamp")])
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val staffId: Long,
    val username: String,
    val action: String,
    val targetType: String = "",
    val targetId: Long = 0
)