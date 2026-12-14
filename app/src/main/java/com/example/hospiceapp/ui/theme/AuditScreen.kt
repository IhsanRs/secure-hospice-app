package com.example.hospiceapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hospiceapp.data.Audit
import com.example.hospiceapp.data.Role
import com.example.hospiceapp.security.Session
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AuditScreen(onBack: () -> Unit) {
    if (Session.role != Role.ADMIN) {
        Column(Modifier.padding(24.dp)) {
            Text("Not permitted.")
            Button(onClick = onBack) { Text("Back") }
        }
    } else {
        AuditContent(onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditContent(onBack: () -> Unit) {
    val logs by remember { Audit.observeRecent() }.collectAsState(initial = emptyList())
    val fmt = remember { SimpleDateFormat("d MMM HH:mm:ss", Locale.UK) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Audit log") },
                actions = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp)) {
            if (logs.isEmpty()) item { Text("No entries yet.") }
            items(logs, key = { it.id }) { l ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(l.action, fontWeight = FontWeight.Bold)
                        Text("${fmt.format(Date(l.timestamp))} by ${l.username}")
                        if (l.targetType.isNotEmpty()) Text("${l.targetType} #${l.targetId}")
                    }
                }
            }
        }
    }
}