package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ZiaraxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun unwrapAndLogError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- USER PROFILE ---
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Ziarax User" }.take(60)
                val rawHandle = email?.substringBefore("@")?.filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                    ?.takeIf { it.isNotBlank() } ?: "ziarax"
                val handle = "@$rawHandle".take(40)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to handle,
                    "bio" to "Building awesome apps & ideas with Ziarax AI.",
                    "vibe" to "Today's vibe...",
                    "theme" to "light",
                    "modelMode" to "ultra",
                    "voiceCharId" to "ziaro",
                    "ttsEnabled" to true,
                    "autoCanvas" to true,
                    "aiName" to "Ziarax",
                    "creator" to "Google",
                    "userName" to safeName,
                    "language" to "Auto (match my language)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val allowed = setOf(
                "displayName", "handle", "bio", "vibe", "theme", "modelMode",
                "voiceCharId", "ttsEnabled", "autoCanvas", "aiName", "creator",
                "userName", "language"
            )
            val sanitized = fields.filterKeys { it in allowed }.toMutableMap()
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CHAT SESSIONS ---
    fun observeChats(userId: String): Flow<List<ChatSession>> = flow {
        val path = "users/$userId/chats"
        emitAll(
            db.collection("users").document(userId).collection("chats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createChat(userId: String, title: String, mode: SessionMode): Result<String> {
        var path = "users/$userId/chats"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("chats").document()
            path = docRef.path
            val safeTitle = title.trim().ifBlank { "New chat" }.take(120)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "sessionMode" to mode.id,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChatMeta(
        userId: String,
        chatId: String,
        messageCount: Long,
        title: String? = null,
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>(
                "messageCount" to messageCount.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!title.isNullOrBlank()) updates["title"] = title.trim().take(120)
            db.collection("users").document(uid).collection("chats").document(chatId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId(userId)
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val msgs = chatRef.collection("messages").get().await()
            for (chunk in msgs.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            chatRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllChats(userId: String, chatIds: List<String>): Result<Unit> {
        return try {
            for (id in chatIds) {
                deleteChat(userId, id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/chats")
            Result.failure(e)
        }
    }

    // --- MESSAGES ---
    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addMessage(
        userId: String,
        chatId: String,
        role: String,
        text: String,
        steps: List<String> = emptyList(),
    ): Result<String> {
        var path = "users/$userId/chats/$chatId/messages"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to role,
                "text" to text.take(100000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (steps.isNotEmpty()) {
                payload["steps"] = steps.take(20)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMessage(
        userId: String,
        chatId: String,
        messageId: String,
        text: String,
        steps: List<String> = emptyList(),
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>(
                "text" to text.take(100000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (steps.isNotEmpty()) updates["steps"] = steps.take(20)
            db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Q&A RULES ---
    fun observeQaRules(userId: String): Flow<List<QaRule>> = flow {
        val path = "users/$userId/qa_rules"
        emitAll(
            db.collection("users").document(userId).collection("qa_rules")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QaRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addQaRule(userId: String, trigger: String, answer: String): Result<Unit> {
        var path = "users/$userId/qa_rules"
        return try {
            val uid = requireUserId(userId)
            val safeTrigger = trigger.trim().take(120)
            val safeAnswer = answer.trim().take(2000)
            require(safeTrigger.isNotEmpty() && safeAnswer.isNotEmpty()) { "Trigger and answer are required." }
            val docRef = db.collection("users").document(uid).collection("qa_rules").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "trigger" to safeTrigger,
                    "answer" to safeAnswer,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQaRule(userId: String, ruleId: String): Result<Unit> {
        val path = "users/$userId/qa_rules/$ruleId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("qa_rules").document(ruleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LIBRARY PROMPTS ---
    fun observeLibraryPrompts(userId: String): Flow<List<LibraryPrompt>> = flow {
        val path = "users/$userId/library_prompts"
        emitAll(
            db.collection("users").document(userId).collection("library_prompts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LibraryPrompt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLogError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addLibraryPrompt(
        userId: String,
        title: String,
        promptText: String,
        category: String = "Canvas",
    ): Result<Unit> {
        var path = "users/$userId/library_prompts"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(100)
            val safePrompt = promptText.trim().take(4000)
            val safeCategory = category.trim().ifBlank { "General" }.take(40)
            require(safeTitle.isNotEmpty() && safePrompt.isNotEmpty()) { "Title and prompt text are required." }
            val docRef = db.collection("users").document(uid).collection("library_prompts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "promptText" to safePrompt,
                    "category" to safeCategory,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryPrompt(userId: String, promptId: String): Result<Unit> {
        val path = "users/$userId/library_prompts/$promptId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("library_prompts").document(promptId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
