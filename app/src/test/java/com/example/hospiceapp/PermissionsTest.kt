package com.example.hospiceapp

import com.example.hospiceapp.data.RecordType
import com.example.hospiceapp.data.Role
import com.example.hospiceapp.security.Permissions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsTest {

    @Test
    fun receptionistCannotViewCareRecords() {
        assertFalse(Permissions.canViewCareRecords(Role.RECEPTIONIST))
    }

    @Test
    fun adminCannotViewCareRecords() {
        assertFalse(Permissions.canViewCareRecords(Role.ADMIN))
    }

    @Test
    fun hcaCanViewButNotWriteCareRecords() {
        assertTrue(Permissions.canViewCareRecords(Role.HCA))
        assertFalse(Permissions.canWriteCareRecord(Role.HCA, RecordType.NOTE.name))
    }

    @Test
    fun nurseCannotWriteCarePlan() {
        assertFalse(Permissions.canWriteCareRecord(Role.NURSE, RecordType.CARE_PLAN.name))
    }

    @Test
    fun nurseCanWriteObservation() {
        assertTrue(Permissions.canWriteCareRecord(Role.NURSE, RecordType.OBSERVATION.name))
    }

    @Test
    fun doctorCanWriteCarePlan() {
        assertTrue(Permissions.canWriteCareRecord(Role.DOCTOR, RecordType.CARE_PLAN.name))
    }

    @Test
    fun onlyReceptionistCanCreatePatients() {
        assertTrue(Permissions.canCreatePatients(Role.RECEPTIONIST))
        assertFalse(Permissions.canCreatePatients(Role.NURSE))
        assertFalse(Permissions.canCreatePatients(Role.ADMIN))
    }

    @Test
    fun onlyAdminCanManageStaff() {
        assertTrue(Permissions.canManageStaff(Role.ADMIN))
        assertFalse(Permissions.canManageStaff(Role.DOCTOR))
    }

    @Test
    fun hcaCannotManageAppointments() {
        assertFalse(Permissions.canManageAppointments(Role.HCA))
    }
}