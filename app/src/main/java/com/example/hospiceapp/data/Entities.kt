package com.example.hospiceapp.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Role { ADMIN, DOCTOR, NURSE, HCA, RECEPTIONIST }

@Entity(tableName = "staff", indices = [Index(value = ["username"], unique = true)])
data class Staff(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val fullName: String,
    val role: String,              // Role.name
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
    val dateOfBirth: String,       // e.g. 1950-03-14 (synthetic)
    val phone: String,
    val nextOfKinName: String,
    val nextOfKinPhone: String,
    val admissionDate: String,
    val careTeam: String,
    val createdAt: Long = System.currentTimeMillis()
)