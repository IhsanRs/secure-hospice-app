package com.example.hospiceapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.hospiceapp.cloud.CloudBackup
import com.example.hospiceapp.data.AppDatabase
import com.example.hospiceapp.data.AppointmentRepository
import com.example.hospiceapp.data.Audit
import com.example.hospiceapp.data.AuthRepository
import com.example.hospiceapp.data.CareRecordRepository
import com.example.hospiceapp.data.PatientRepository
import com.example.hospiceapp.security.Session
import com.example.hospiceapp.ui.AppRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.get(applicationContext)
        Audit.init(db.auditDao())

        val auth = AuthRepository(db.staffDao())
        val patients = PatientRepository(db.patientDao())
        val appointments = AppointmentRepository(db.appointmentDao())
        val careRecords = CareRecordRepository(db.careRecordDao())

        lifecycleScope.launch(Dispatchers.IO) { auth.seedDemoStaffIfEmpty() }

        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    AppRoot(
                        auth, patients, appointments, careRecords, db.staffDao(),
                        backup = { patientId -> CloudBackup.backupPatient(careRecords, patientId) }
                    )
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        Session.touch()
    }
}