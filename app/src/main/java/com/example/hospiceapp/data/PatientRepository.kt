package com.example.hospiceapp.data

import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import kotlinx.coroutines.flow.Flow

class PatientRepository(private val dao: PatientDao) {

    fun observe(query: String): Flow<List<Patient>> {
        requireLoggedIn()
        return if (query.isBlank()) dao.observeAll() else dao.search(query.trim())
    }

    suspend fun create(patient: Patient): Long {
        val role = requireLoggedIn()
        if (!Permissions.canCreatePatients(role)) throw SecurityException("Not permitted")
        return dao.insert(patient.copy(id = 0))
    }

    suspend fun update(patient: Patient) {
        val role = requireLoggedIn()
        if (!Permissions.canEditPatients(role)) throw SecurityException("Not permitted")
        dao.update(patient)
    }

    private fun requireLoggedIn(): Role = Session.role ?: throw SecurityException("Not logged in")
}