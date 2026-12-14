package com.example.hospiceapp.cloud

import com.example.hospiceapp.data.CareRecordRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object CloudBackup {

    private const val TIMEOUT_MS = 15_000L

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }

    suspend fun backupPatient(repo: CareRecordRepository, patientId: Long): String {
        return try {
            val records = repo.encryptedSnapshot(patientId)
            if (records.isEmpty()) {
                "Nothing to back up."
            } else {
                withTimeout(TIMEOUT_MS) {
                    val auth = FirebaseAuth.getInstance()
                    val uid = auth.currentUser?.uid
                        ?: auth.signInAnonymously().await().user?.uid

                    if (uid == null) {
                        "Cloud sign-in failed."
                    } else {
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
                    }
                }
            }
        } catch (e: SecurityException) {
            "You are not permitted to do this."
        } catch (e: Exception) {
            "Backup failed. Check your connection and try again."
        }
    }
}