package com.example.hospiceapp.data

import com.example.hospiceapp.security.Session
import kotlinx.coroutines.flow.Flow

object Audit {
    @Volatile
    private var dao: AuditDao? = null

    fun init(auditDao: AuditDao) { dao = auditDao }

    // Only ids and action names go in here. Never names, note text or passwords.
    suspend fun log(
        action: String,
        targetType: String = "",
        targetId: Long = 0,
        actorId: Long? = null,
        actorName: String? = null
    ) {
        val current = Session.currentStaff
        dao?.insert(
            AuditLog(
                staffId = actorId ?: current?.id ?: 0,
                username = actorName ?: current?.username ?: "unknown",
                action = action,
                targetType = targetType,
                targetId = targetId
            )
        )
    }

    fun observeRecent(): Flow<List<AuditLog>> {
        if (Session.role != Role.ADMIN) throw SecurityException("Admin only")
        return dao?.observeRecent() ?: throw IllegalStateException("Audit not initialised")
    }
}