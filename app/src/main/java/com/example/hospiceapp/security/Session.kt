package com.example.hospiceapp.security

import com.example.hospiceapp.data.Role
import com.example.hospiceapp.data.Staff

object Session {
    @Volatile
    var currentStaff: Staff? = null
        private set

    val role: Role?
        get() = currentStaff?.let { runCatching { Role.valueOf(it.role) }.getOrNull() }

    fun start(staff: Staff) { currentStaff = staff }
    fun end() { currentStaff = null }
}

object Permissions {
    fun canManageStaff(role: Role) = role == Role.ADMIN
    fun canCreatePatients(role: Role) = role == Role.RECEPTIONIST
    fun canEditPatients(role: Role) =
        role == Role.DOCTOR || role == Role.NURSE || role == Role.RECEPTIONIST
}