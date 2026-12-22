package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "Oyuncu",
    val bestScore: Long = 0L,
    val wins: Long = 0L,
    val totalMatches: Long = 0L,
    val skinId: String = "classic",
    val favoriteMap: String = "CITY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudProfileDoc(
    val userId: String = "",
    val nickname: String = "Sen",
    val coins: Long = 250L,
    val unlockedSkinIds: List<String> = listOf("classic"),
    val selectedSkinId: String = "classic",
    val selectedMapId: String = "CITY",
    val selectedMode: String = "CLASSIC",
    val bestScore: Long = 0L,
    val wins: Long = 0L,
    val totalMatches: Long = 0L,
    val totalSwallowed: Long = 0L,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val useJoystick: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google girişi gereklidir.")
    }

    /**
     * Real-time global multiplayer leaderboard sorted by highest score.
     */
    fun observeGlobalLeaderboard(): Flow<List<CloudLeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .orderBy("bestScore", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val logTarget = firestoreError ?: (error as? Exception)
                    if (logTarget != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(logTarget, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadUserProfile(): Result<PlayerProfile?> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) return Result.success(null)
            val data = snap.data ?: return Result.success(null)

            val unlockedRaw = (data["unlockedSkinIds"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?.toMutableSet()
                ?: mutableSetOf("classic")
            unlockedRaw.add("classic")

            val mapStr = data["selectedMapId"] as? String ?: MapId.CITY.name
            val modeStr = data["selectedMode"] as? String ?: GameMode.CLASSIC.name

            val loaded = PlayerProfile(
                nickname = (data["nickname"] as? String)?.ifBlank { "Sen" } ?: "Sen",
                coins = ((data["coins"] as? Number)?.toInt() ?: 250).coerceAtLeast(0),
                unlockedSkinIds = unlockedRaw,
                selectedSkinId = (data["selectedSkinId"] as? String) ?: "classic",
                selectedMapId = MapId.entries.firstOrNull { it.name == mapStr } ?: MapId.CITY,
                selectedMode = GameMode.entries.firstOrNull { it.name == modeStr } ?: GameMode.CLASSIC,
                bestScore = ((data["bestScore"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                wins = ((data["wins"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                totalMatches = ((data["totalMatches"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                totalSwallowed = ((data["totalSwallowed"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                soundEnabled = (data["soundEnabled"] as? Boolean) ?: true,
                vibrationEnabled = (data["vibrationEnabled"] as? Boolean) ?: true,
                useJoystick = (data["useJoystick"] as? Boolean) ?: true
            )
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(profile: PlayerProfile): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeName = profile.nickname.trim().take(20).ifBlank { "Oyuncu" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "nickname" to safeName,
                    "coins" to profile.coins.coerceIn(0, 10_000_000).toLong(),
                    "unlockedSkinIds" to profile.unlockedSkinIds.take(24),
                    "selectedSkinId" to profile.selectedSkinId.take(32),
                    "selectedMapId" to profile.selectedMapId.name,
                    "selectedMode" to profile.selectedMode.name,
                    "bestScore" to profile.bestScore.coerceIn(0, 1_000_000).toLong(),
                    "wins" to profile.wins.coerceIn(0, 100_000).toLong(),
                    "totalMatches" to profile.totalMatches.coerceIn(0, 100_000).toLong(),
                    "totalSwallowed" to profile.totalSwallowed.coerceIn(0, 10_000_000).toLong(),
                    "soundEnabled" to profile.soundEnabled,
                    "vibrationEnabled" to profile.vibrationEnabled,
                    "useJoystick" to profile.useJoystick,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "nickname" to safeName,
                    "coins" to profile.coins.coerceIn(0, 10_000_000).toLong(),
                    "unlockedSkinIds" to profile.unlockedSkinIds.take(24),
                    "selectedSkinId" to profile.selectedSkinId.take(32),
                    "selectedMapId" to profile.selectedMapId.name,
                    "selectedMode" to profile.selectedMode.name,
                    "bestScore" to profile.bestScore.coerceIn(0, 1_000_000).toLong(),
                    "wins" to profile.wins.coerceIn(0, 100_000).toLong(),
                    "totalMatches" to profile.totalMatches.coerceIn(0, 100_000).toLong(),
                    "totalSwallowed" to profile.totalSwallowed.coerceIn(0, 10_000_000).toLong(),
                    "soundEnabled" to profile.soundEnabled,
                    "vibrationEnabled" to profile.vibrationEnabled,
                    "useJoystick" to profile.useJoystick,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLeaderboardEntry(profile: PlayerProfile): Result<Unit> {
        var path = "leaderboard"
        return try {
            val uid = requireUserId()
            val safeName = profile.nickname.trim().take(20).ifBlank { "Oyuncu" }
            val docRef = db.collection("leaderboard").document(uid)
            path = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bestScore" to profile.bestScore.coerceIn(0, 1_000_000).toLong(),
                    "wins" to profile.wins.coerceIn(0, 100_000).toLong(),
                    "totalMatches" to profile.totalMatches.coerceIn(0, 100_000).toLong(),
                    "skinId" to profile.selectedSkinId.take(32),
                    "favoriteMap" to profile.selectedMapId.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "bestScore" to profile.bestScore.coerceIn(0, 1_000_000).toLong(),
                    "wins" to profile.wins.coerceIn(0, 100_000).toLong(),
                    "totalMatches" to profile.totalMatches.coerceIn(0, 100_000).toLong(),
                    "skinId" to profile.selectedSkinId.take(32),
                    "favoriteMap" to profile.selectedMapId.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatch(record: MatchRecord): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("matches").document()
            path = docRef.path
            val payload = mapOf(
                "mode" to record.mode.name,
                "mapId" to record.mapId.name,
                "rank" to record.rank.coerceIn(1, 8).toLong(),
                "score" to record.score.coerceIn(0, 1_000_000).toLong(),
                "swallowed" to record.swallowed.coerceIn(0, 100_000).toLong(),
                "rivalsEaten" to record.rivalsEaten.coerceIn(0, 1_000).toLong(),
                "coinsEarned" to record.coinsEarned.coerceIn(0, 10_000).toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
