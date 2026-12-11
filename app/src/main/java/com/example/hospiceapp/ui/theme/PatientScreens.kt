package com.example.hospiceapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.hospiceapp.data.Patient
import com.example.hospiceapp.data.PatientRepository
import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import com.example.hospiceapp.security.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientListScreen(
    repo: PatientRepository,
    onAdd: () -> Unit,
    onOpen: (Patient) -> Unit,
    onCare: (Patient) -> Unit,
    onAppointments: () -> Unit,
    onStaff: () -> Unit,
    onLogout: () -> Unit
) {
    val role = Session.role
    var query by remember { mutableStateOf("") }
    val patients by remember(query) { repo.observe(query) }.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patients") },
                actions = {
                    TextButton(onClick = onAppointments) { Text("Visits") }
                    if (role != null && Permissions.canManageStaff(role)) {
                        TextButton(onClick = onStaff) { Text("Staff") }
                    }
                    TextButton(onClick = onLogout) { Text("Log out") }
                }
            )
        },
        floatingActionButton = {
            if (role != null && Permissions.canCreatePatients(role)) {
                FloatingActionButton(onClick = onAdd) { Text("+") }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            Text("Logged in as ${Session.currentStaff?.fullName ?: ""} (${role?.name ?: ""})")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                label = { Text("Search by name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(patients, key = { it.id }) { p ->
                    Card(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onOpen(p) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${p.lastName}, ${p.firstName}", style = MaterialTheme.typography.titleMedium)
                            Text("DOB ${p.dateOfBirth} | ${p.careTeam}")
                            if (role != null && Permissions.canViewCareRecords(role)) {
                                TextButton(onClick = { onCare(p) }) { Text("Care records") }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun Field(label: String, value: String, error: String?, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(60)) },
        label = { Text(label) },
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun PatientFormScreen(repo: PatientRepository, existing: Patient?, onDone: () -> Unit) {
    val role = Session.role
    val canSave = role != null &&
            if (existing == null) Permissions.canCreatePatients(role) else Permissions.canEditPatients(role)

    var first by remember { mutableStateOf(existing?.firstName ?: "") }
    var last by remember { mutableStateOf(existing?.lastName ?: "") }
    var dob by remember { mutableStateOf(existing?.dateOfBirth ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var nokName by remember { mutableStateOf(existing?.nextOfKinName ?: "") }
    var nokPhone by remember { mutableStateOf(existing?.nextOfKinPhone ?: "") }
    var admission by remember { mutableStateOf(existing?.admissionDate ?: "") }
    var team by remember { mutableStateOf(existing?.careTeam ?: "") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(
            if (existing == null) "Register patient" else "Patient details",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Field("First name", first, errors["first"], canSave) { first = it }
        Field("Last name", last, errors["last"], canSave) { last = it }
        Field("Date of birth (YYYY-MM-DD)", dob, errors["dob"], canSave) { dob = it }
        Field("Phone", phone, errors["phone"], canSave) { phone = it }
        Field("Next of kin name", nokName, errors["nokName"], canSave) { nokName = it }
        Field("Next of kin phone", nokPhone, errors["nokPhone"], canSave) { nokPhone = it }
        Field("Admission date (YYYY-MM-DD)", admission, errors["admission"], canSave) { admission = it }
        Field("Care team", team, errors["team"], canSave) { team = it }

        if (!canSave) {
            Text("Read-only: your role cannot edit patient profiles.")
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDone) { Text("Back") }
            if (canSave) {
                Button(onClick = {
                    val e = buildMap<String, String> {
                        Validators.name(first)?.let { put("first", it) }
                        Validators.name(last)?.let { put("last", it) }
                        Validators.date(dob)?.let { put("dob", it) }
                        Validators.phone(phone)?.let { put("phone", it) }
                        Validators.name(nokName)?.let { put("nokName", it) }
                        Validators.phone(nokPhone)?.let { put("nokPhone", it) }
                        Validators.date(admission)?.let { put("admission", it) }
                        Validators.required(team)?.let { put("team", it) }
                    }
                    errors = e
                    if (e.isEmpty()) {
                        scope.launch {
                            try {
                                val base = existing ?: Patient(
                                    firstName = "", lastName = "", dateOfBirth = "", phone = "",
                                    nextOfKinName = "", nextOfKinPhone = "", admissionDate = "", careTeam = ""
                                )
                                val p = base.copy(
                                    firstName = first.trim(), lastName = last.trim(),
                                    dateOfBirth = dob.trim(), phone = phone.trim(),
                                    nextOfKinName = nokName.trim(), nextOfKinPhone = nokPhone.trim(),
                                    admissionDate = admission.trim(), careTeam = team.trim()
                                )
                                withContext(Dispatchers.IO) {
                                    if (existing == null) repo.create(p) else repo.update(p)
                                }
                                onDone()
                            } catch (ex: SecurityException) {
                                message = "You are not permitted to do this."
                            }
                        }
                    }
                }) { Text("Save") }
            }
        }
    }
}