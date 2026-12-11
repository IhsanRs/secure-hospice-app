package com.example.hospiceapp.data

import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import kotlinx.coroutines.flow.Flow

sealed class BookingResult {
    data object Saved : BookingResult()
    data object Clash : BookingResult()
    data object InvalidTime : BookingResult()
}

class AppointmentRepository(private val dao: AppointmentDao) {

    fun observeAll(): Flow<List<AppointmentView>> {
        requireLoggedIn()
        return dao.observeAll()
    }

    suspend fun book(appointment: Appointment): BookingResult {
        val role = requireLoggedIn()
        if (!Permissions.canManageAppointments(role)) throw SecurityException("Not permitted")
        if (appointment.endTime <= appointment.startTime) return BookingResult.InvalidTime

        val clashes = dao.countClashes(
            staffId = appointment.staffId,
            patientId = appointment.patientId,
            startTime = appointment.startTime,
            endTime = appointment.endTime,
            excludeId = 0
        )
        if (clashes > 0) return BookingResult.Clash

        val creator = Session.currentStaff?.id ?: throw SecurityException("Not logged in")
        dao.insert(appointment.copy(id = 0, createdByStaffId = creator))
        return BookingResult.Saved
    }

    suspend fun cancel(id: Long) {
        val role = requireLoggedIn()
        if (!Permissions.canManageAppointments(role)) throw SecurityException("Not permitted")
        dao.cancel(id)
    }

    private fun requireLoggedIn(): Role = Session.role ?: throw SecurityException("Not logged in")
}