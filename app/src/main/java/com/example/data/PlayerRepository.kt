package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CharacterCatalog
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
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

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDisplayName(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return when {
            trimmed.isEmpty() -> "Sky Jumper"
            trimmed.length > 24 -> trimmed.take(24)
            else -> trimmed
        }
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(limitCount: Long = 50L): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        val safeLimit = limitCount.coerceIn(1L, 100L)
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("bestScore", 0L)
                .orderBy("bestScore", Query.Direction.DESCENDING)
                .limit(safeLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, rawDisplayName: String?): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val existing = profileRef.get().await()
            if (!existing.exists()) {
                val safeName = sanitizeDisplayName(rawDisplayName)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bestScore" to 0L,
                    "totalCoins" to 0L,
                    "totalRuns" to 0L,
                    "selectedCharacterId" to "pip",
                    "unlockedCharacterIds" to listOf("pip"),
                    "musicEnabled" to true,
                    "sfxEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordRunCompleted(
        userId: String,
        score: Long,
        coinsEarned: Long
    ): Result<Boolean> {
        val profileRef = db.collection("users").document(userId)
        val leaderboardRef = db.collection("leaderboard").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeScore = score.coerceIn(0L, 1_000_000L)
            val safeCoins = coinsEarned.coerceIn(0L, 100_000L)

            val isNewBest = db.runTransaction { tx ->
                val snap = tx.get(profileRef)
                val prevBest = (snap.getLong("bestScore") ?: 0L)
                val prevCoins = (snap.getLong("totalCoins") ?: 0L)
                val prevRuns = (snap.getLong("totalRuns") ?: 0L)
                val displayName = sanitizeDisplayName(snap.getString("displayName"))
                val selectedChar = snap.getString("selectedCharacterId")
                    ?.takeIf { it in CharacterCatalog.allowedIds } ?: "pip"

                val newBest = maxOf(prevBest, safeScore)
                val newCoins = (prevCoins + safeCoins).coerceAtMost(100_000_000L)
                val newRuns = (prevRuns + 1L).coerceAtMost(10_000_000L)

                tx.update(
                    profileRef,
                    mapOf(
                        "bestScore" to newBest,
                        "totalCoins" to newCoins,
                        "totalRuns" to newRuns,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val boardSnap = tx.get(leaderboardRef)
                val boardBest = boardSnap.getLong("bestScore") ?: 0L
                if (!boardSnap.exists()) {
                    tx.set(
                        leaderboardRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to displayName,
                            "bestScore" to newBest,
                            "selectedCharacterId" to selectedChar,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (newBest > boardBest) {
                    tx.update(
                        leaderboardRef,
                        mapOf(
                            "displayName" to displayName,
                            "bestScore" to newBest,
                            "selectedCharacterId" to selectedChar,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                safeScore > prevBest
            }.await()

            Result.success(isNewBest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun unlockAndEquipCharacter(userId: String, characterId: String): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        val leaderboardRef = db.collection("leaderboard").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val def = CharacterCatalog.all.firstOrNull { it.id == characterId }
                ?: return Result.failure(IllegalArgumentException("Unknown character"))

            db.runTransaction { tx ->
                val snap = tx.get(profileRef)
                val currentCoins = snap.getLong("totalCoins") ?: 0L
                val rawUnlocked = (snap.get("unlockedCharacterIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it in CharacterCatalog.allowedIds }
                    ?.toMutableSet()
                    ?: mutableSetOf("pip")

                if (characterId !in rawUnlocked) {
                    check(currentCoins >= def.price) {
                        "Not enough coins to unlock ${def.name}"
                    }
                    rawUnlocked.add(characterId)
                    val remainingCoins = currentCoins - def.price
                    tx.update(
                        profileRef,
                        mapOf(
                            "totalCoins" to remainingCoins,
                            "unlockedCharacterIds" to rawUnlocked.toList(),
                            "selectedCharacterId" to characterId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        profileRef,
                        mapOf(
                            "selectedCharacterId" to characterId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val boardSnap = tx.get(leaderboardRef)
                if (boardSnap.exists()) {
                    val boardBest = boardSnap.getLong("bestScore") ?: 0L
                    tx.update(
                        leaderboardRef,
                        mapOf(
                            "selectedCharacterId" to characterId,
                            "bestScore" to boardBest,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun selectCharacter(userId: String, characterId: String): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        val leaderboardRef = db.collection("leaderboard").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(characterId in CharacterCatalog.allowedIds) { "Invalid character ID" }

            db.runTransaction { tx ->
                val snap = tx.get(profileRef)
                val unlocked = (snap.get("unlockedCharacterIds") as? List<*>)
                    ?.mapNotNull { it as? String } ?: listOf("pip")
                check(characterId in unlocked || characterId == "pip") {
                    "Character is locked"
                }
                tx.update(
                    profileRef,
                    mapOf(
                        "selectedCharacterId" to characterId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val boardSnap = tx.get(leaderboardRef)
                if (boardSnap.exists()) {
                    val boardBest = boardSnap.getLong("bestScore") ?: 0L
                    tx.update(
                        leaderboardRef,
                        mapOf(
                            "selectedCharacterId" to characterId,
                            "bestScore" to boardBest,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAudioPreferences(
        userId: String,
        musicEnabled: Boolean,
        sfxEnabled: Boolean
    ): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            profileRef.update(
                mapOf(
                    "musicEnabled" to musicEnabled,
                    "sfxEnabled" to sfxEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, newName: String): Result<Unit> {
        val profileRef = db.collection("users").document(userId)
        val leaderboardRef = db.collection("leaderboard").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val trimmed = newName.trim()
            require(trimmed.length in 2..24) { "Nickname must be 2 to 24 characters." }

            db.runTransaction { tx ->
                tx.update(
                    profileRef,
                    mapOf(
                        "displayName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val boardSnap = tx.get(leaderboardRef)
                if (boardSnap.exists()) {
                    val boardBest = boardSnap.getLong("bestScore") ?: 0L
                    tx.update(
                        leaderboardRef,
                        mapOf(
                            "displayName" to trimmed,
                            "bestScore" to boardBest,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, profileRef.path)
            Result.failure(e)
        }
    }
}
