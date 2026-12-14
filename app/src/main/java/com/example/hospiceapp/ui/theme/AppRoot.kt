package com.example.hospiceapp.ui

import androidx.compose.runtime.*
import com.example.hospiceapp.data.AppointmentRepository
import com.example.hospiceapp.data.AuthRepository
import com.example.hospiceapp.data.CareRecordRepository
import com.example.hospiceapp.data.Patient
import com.example.hospiceapp.data.PatientRepository
import com.example.hospiceapp.data.StaffDao
import com.example.hospiceapp.security.Session
import kotlinx.coroutines.delay

sealed interface Screen {
    data object Login : Screen
    data object Patients : Screen
    data object StaffAdmin : Screen
    data object Audit : Screen
    data object Appointments : Screen
    data object AppointmentForm : Screen
    data class PatientForm(val patient: Patient?) : Screen
    data class CareRecords(val patient: Patient) : Screen
}

@Composable
fun AppRoot(
    auth: AuthRepository,
    patients: PatientRepository,
    appointments: AppointmentRepository,
    careRecords: CareRecordRepository,
    staffDao: StaffDao,
    backup: (suspend (Long) -> String)? = null
) {
    var screen by remember {
        mutableStateOf<Screen>(if (Session.currentStaff != null) Screen.Patients else Screen.Login)
    }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            if (Session.isExpired()) {
                Session.end()
                notice = "Session expired. Please log in again."
                screen = Screen.Login
            }
        }
    }

    when (val s = screen) {
        Screen.Login -> LoginScreen(auth, notice) {
            notice = null
            screen = Screen.Patients
        }
        Screen.Patients -> PatientListScreen(
            repo = patients,
            onAdd = { screen = Screen.PatientForm(null) },
            onOpen = { screen = Screen.PatientForm(it) },
            onCare = { screen = Screen.CareRecords(it) },
            onAppointments = { screen = Screen.Appointments },
            onStaff = { screen = Screen.StaffAdmin },
            onLogout = { Session.end(); notice = null; screen = Screen.Login }
        )
        Screen.StaffAdmin -> StaffScreen(
            auth = auth,
            dao = staffDao,
            onAudit = { screen = Screen.Audit }
        ) { screen = Screen.Patients }
        Screen.Audit -> AuditScreen { screen = Screen.StaffAdmin }
        Screen.Appointments -> AppointmentListScreen(
            repo = appointments,
            onAdd = { screen = Screen.AppointmentForm },
            onBack = { screen = Screen.Patients }
        )
        Screen.AppointmentForm -> AppointmentFormScreen(
            repo = appointments,
            patientRepo = patients,
            staffDao = staffDao
        ) { screen = Screen.Appointments }
        is Screen.PatientForm -> PatientFormScreen(patients, s.patient) { screen = Screen.Patients }
        is Screen.CareRecords -> CareRecordsScreen(careRecords, s.patient, backup) { screen = Screen.Patients }
    }
}