package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CoinTransfer
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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

class FriendsAndCoinsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val MIN_TRANSFER = 10L
        const val MAX_TRANSFER = 10000L
        const val DAILY_TRANSFER_LIMIT = 50000L
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    private fun todayUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        if (auth.currentUser?.uid != userId) return@flow
        db.collection("users").document(userId).collection("friends")
            .snapshots()
            .map { it.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/friends")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> = flow {
        if (auth.currentUser?.uid != userId) return@flow
        db.collection("friend_requests")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { it.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "friend_requests")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeCoinTransfers(userId: String): Flow<List<CoinTransfer>> = flow {
        if (auth.currentUser?.uid != userId) return@flow
        db.collection("coin_transfers")
            .whereArrayContains("participantUids", userId)
            .limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "coin_transfers")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun searchPlayers(queryText: String): Result<List<PublicProfile>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = queryText.trim()
        if (clean.isEmpty()) return Result.success(emptyList())
        return try {
            val upper = clean.uppercase(Locale.US)
            val lower = clean.lowercase(Locale.US)
            // Query discoverable profiles matching rule constraint
            val snap = db.collection("public_profiles")
                .whereEqualTo("discoverable", true)
                .limit(100)
                .get()
                .await()
            val matches = snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { profile ->
                    profile.userId != uid && (
                        profile.playerCode.uppercase(Locale.US).contains(upper) ||
                            profile.usernameLower.contains(lower)
                        )
                }
            Result.success(matches)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "public_profiles")
            Result.failure(e)
        }
    }

    suspend fun getPublicProfile(targetUid: String): PublicProfile? {
        return try {
            db.collection("public_profiles").document(targetUid).get().await()
                .toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sendFriendRequest(sender: UserAccount, target: PublicProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (uid == target.userId) return Result.failure(IllegalArgumentException("Cannot add yourself as a friend"))
        val requestId = "${uid}_${target.userId}"
        val reverseId = "${target.userId}_${uid}"
        return try {
            val existingFriend = db.collection("users").document(uid).collection("friends").document(target.userId).get().await()
            if (existingFriend.exists()) {
                return Result.failure(IllegalStateException("${target.username} is already your friend"))
            }
            val reverseReq = db.collection("friend_requests").document(reverseId).get().await()
            if (reverseReq.exists() && reverseReq.getString("status") == "pending") {
                return Result.failure(IllegalStateException("${target.username} already sent you a friend request — check incoming requests!"))
            }
            val payload = mapOf(
                "fromUid" to uid,
                "fromUsername" to sender.username,
                "fromPlayerCode" to sender.playerCode,
                "fromAvatarUrl" to sender.avatarUrl,
                "toUid" to target.userId,
                "toUsername" to target.username,
                "toPlayerCode" to target.playerCode,
                "toAvatarUrl" to target.avatarUrl,
                "participantUids" to listOf(uid, target.userId),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val notifId = "freq_${UUID.randomUUID().toString().take(12)}"
            val notifPayload = mapOf(
                "userId" to target.userId,
                "title" to "New Friend Request",
                "body" to "${sender.username} (${sender.playerCode}) wants to connect as a friend.",
                "notifType" to "friend_request",
                "senderUid" to uid,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("friend_requests").document(requestId), payload)
            batch.set(db.collection("users").document(target.userId).collection("notifications").document(notifId), notifPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(request: FriendRequest): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (request.toUid != uid) return Result.failure(IllegalStateException("Only recipient can accept"))
        return try {
            val reqRef = db.collection("friend_requests").document(request.id)
            val myFriendRef = db.collection("users").document(uid).collection("friends").document(request.fromUid)
            val senderFriendRef = db.collection("users").document(request.fromUid).collection("friends").document(uid)
            val notifId = "facc_${UUID.randomUUID().toString().take(12)}"
            val notifRef = db.collection("users").document(request.fromUid).collection("notifications").document(notifId)

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                myFriendRef,
                mapOf(
                    "friendUid" to request.fromUid,
                    "friendCode" to request.fromPlayerCode,
                    "friendUsername" to request.fromUsername,
                    "friendAvatarUrl" to request.fromAvatarUrl.ifBlank { "preset:crown" },
                    "status" to "accepted",
                    "requestId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                senderFriendRef,
                mapOf(
                    "friendUid" to uid,
                    "friendCode" to request.toPlayerCode,
                    "friendUsername" to request.toUsername,
                    "friendAvatarUrl" to request.toAvatarUrl.ifBlank { "preset:crown" },
                    "status" to "accepted",
                    "requestId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to request.fromUid,
                    "title" to "Friend Request Accepted",
                    "body" to "${request.toUsername} accepted your friend request!",
                    "notifType" to "friend_accepted",
                    "senderUid" to uid,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectFriendRequest(request: FriendRequest): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (request.toUid != uid) return Result.failure(IllegalStateException("Only recipient can reject"))
        return try {
            db.collection("friend_requests").document(request.id)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun sendCoinsToFriend(
        sender: UserAccount,
        friend: FriendEntry,
        amount: Long,
        note: String,
        clientRequestId: String
    ): Result<CoinTransfer> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (uid == friend.friendUid) return Result.failure(IllegalArgumentException("Cannot send coins to yourself"))
        if (amount !in MIN_TRANSFER..MAX_TRANSFER) {
            return Result.failure(IllegalArgumentException("Transfer amount must be between $MIN_TRANSFER and $MAX_TRANSFER coins"))
        }
        val cleanNote = note.trim().take(90)
        val today = todayUtc()

        return try {
            val senderRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val transferRef = db.collection("coin_transfers").document(clientRequestId)
            val senderHistoryRef = senderRef.collection("coin_history").document("sent_$clientRequestId")
            val recipientNotifRef = db.collection("users").document(friend.friendUid)
                .collection("notifications").document("coin_$clientRequestId")

            db.runTransaction { tx ->
                // Check idempotency: prevent duplicate transfer
                val existingTransfer = tx.get(transferRef)
                if (existingTransfer.exists()) {
                    throw IllegalStateException("This transfer has already been processed.")
                }

                // Verify approved friendship
                val friendSnap = tx.get(senderRef.collection("friends").document(friend.friendUid))
                if (!friendSnap.exists() || friendSnap.getString("status") != "accepted") {
                    throw IllegalStateException("Coins can only be sent to approved friends.")
                }

                // Server-aligned balance and daily transfer limit validation
                val senderSnap = tx.get(senderRef)
                val currentCoins = senderSnap.getLong("coins") ?: 0L
                if (currentCoins < amount) {
                    throw IllegalStateException("Insufficient virtual coins. Available: $currentCoins")
                }

                val lastDay = senderSnap.getString("lastTransferDay") ?: ""
                val sentToday = if (lastDay == today) (senderSnap.getLong("dailySentCoins") ?: 0L) else 0L
                if (sentToday + amount > DAILY_TRANSFER_LIMIT) {
                    val remaining = (DAILY_TRANSFER_LIMIT - sentToday).coerceAtLeast(0L)
                    throw IllegalStateException("Daily transfer limit is $DAILY_TRANSFER_LIMIT coins. Remaining today: $remaining")
                }

                val newBalance = currentCoins - amount
                val newDailySent = sentToday + amount

                tx.update(
                    senderRef,
                    mapOf(
                        "coins" to newBalance,
                        "dailySentCoins" to newDailySent,
                        "lastTransferDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "coins" to newBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val transferPayload = mapOf(
                    "senderId" to uid,
                    "senderUsername" to sender.username,
                    "senderPlayerCode" to sender.playerCode,
                    "recipientId" to friend.friendUid,
                    "recipientUsername" to friend.friendUsername,
                    "recipientPlayerCode" to friend.friendCode,
                    "amount" to amount,
                    "note" to cleanNote,
                    "participantUids" to listOf(uid, friend.friendUid),
                    "creditedToRecipient" to false,
                    "clientRequestId" to clientRequestId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                tx.set(transferRef, transferPayload)

                tx.set(
                    senderHistoryRef,
                    mapOf(
                        "userId" to uid,
                        "entryType" to "sent",
                        "amount" to amount,
                        "counterpartyName" to friend.friendUsername,
                        "counterpartyCode" to friend.friendCode,
                        "details" to if (cleanNote.isNotEmpty()) "Sent coins: $cleanNote" else "Virtual coin gift sent",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    recipientNotifRef,
                    mapOf(
                        "userId" to friend.friendUid,
                        "title" to "You Received $amount Coins!",
                        "body" to "${sender.username} (${sender.playerCode}) sent you $amount virtual coins.",
                        "notifType" to "coin_received",
                        "senderUid" to uid,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Increment social gift mission progress
            PlayerRepository(db, auth).incrementMissionProgress(uid, "m_social_gift", today)

            val createdTransfer = transferRef.get().await()
                .toObject(CoinTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: CoinTransfer(
                    id = clientRequestId,
                    senderId = uid,
                    senderUsername = sender.username,
                    senderPlayerCode = sender.playerCode,
                    recipientId = friend.friendUid,
                    recipientUsername = friend.friendUsername,
                    recipientPlayerCode = friend.friendCode,
                    amount = amount,
                    note = cleanNote,
                    clientRequestId = clientRequestId
                )
            Result.success(createdTransfer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "coin_transfers/$clientRequestId")
            Result.failure(e)
        }
    }

    /**
     * Automatically credits any incoming uncredited friend coin transfers into the signed-in recipient's wallet
     * and records the Received Coin history entry atomically.
     */
    suspend fun settleIncomingTransfers(transfers: List<CoinTransfer>) {
        val uid = auth.currentUser?.uid ?: return
        val uncredited = transfers.filter { it.recipientId == uid && !it.creditedToRecipient && it.id.isNotBlank() }
        for (txItem in uncredited) {
            try {
                val transferRef = db.collection("coin_transfers").document(txItem.id)
                val userRef = db.collection("users").document(uid)
                val publicRef = db.collection("public_profiles").document(uid)
                val historyRef = userRef.collection("coin_history").document("recv_${txItem.id}")

                db.runTransaction { tx ->
                    val tSnap = tx.get(transferRef)
                    if (!tSnap.exists() || (tSnap.getBoolean("creditedToRecipient") == true)) {
                        return@runTransaction
                    }
                    val amount = tSnap.getLong("amount") ?: 0L
                    val uSnap = tx.get(userRef)
                    val currentCoins = uSnap.getLong("coins") ?: 0L
                    val newCoins = currentCoins + amount

                    tx.update(
                        transferRef,
                        mapOf(
                            "creditedToRecipient" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to newCoins,
                            "lastClaimedTransferId" to txItem.id,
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
                        historyRef,
                        mapOf(
                            "userId" to uid,
                            "entryType" to "received",
                            "amount" to amount,
                            "counterpartyName" to txItem.senderUsername,
                            "counterpartyCode" to txItem.senderPlayerCode,
                            "details" to if (txItem.note.isNotBlank()) "Received: ${txItem.note}" else "Received virtual coins from friend",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "coin_transfers/${txItem.id}")
            }
        }
    }
}
