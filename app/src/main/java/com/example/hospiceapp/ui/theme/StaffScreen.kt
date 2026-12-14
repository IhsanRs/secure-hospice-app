package com.example.hospiceapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.hospiceapp.data.AuthRepository
import com.example.hospiceapp.data.Role
import com.example.hospiceapp.data.StaffDao
import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StaffScreen(auth: AuthRepository, dao: StaffDao, onAudit: () -> Unit, onBack: () -> Unit) {
    val role = Session.role
    if (role == null || !Permissions.canManageStaff(role)) {
        Column(Modifier.padding(24.dp)) {
            Text("Not permitted.")
            Button(onClick = onBack) { Text("Back") }
        }
    } else {
        StaffContent(auth, dao, onAudit, onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StaffContent(auth: AuthRepository, dao: StaffDao, onAudit: () -> Unit, onBack: () -> Unit) {
    val staff by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(Role.NURSE) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Staff accounts", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        staff.forEach { s ->
            val locked = s.failedAttempts >= AuthRepository.MAX_ATTEMPTS
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${s.fullName} (${s.username}) - ${s.role}" + if (locked) " [LOCKED]" else "",
                    Modifier.weight(1f)
                )
                if (locked) {
                    TextButton(onClick = {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { auth.unlockStaff(s.id) }
                                message = "Account unlocked"
                            } catch (e: SecurityException) {
                                message = "Not permitted"
                            }
                        }
                    }) { Text("Unlock") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Add staff member", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = username, onValueChange = { username = it.take(30) },
            label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = fullName, onValueChange = { fullName = it.take(50) },
            label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it.take(64) },
            label = { Text("Password (min 8 characters)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Role.values().forEach { r ->
                FilterChip(selected = selectedRole == r, onClick = { selectedRole = r }, label = { Text(r.name) })
            }
        }
        message?.let { Text(it) }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            OutlinedButton(onClick = onAudit) { Text("Audit log") }
            Button(onClick = {
                scope.launch {
                    message = try {
                        withContext(Dispatchers.IO) {
                            auth.createStaffAsAdmin(username, fullName, selectedRole, password.toCharArray())
                        }
                        username = ""; fullName = ""; password = ""
                        "Account created"
                    } catch (e: IllegalArgumentException) {
                        e.message
                    } catch (e: SecurityException) {
                        "Not permitted"
                    } catch (e: Exception) {
                        "Could not create account (username may already exist)"
                    }
                }
            }) { Text("Create") }
        }
    }
}