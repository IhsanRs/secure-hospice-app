package com.example.hospiceapp.data

import com.example.hospiceapp.security.Permissions
import com.example.hospiceapp.security.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

data class CareRecordItem(
    val id: Long,
    val patientId: Long,
    val type: String,
    val content: String,
    val authorName: String,
    val createdAt: Long,
    val updatedAt: Long
)

class CareRecordRepository(private val dao: CareRecordDao) {

    fun observeForPatient(patientId: Long): Flow<List<CareRecordItem>> {
        val role = requireLoggedIn()
        if (!Permissions.canViewCareRecords(role)) throw SecurityException("Not permitted")
        return dao.observeForPatient(patientId)
            .map { rows -> rows.map { it.toItem() } }
            .flowOn(Dispatchers.Default)
    }

    suspend fun add(patientId: Long, type: RecordType, content: String) {
        val role = requireLoggedIn()
        if (!Permissions.canWriteCareRecord(role, type.name)) throw SecurityException("Not permitted")
        val staffId = Session.currentStaff?.id ?: throw SecurityException("Not logged in")
        dao.insert(
            CareRecord(
                patientId = patientId,
                authorStaffId = staffId,
                type = type.name,
                contentEncrypted = CryptoManager.encrypt(content.trim())
            )
        )
    }

    suspend fun update(id: Long, content: String) {
        val role = requireLoggedIn()
        // The record type is read from the database, not trusted from the screen
        val type = dao.getType(id) ?: throw IllegalArgumentException("Record not found")
        if (!Permissions.canWriteCareRecord(role, type)) throw SecurityException("Not permitted")
        val staffId = Session.currentStaff?.id ?: throw SecurityException("Not logged in")
        dao.updateContent(id, CryptoManager.encrypt(content.trim()), System.currentTimeMillis(), staffId)
    }

    // Ciphertext only, used for the cloud backup
    suspend fun encryptedSnapshot(patientId: Long): List<EncryptedExport> {
        val role = requireLoggedIn()
        if (!Permissions.canViewCareRecords(role)) throw SecurityException("Not permitted")
        return dao.exportForPatient(patientId)
    }

    private fun CareRecordRow.toItem() = CareRecordItem(
        id = id,
        patientId = patientId,
        type = type,
        content = runCatching { CryptoManager.decrypt(contentEncrypted) }.getOrDefault("[Unable to decrypt]"),
        authorName = authorName,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun requireLoggedIn(): Role = Session.role ?: throw SecurityException("Not logged in")
}