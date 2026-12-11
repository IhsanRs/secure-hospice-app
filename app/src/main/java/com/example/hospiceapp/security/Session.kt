package com.example.hospiceapp.security

import com.example.hospiceapp.data.Role
import com.example.hospiceapp.data.Staff

object Session {
    const val TIMEOUT_MS = 5 * 60 * 1000L

    @Volatile
    var currentStaff: Staff? = null
        private set

    @Volatile
    private var lastActivity = System.currentTimeMillis()

    val role: Role?
        get() = currentStaff?.let { runCatching { Role.valueOf(it.role) }.getOrNull() }

    fun start(staff: Staff) {
        currentStaff = staff
        touch()
    }

    fun end() { currentStaff = null }

    fun touch() { lastActivity = System.currentTimeMillis() }

    fun isExpired(): Boolean =
        currentStaff != null && System.currentTimeMillis() - lastActivity > TIMEOUT_MS
}

object Permissions {
    fun canManageStaff(role: Role) = role == Role.ADMIN
    fun canCreatePatients(role: Role) = role == Role.RECEPTIONIST
    fun canEditPatients(role: Role) =
        role == Role.DOCTOR || role == Role.NURSE || role == Role.RECEPTIONIST
    fun canManageAppointments(role: Role) =
        role == Role.DOCTOR || role == Role.NURSE || role == Role.RECEPTIONIST
}