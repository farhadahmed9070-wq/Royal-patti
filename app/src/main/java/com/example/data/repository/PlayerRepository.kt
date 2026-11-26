package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.CoinHistoryEntry
import com.example.data.model.DailyMission
import com.example.data.model.PublicProfile
import com.example.data.model.UserAccount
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs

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
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentUtcDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun generatePlayerCode(uid: String): String {
        val hash = abs(uid.hashCode()) % 900000 + 100000
        return "RP$hash"
    }

    suspend fun ensureUserInitialized(): Result<UserAccount> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userDocRef = db.collection("users").document(uid)
        val publicDocRef = db.collection("public_profiles").document(uid)
        return try {
            val existing = userDocRef.get().await()
            if (existing.exists()) {
                userDocRef.update(
                    mapOf(
                        "onlineStatus" to "online",
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                publicDocRef.update(
                    mapOf(
                        "onlineStatus" to "online",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                ensureDailyMissionsForToday(uid)
                val account = userDocRef.get().await()
                    .toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserAccount(userId = uid)
                Result.success(account)
            } else {
                val firebaseUser = auth.currentUser
                val rawName = firebaseUser?.displayName?.trim()?.take(24)
                    ?.takeIf { it.length >= 2 } ?: "Royal Ace"
                val avatar = firebaseUser?.photoUrl?.toString()?.take(480) ?: "preset:crown"
                val code = generatePlayerCode(uid)
                val today = currentUtcDayKey()

                val userPayload = mapOf(
                    "userId" to uid,
                    "playerCode" to code,
                    "username" to rawName,
                    "usernameLower" to rawName.lowercase(Locale.US),
                    "avatarUrl" to avatar,
                    "level" to 1L,
                    "xp" to 0L,
                    "coins" to 10000L,
                    "gamesPlayed" to 0L,
                    "gamesWon" to 0L,
                    "dailySentCoins" to 0L,
                    "lastTransferDay" to today,
                    "lastDailyClaimDay" to "",
                    "lastSpinDay" to "",
                    "onlineStatus" to "online",
                    "discoverable" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val publicPayload = mapOf(
                    "userId" to uid,
                    "playerCode" to code,
                    "username" to rawName,
                    "usernameLower" to rawName.lowercase(Locale.US),
                    "avatarUrl" to avatar,
                    "level" to 1L,
                    "coins" to 10000L,
                    "gamesWon" to 0L,
                    "onlineStatus" to "online",
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val welcomeHistoryId = "welcome_${uid.take(12)}"
                val welcomeHistoryPayload = mapOf(
                    "userId" to uid,
                    "entryType" to "daily_reward",
                    "amount" to 10000L,
                    "counterpartyName" to "Royal Patti Club",
                    "counterpartyCode" to "WELCOME",
                    "details" to "Starter virtual welcome bonus",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val welcomeNotifId = "notif_welcome_${uid.take(12)}"
                val welcomeNotifPayload = mapOf(
                    "userId" to uid,
                    "title" to "Welcome to Royal Patti!",
                    "body" to "Your account starts with 10,000 free virtual coins. Invite friends or join a live table!",
                    "notifType" to "system",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val batch = db.batch()
                batch.set(userDocRef, userPayload)
                batch.set(publicDocRef, publicPayload)
                batch.set(userDocRef.collection("coin_history").document(welcomeHistoryId), welcomeHistoryPayload)
                batch.set(userDocRef.collection("notifications").document(welcomeNotifId), welcomeNotifPayload)
                batch.commit().await()

                ensureDailyMissionsForToday(uid)

                val created = userDocRef.get().await()
                    .toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserAccount(userId = uid, playerCode = code, username = rawName, coins = 10000L)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun ensureDailyMissionsForToday(uid: String) {
        val today = currentUtcDayKey()
        val missionsRef = db.collection("users").document(uid).collection("missions")
        val defs = listOf(
            Triple("m_play_teen_patti", "Play 3 Teen Patti Hands", "Complete 3 hands in Classic or Practice Teen Patti") to Pair(3L, 500L),
            Triple("m_win_match", "Royal Victory", "Win 1 match in any card mode") to Pair(1L, 750L),
            Triple("m_social_gift", "Friendly Generosity", "Send virtual coins to an approved friend") to Pair(1L, 400L)
        )
        for ((meta, rewardPair) in defs) {
            val (id, title, desc) = meta
            val (target, reward) = rewardPair
            val docRef = missionsRef.document(id)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title,
                        "description" to desc,
                        "missionKey" to id,
                        "progress" to 0L,
                        "target" to target,
                        "rewardCoins" to reward,
                        "claimedFlag" to false,
                        "dayKey" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingDay = snap.getString("dayKey") ?: ""
                if (existingDay != today) {
                    docRef.update(
                        mapOf(
                            "progress" to 0L,
                            "claimedFlag" to false,
                            "dayKey" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        if (uid != userId) return@flow
        val ref = db.collection("users").document(userId)
        ref.snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, ref.path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeCoinHistory(userId: String): Flow<List<CoinHistoryEntry>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        if (uid != userId) return@flow
        val ref = db.collection("users").document(userId).collection("coin_history")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
        ref.snapshots()
            .map { it.toObjects(CoinHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/coin_history")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        if (uid != userId) return@flow
        val ref = db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
        ref.snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/notifications")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeDailyMissions(userId: String): Flow<List<DailyMission>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        if (uid != userId) return@flow
        val ref = db.collection("users").document(userId).collection("missions")
        ref.snapshots()
            .map { it.toObjects(DailyMission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/missions")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeLeaderboard(): Flow<List<PublicProfile>> = flow {
        auth.currentUser?.uid ?: return@flow
        val ref = db.collection("public_profiles")
            .whereEqualTo("discoverable", true)
            .limit(40)
        ref.snapshots()
            .map { snap ->
                snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.coins }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "public_profiles")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun updateProfile(username: String, avatarUrl: String, discoverable: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = username.trim().take(24)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Username must be at least 2 characters"))
        val cleanAvatar = avatarUrl.trim().take(480).ifBlank { "preset:crown" }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "username" to cleanName,
                    "usernameLower" to cleanName.lowercase(Locale.US),
                    "avatarUrl" to cleanAvatar,
                    "discoverable" to discoverable,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "username" to cleanName,
                    "usernameLower" to cleanName.lowercase(Locale.US),
                    "avatarUrl" to cleanAvatar,
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(status: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeStatus = if (status in setOf("online", "offline", "in_game")) status else "online"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "onlineStatus" to safeStatus,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "onlineStatus" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginReward(): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = currentUtcDayKey()
        val reward = 1500L
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val historyId = "daily_${today}_${UUID.randomUUID().toString().take(8)}"
            val historyRef = userRef.collection("coin_history").document(historyId)

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lastDay = snap.getString("lastDailyClaimDay") ?: ""
                if (lastDay == today) {
                    throw IllegalStateException("Daily login reward already claimed today.")
                }
                val currentCoins = snap.getLong("coins") ?: 0L
                val currentXp = snap.getLong("xp") ?: 0L
                val newCoins = currentCoins + reward
                val newXp = currentXp + 50L
                val newLevel = (newXp / 500L) + 1L

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "xp" to newXp,
                        "level" to newLevel,
                        "lastDailyClaimDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newCoins,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "userId" to uid,
                        "entryType" to "daily_reward",
                        "amount" to reward,
                        "counterpartyName" to "Daily Bonus",
                        "counterpartyCode" to today,
                        "details" to "Daily login virtual coin reward",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimFreeSpinReward(prizeAmount: Long): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = currentUtcDayKey()
        val safePrize = prizeAmount.coerceIn(100L, 10000L)
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val historyId = "spin_${today}_${UUID.randomUUID().toString().take(8)}"
            val historyRef = userRef.collection("coin_history").document(historyId)

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lastSpin = snap.getString("lastSpinDay") ?: ""
                if (lastSpin == today) {
                    throw IllegalStateException("Free Spin already used today. Come back tomorrow!")
                }
                val currentCoins = snap.getLong("coins") ?: 0L
                val currentXp = snap.getLong("xp") ?: 0L
                val newCoins = currentCoins + safePrize
                val newXp = currentXp + 40L
                val newLevel = (newXp / 500L) + 1L

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "xp" to newXp,
                        "level" to newLevel,
                        "lastSpinDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newCoins,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "userId" to uid,
                        "entryType" to "free_spin",
                        "amount" to safePrize,
                        "counterpartyName" to "Fortune Wheel",
                        "counterpartyCode" to "SPIN",
                        "details" to "Free daily wheel spin prize",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(safePrize)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimEmergencyTopUp(): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val topUp = 2000L
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val historyId = "refill_${UUID.randomUUID().toString().take(12)}"
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coins") ?: 0L
                if (currentCoins >= 5000L) {
                    throw IllegalStateException("Free coin refill is available when balance is below 5,000 coins.")
                }
                val newCoins = currentCoins + topUp
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("coin_history").document(historyId),
                    mapOf(
                        "userId" to uid,
                        "entryType" to "daily_reward",
                        "amount" to topUp,
                        "counterpartyName" to "Free Coin Refill",
                        "counterpartyCode" to "BONUS",
                        "details" to "Complimentary entertainment coin refill",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(topUp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimMissionReward(mission: DailyMission): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (mission.claimedFlag || mission.progress < mission.target) {
            return Result.failure(IllegalStateException("Mission not ready to claim"))
        }
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val missionRef = userRef.collection("missions").document(mission.id)
            val historyId = "mission_${mission.id}_${UUID.randomUUID().toString().take(6)}"

            db.runTransaction { tx ->
                val mSnap = tx.get(missionRef)
                val alreadyClaimed = mSnap.getBoolean("claimedFlag") ?: false
                if (alreadyClaimed) throw IllegalStateException("Mission already claimed")
                val uSnap = tx.get(userRef)
                val currentCoins = uSnap.getLong("coins") ?: 0L
                val currentXp = uSnap.getLong("xp") ?: 0L
                val newCoins = currentCoins + mission.rewardCoins
                val newXp = currentXp + 75L
                val newLevel = (newXp / 500L) + 1L

                tx.update(
                    missionRef,
                    mapOf(
                        "claimedFlag" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "xp" to newXp,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newCoins,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("coin_history").document(historyId),
                    mapOf(
                        "userId" to uid,
                        "entryType" to "mission",
                        "amount" to mission.rewardCoins,
                        "counterpartyName" to mission.title,
                        "counterpartyCode" to "MISSION",
                        "details" to "Daily mission completed",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(mission.rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/missions/${mission.id}")
            Result.failure(e)
        }
    }

    suspend fun recordGameSettlement(
        gameTitle: String,
        netCoinDelta: Long,
        won: Boolean,
        isTeenPatti: Boolean = false
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val boundedDelta = netCoinDelta.coerceIn(-25000L, 25000L)
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val historyId = "game_${UUID.randomUUID().toString().take(12)}"

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coins") ?: 0L
                val newCoins = (currentCoins + boundedDelta).coerceAtLeast(0L)
                val currentXp = snap.getLong("xp") ?: 0L
                val xpGain = if (won) 120L else 40L
                val newXp = currentXp + xpGain
                val newLevel = (newXp / 500L) + 1L
                val played = (snap.getLong("gamesPlayed") ?: 0L) + 1L
                val wins = (snap.getLong("gamesWon") ?: 0L) + if (won) 1L else 0L

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newCoins,
                        "xp" to newXp,
                        "level" to newLevel,
                        "gamesPlayed" to played,
                        "gamesWon" to wins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newCoins,
                        "level" to newLevel,
                        "gamesWon" to wins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (boundedDelta != 0L) {
                    tx.set(
                        userRef.collection("coin_history").document(historyId),
                        mapOf(
                            "userId" to uid,
                            "entryType" to if (boundedDelta > 0) "game_win" else "game_entry",
                            "amount" to abs(boundedDelta),
                            "counterpartyName" to gameTitle,
                            "counterpartyCode" to if (won) "WIN" else "TABLE",
                            "details" to if (boundedDelta > 0) "Won virtual pot in $gameTitle" else "Table stake in $gameTitle",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            // Update daily mission progress safely outside or sequentially
            val today = currentUtcDayKey()
            if (isTeenPatti) {
                incrementMissionProgress(uid, "m_play_teen_patti", today)
            }
            if (won) {
                incrementMissionProgress(uid, "m_win_match", today)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun incrementMissionProgress(uid: String, missionId: String, dayKey: String) {
        try {
            val ref = db.collection("users").document(uid).collection("missions").document(missionId)
            val snap = ref.get().await()
            if (!snap.exists()) return
            val target = snap.getLong("target") ?: 1L
            val current = if ((snap.getString("dayKey") ?: "") == dayKey) (snap.getLong("progress") ?: 0L) else 0L
            val next = (current + 1L).coerceAtMost(target)
            ref.update(
                mapOf(
                    "progress" to next,
                    "dayKey" to dayKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking mission update
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .update(mapOf("readFlag" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/notifications/$notifId")
            Result.failure(e)
        }
    }
}
