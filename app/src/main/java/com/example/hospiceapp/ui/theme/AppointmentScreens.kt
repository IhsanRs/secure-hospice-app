package com.example.hospiceapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.hospiceapp.data.Appointment
import com.example.hospiceapp.data.AppointmentRepository
import com.example.hospiceapp.data.BookingResult
import com.example.hospiceapp.data.Patient
import com.example.hospiceapp.data.PatientRepository
import com.example.hospiceapp.data.Staff
import com.example.hospiceapp.data.StaffDao
import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import com.example.hospiceapp.security.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentListScreen(repo: AppointmentRepository, onAdd: () -> Unit, onBack: () -> Unit) {
    val role = Session.role
    val list by remember { repo.observeAll() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val dayFmt = remember { SimpleDateFormat("EEE d MMM HH:mm", Locale.UK) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.UK) }
    val canManage = role != null && Permissions.canManageAppointments(role)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Appointments") },
                actions = { TextButton(onClick = onBack) { Text("Back") } }
            )
        },
        floatingActionButton = {
            if (canManage) FloatingActionButton(onClick = onAdd) { Text("+") }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp)) {
            if (list.isEmpty()) {
                item { Text("No appointments yet.") }
            }
            items(list, key = { it.id }) { a ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "${a.patientName} with ${a.staffName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("${dayFmt.format(Date(a.startTime))} to ${timeFmt.format(Date(a.endTime))}")
                        Text("${a.type} | ${a.status}")
                        if (a.notes.isNotBlank()) Text(a.notes)
                        if (canManage && a.status == "SCHEDULED") {
                            TextButton(onClick = {
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { repo.cancel(a.id) }
                                    } catch (e: SecurityException) {
                                        // not permitted: nothing changes
                                    }
                                }
                            }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentFormScreen(
    repo: AppointmentRepository,
    patientRepo: PatientRepository,
    staffDao: StaffDao,
    onDone: () -> Unit
) {
    val patients by remember { patientRepo.observe("") }.collectAsState(initial = emptyList())
    val allStaff by remember { staffDao.observeAll() }.collectAsState(initial = emptyList())
    val carers = allStaff.filter { it.isActive && it.role in listOf("DOCTOR", "NURSE", "HCA") }

    var patient by remember { mutableStateOf<Patient?>(null) }
    var carer by remember { mutableStateOf<Staff?>(null) }
    var type by remember { mutableStateOf("VISIT") }
    var date by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Book appointment or visit", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        Picker("patient", patients, patient, errors["patient"], { "${it.lastName}, ${it.firstName}" }) { patient = it }
        Picker("staff member", carers, carer, errors["carer"], { "${it.fullName} (${it.role})" }) { carer = it }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("VISIT", "APPOINTMENT").forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
            }
        }
        FormField("Date (YYYY-MM-DD)", date, errors["date"]) { date = it }
        FormField("Start time (HH:mm)", startTime, errors["start"]) { startTime = it }
        FormField("End time (HH:mm)", endTime, errors["end"]) { endTime = it }
        FormField("Notes (non-clinical, optional)", notes, errors["notes"]) { notes = it }

        message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDone) { Text("Back") }
            Button(onClick = {
                val e = buildMap<String, String> {
                    if (patient == null) put("patient", "Choose a patient")
                    if (carer == null) put("carer", "Choose a staff member")
                    Validators.date(date)?.let { put("date", it) }
                    Validators.time(startTime)?.let { put("start", it) }
                    Validators.time(endTime)?.let { put("end", it) }
                    Validators.notes(notes)?.let { put("notes", it) }
                }
                errors = e
                message = null
                if (e.isEmpty()) {
                    val start = Validators.toMillis(date, startTime)
                    val end = Validators.toMillis(date, endTime)
                    if (start == null || end == null) {
                        message = "Invalid date or time"
                    } else {
                        scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    repo.book(
                                        Appointment(
                                            patientId = patient!!.id,
                                            staffId = carer!!.id,
                                            startTime = start,
                                            endTime = end,
                                            type = type,
                                            notes = notes.trim(),
                                            createdByStaffId = 0
                                        )
                                    )
                                }
                                when (result) {
                                    BookingResult.Saved -> onDone()
                                    BookingResult.Clash ->
                                        message = "Clash: that staff member or patient already has something at this time."
                                    BookingResult.InvalidTime ->
                                        message = "End time must be after start time."
                                }
                            } catch (ex: SecurityException) {
                                message = "You are not permitted to do this."
                            }
                        }
                    }
                }
            }) { Text("Book") }
        }
    }
}