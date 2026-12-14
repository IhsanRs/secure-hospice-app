package com.example.hospiceapp.data

import com.example.hospiceapp.security.Session

sealed class LoginResult {
    data class Success(val staff: Staff) : LoginResult()
    data object InvalidCredentials : LoginResult()
    data object Locked : LoginResult()
    data object Inactive : LoginResult()
}

class AuthRepository(private val dao: StaffDao) {

    companion object { const val MAX_ATTEMPTS = 5 }

    suspend fun login(username: String, password: CharArray): LoginResult {
        val staff = dao.findByUsername(username.trim()) ?: return LoginResult.InvalidCredentials

        if (!staff.isActive) {
            Audit.log("LOGIN_BLOCKED_INACTIVE", "STAFF", staff.id, staff.id, staff.username)
            return LoginResult.Inactive
        }
        if (staff.failedAttempts >= MAX_ATTEMPTS) {
            Audit.log("LOGIN_BLOCKED_LOCKED", "STAFF", staff.id, staff.id, staff.username)
            return LoginResult.Locked
        }

        return if (PasswordHasher.matches(password, staff.salt, staff.passwordHash)) {
            val updated = staff.copy(failedAttempts = 0, lastLoginAt = System.currentTimeMillis())
            dao.update(updated)
            Audit.log("LOGIN_SUCCESS", "STAFF", staff.id, staff.id, staff.username)
            LoginResult.Success(updated)
        } else {
            dao.update(staff.copy(failedAttempts = staff.failedAttempts + 1))
            Audit.log("LOGIN_FAILED", "STAFF", staff.id, staff.id, staff.username)
            LoginResult.InvalidCredentials
        }
    }

    suspend fun createStaff(username: String, fullName: String, role: Role, password: CharArray): Long {
        require(username.matches(Regex("^[a-zA-Z0-9._-]{3,30}$"))) { "Invalid username" }
        require(password.size >= 8) { "Password must be at least 8 characters" }
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash(password, salt)
        return dao.insert(
            Staff(
                username = username.trim(),
                fullName = fullName.trim(),
                role = role.name,
                passwordHash = PasswordHasher.encode(hash),
                salt = PasswordHasher.encode(salt)
            )
        )
    }

    suspend fun createStaffAsAdmin(username: String, fullName: String, role: Role, password: CharArray): Long {
        if (Session.role != Role.ADMIN) throw SecurityException("Admin only")
        val id = createStaff(username, fullName, role, password)
        Audit.log("STAFF_CREATED", "STAFF", id)
        return id
    }

    suspend fun unlockStaff(id: Long) {
        if (Session.role != Role.ADMIN) throw SecurityException("Admin only")
        dao.resetFailedAttempts(id)
        Audit.log("STAFF_UNLOCKED", "STAFF", id)
    }

    // DEMO ONLY: synthetic accounts so each role can be tested
    suspend fun seedDemoStaffIfEmpty() {
        if (dao.count() > 0) return
        createStaff("admin", "Test Admin", Role.ADMIN, "Admin#12345".toCharArray())
        createStaff("doctor1", "Test Doctor", Role.DOCTOR, "Doctor#12345".toCharArray())
        createStaff("nurse1", "Test Nurse", Role.NURSE, "Nurse#12345".toCharArray())
        createStaff("hca1", "Test HCA", Role.HCA, "Hca#123456".toCharArray())
        createStaff("reception1", "Test Receptionist", Role.RECEPTIONIST, "Recep#12345".toCharArray())
    }
}