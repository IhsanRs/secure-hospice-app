package com.example.hospiceapp.ui

import androidx.compose.runtime.*
import com.example.hospiceapp.data.AuthRepository
import com.example.hospiceapp.data.Patient
import com.example.hospiceapp.data.PatientRepository
import com.example.hospiceapp.data.StaffDao
import com.example.hospiceapp.security.Session

sealed interface Screen {
    data object Login : Screen
    data object Patients : Screen
    data object StaffAdmin : Screen
    data class PatientForm(val patient: Patient?) : Screen
}

@Composable
fun AppRoot(auth: AuthRepository, patients: PatientRepository, staffDao: StaffDao) {
    var screen by remember {
        mutableStateOf<Screen>(if (Session.currentStaff != null) Screen.Patients else Screen.Login)
    }
    when (val s = screen) {
        Screen.Login -> LoginScreen(auth) { screen = Screen.Patients }
        Screen.Patients -> PatientListScreen(
            repo = patients,
            onAdd = { screen = Screen.PatientForm(null) },
            onOpen = { screen = Screen.PatientForm(it) },
            onStaff = { screen = Screen.StaffAdmin },
            onLogout = { Session.end(); screen = Screen.Login }
        )
        Screen.StaffAdmin -> StaffScreen(auth, staffDao) { screen = Screen.Patients }
        is Screen.PatientForm -> PatientFormScreen(patients, s.patient) { screen = Screen.Patients }
    }
}