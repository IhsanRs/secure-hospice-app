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
        val id = dao.insert(patient.copy(id = 0))
        Audit.log("PATIENT_CREATED", "PATIENT", id)
        return id
    }

    suspend fun update(patient: Patient) {
        val role = requireLoggedIn()
        if (!Permissions.canEditPatients(role)) throw SecurityException("Not permitted")
        dao.update(patient)
        Audit.log("PATIENT_UPDATED", "PATIENT", patient.id)
    }

    private fun requireLoggedIn(): Role = Session.role ?: throw SecurityException("Not logged in")
}