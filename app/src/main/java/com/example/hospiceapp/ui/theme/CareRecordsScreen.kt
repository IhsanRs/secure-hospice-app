package com.example.hospiceapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hospiceapp.data.CareRecordItem
import com.example.hospiceapp.data.CareRecordRepository
import com.example.hospiceapp.data.Patient
import com.example.hospiceapp.data.RecordType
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
fun CareRecordsScreen(
    repo: CareRecordRepository,
    patient: Patient,
    backup: (suspend (Long) -> String)? = null,
    onBack: () -> Unit
) {
    val role = Session.role
    val records by remember { repo.observeForPatient(patient.id) }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val fmt = remember { SimpleDateFormat("d MMM yyyy HH:mm", Locale.UK) }
    val canAdd = role != null && Permissions.allowedRecordTypes(role).isNotEmpty()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CareRecordItem?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Care records") },
                actions = {
                    if (backup != null) {
                        TextButton(onClick = {
                            scope.launch {
                                status = "Backing up..."
                                status = backup(patient.id)
                            }
                        }) { Text("Back up") }
                    }
                    TextButton(onClick = onBack) { Text("Back") }
                }
            )
        },
        floatingActionButton = {
            if (canAdd) FloatingActionButton(onClick = { adding = true }) { Text("+") }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp)) {
            item {
                Text("${patient.lastName}, ${patient.firstName}", style = MaterialTheme.typography.headlineSmall)
                status?.let { Text(it) }
                if (records.isEmpty()) Text("No care records yet.")
                Spacer(Modifier.height(8.dp))
            }
            items(records, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(r.type, fontWeight = FontWeight.Bold)
                        Text(r.content)
                        Text(
                            "By ${r.authorName}, ${fmt.format(Date(r.createdAt))}" +
                                    if (r.updatedAt != r.createdAt) " (edited ${fmt.format(Date(r.updatedAt))})" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (role != null && Permissions.canWriteCareRecord(role, r.type)) {
                            TextButton(onClick = { editing = r }) { Text("Edit") }
                        }
                    }
                }
            }
        }
    }

    if (adding && role != null) {
        RecordDialog(
            title = "Add care record",
            types = Permissions.allowedRecordTypes(role),
            initialText = "",
            onDismiss = { adding = false }
        ) { type, text ->
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { repo.add(patient.id, type ?: RecordType.NOTE, text) }
                } catch (e: SecurityException) {
                    status = "You are not permitted to do this."
                }
                adding = false
            }
        }
    }

    editing?.let { rec ->
        RecordDialog(
            title = "Edit ${rec.type}",
            types = emptyList(),
            initialText = rec.content,
            onDismiss = { editing = null }
        ) { _, text ->
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { repo.update(rec.id, text) }
                } catch (e: SecurityException) {
                    status = "You are not permitted to do this."
                }
                editing = null
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordDialog(
    title: String,
    types: List<RecordType>,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (RecordType?, String) -> Unit
) {
    var type by remember { mutableStateOf(types.firstOrNull()) }
    var text by remember { mutableStateOf(initialText) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (types.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        types.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(500) },
                    label = { Text("Text (max 500 characters)") },
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val e = Validators.careText(text)
                error = e
                if (e == null) onSave(type, text)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}