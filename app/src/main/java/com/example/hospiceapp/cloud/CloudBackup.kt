package com.example.hospiceapp.cloud

import com.example.hospiceapp.data.CareRecordRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object CloudBackup {

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }

    suspend fun backupPatient(repo: CareRecordRepository, patientId: Long): String {
        return try {
            val records = repo.encryptedSnapshot(patientId)
            if (records.isEmpty()) return "Nothing to back up."

            val auth = FirebaseAuth.getInstance()
            val uid = auth.currentUser?.uid
                ?: auth.signInAnonymously().await().user?.uid
                ?: return "Cloud sign-in failed."

            val collection = FirebaseFirestore.getInstance()
                .collection("users").document(uid).collection("careRecords")

            records.forEach { r ->
                collection.document(r.id.toString()).set(
                    mapOf(
                        "ciphertext" to r.contentEncrypted,
                        "type" to r.type,
                        "patientId" to r.patientId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            "Backed up ${records.size} encrypted record(s)."
        } catch (e: SecurityException) {
            "You are not permitted to do this."
        } catch (e: Exception) {
            "Backup failed: ${e.javaClass.simpleName}: ${e.message}"
        }
    }
}