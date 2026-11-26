package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.FriendEntry
import com.example.data.model.GameRoom
import com.example.data.model.RoomChatMessage
import com.example.data.model.RoomSeat
import com.example.data.model.UserAccount
import com.example.game.CardEngine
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
import java.util.UUID
import kotlin.random.Random

class MultiplayerRoomRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "RP$suffix"
    }

    fun observePublicRooms(): Flow<List<GameRoom>> = flow {
        auth.currentUser?.uid ?: return@flow
        db.collection("game_rooms")
            .whereEqualTo("privateRoom", false)
            .limit(25)
            .snapshots()
            .map { snap ->
                snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "game_rooms")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        if (auth.currentUser?.uid != userId) return@flow
        db.collection("game_rooms")
            .whereArrayContains("playerUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) handleFirestoreError(fsErr ?: error, OperationType.LIST, "game_rooms")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeRoom(roomId: String): Flow<GameRoom?> = flow {
        auth.currentUser?.uid ?: return@flow
        db.collection("game_rooms").document(roomId)
            .snapshots()
            .map { it.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, "game_rooms/$roomId")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeRoomChat(roomId: String, userId: String): Flow<List<RoomChatMessage>> = flow {
        if (auth.currentUser?.uid != userId) return@flow
        db.collection("game_rooms").document(roomId).collection("chat")
            .whereArrayContains("memberUids", userId)
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) handleFirestoreError(fsErr ?: error, OperationType.LIST, "game_rooms/$roomId/chat")
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun createRoom(
        host: UserAccount,
        gameMode: String,
        privateRoom: Boolean,
        bootAmount: Long
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val roomCode = generateRoomCode()
        val safeBoot = bootAmount.coerceIn(50L, 5000L)
        val safeMode = if (gameMode in setOf("teen_patti_classic", "private_room", "ace_war", "andar_bahar_online")) gameMode else "private_room"
        val hostSeat = RoomSeat(
            uid = uid,
            username = host.username,
            playerCode = host.playerCode,
            avatarUrl = host.avatarUrl,
            ready = true,
            packed = false,
            seenCards = false,
            totalBet = 0L,
            lastAction = "Host Ready",
            cards = emptyList()
        )
        return try {
            db.collection("game_rooms").document(roomCode).set(
                mapOf(
                    "roomCode" to roomCode,
                    "hostUid" to uid,
                    "gameMode" to safeMode,
                    "privateRoom" to privateRoom,
                    "bootAmount" to safeBoot,
                    "potAmount" to 0L,
                    "currentStake" to safeBoot,
                    "status" to "waiting",
                    "roundNumber" to 0L,
                    "turnUid" to uid,
                    "winnerUid" to "",
                    "winnerSummary" to "",
                    "playerUids" to listOf(uid),
                    "seats" to mapOf(uid to hostSeat.toMap()),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(roomCodeInput: String, player: UserAccount): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val roomCode = roomCodeInput.trim().uppercase()
        if (roomCode.length < 4 || !roomCode.matches(Regex("^[A-Za-z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid Room ID (e.g., RP4829)"))
        }
        return try {
            val roomRef = db.collection("game_rooms").document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("Room $roomCode not found.")
                val room = snap.toObject(GameRoom::class.java) ?: throw IllegalStateException("Invalid room data")
                if (uid in room.playerUids) {
                    return@runTransaction // Reconnecting seamlessly!
                }
                if (room.status != "waiting") {
                    throw IllegalStateException("Round already in progress. Wait for the next hand!")
                }
                if (room.playerUids.size >= 5) {
                    throw IllegalStateException("Room $roomCode is full (5/5 players).")
                }
                val newSeat = RoomSeat(
                    uid = uid,
                    username = player.username,
                    playerCode = player.playerCode,
                    avatarUrl = player.avatarUrl,
                    ready = false,
                    packed = false,
                    seenCards = false,
                    totalBet = 0L,
                    lastAction = "Joined",
                    cards = emptyList()
                )
                val updatedUids = room.playerUids + uid
                val updatedSeats = room.seats.toMutableMap().apply {
                    put(uid, newSeat.toMap())
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "playerUids" to updatedUids,
                        "seats" to updatedSeats,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun quickMatchOrCreate(player: UserAccount, bootAmount: Long = 100L): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val openSnap = db.collection("game_rooms")
                .whereEqualTo("privateRoom", false)
                .limit(15)
                .get()
                .await()
            val candidate = openSnap.toObjects(GameRoom::class.java)
                .firstOrNull { room ->
                    (uid in room.playerUids) || (room.status == "waiting" && room.playerUids.size < 5)
                }
            if (candidate != null) {
                joinRoomByCode(candidate.roomCode, player)
            } else {
                createRoom(player, "teen_patti_classic", privateRoom = false, bootAmount = bootAmount)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "game_rooms")
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToRoom(sender: UserAccount, friend: FriendEntry, roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val notifId = "inv_${UUID.randomUUID().toString().take(12)}"
        return try {
            db.collection("users").document(friend.friendUid)
                .collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "userId" to friend.friendUid,
                        "title" to "Room Invite: $roomCode",
                        "body" to "${sender.username} invited you to join Teen Patti table $roomCode!",
                        "notifType" to "room_invite",
                        "roomCode" to roomCode,
                        "senderUid" to uid,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${friend.friendUid}/notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun toggleReady(roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val roomRef = db.collection("game_rooms").document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                val room = snap.toObject(GameRoom::class.java) ?: return@runTransaction
                val rawSeat = room.seats[uid] ?: return@runTransaction
                val seat = RoomSeat.fromMap(rawSeat)
                val toggled = seat.copy(
                    ready = !seat.ready,
                    lastAction = if (!seat.ready) "Ready" else "Waiting"
                )
                val updatedSeats = room.seats.toMutableMap().apply { put(uid, toggled.toMap()) }
                tx.update(
                    roomRef,
                    mapOf(
                        "seats" to updatedSeats,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun startMultiplayerRound(roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val roomRef = db.collection("game_rooms").document(roomCode)
            db.runTransaction { tx ->
                val room = tx.get(roomRef).toObject(GameRoom::class.java)
                    ?: throw IllegalStateException("Room not found")
                if (room.hostUid != uid) throw IllegalStateException("Only the host can deal cards")
                if (room.playerUids.size < 2) throw IllegalStateException("Wait for at least 2 players to join")

                val deck = CardEngine.shuffledDeck().toMutableList()
                val updatedSeats = mutableMapOf<String, Map<String, Any>>()
                var pot = 0L

                for (pUid in room.playerUids) {
                    val existingSeat = room.seats[pUid]?.let { RoomSeat.fromMap(it) }
                        ?: RoomSeat(uid = pUid, username = "Player")
                    val hand = listOf(deck.removeAt(0), deck.removeAt(0), deck.removeAt(0))
                        .map { it.code }
                    pot += room.bootAmount
                    updatedSeats[pUid] = existingSeat.copy(
                        ready = true,
                        packed = false,
                        seenCards = false,
                        totalBet = room.bootAmount,
                        lastAction = "Boot ${room.bootAmount}",
                        cards = hand
                    ).toMap()
                }

                tx.update(
                    roomRef,
                    mapOf(
                        "status" to "playing",
                        "roundNumber" to room.roundNumber + 1L,
                        "potAmount" to pot,
                        "currentStake" to room.bootAmount,
                        "turnUid" to room.playerUids.first(),
                        "winnerUid" to "",
                        "winnerSummary" to "",
                        "seats" to updatedSeats,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun performPlayerAction(roomCode: String, action: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val roomRef = db.collection("game_rooms").document(roomCode)
            var wonPot = 0L
            var winnerIdResult = ""

            db.runTransaction { tx ->
                val room = tx.get(roomRef).toObject(GameRoom::class.java)
                    ?: throw IllegalStateException("Room not found")
                if (room.status != "playing") throw IllegalStateException("Round is not active")
                val seatsMap = room.seats.toMutableMap()
                val mySeat = seatsMap[uid]?.let { RoomSeat.fromMap(it) }
                    ?: throw IllegalStateException("Not seated")

                if (action == "see") {
                    seatsMap[uid] = mySeat.copy(seenCards = true, lastAction = "Seen Cards").toMap()
                    tx.update(roomRef, mapOf("seats" to seatsMap, "updatedAt" to FieldValue.serverTimestamp()))
                    return@runTransaction
                }

                if (room.turnUid != uid) throw IllegalStateException("Wait for your turn")

                var pot = room.potAmount
                var stake = room.currentStake
                var newStatus = "playing"
                var winnerUid = ""
                var winnerSummary = ""

                when (action) {
                    "pack" -> {
                        seatsMap[uid] = mySeat.copy(packed = true, lastAction = "Packed").toMap()
                    }
                    "chaal" -> {
                        val bet = if (mySeat.seenCards) stake * 2L else stake
                        pot += bet
                        seatsMap[uid] = mySeat.copy(
                            totalBet = mySeat.totalBet + bet,
                            lastAction = if (mySeat.seenCards) "Chaal $bet" else "Blind $bet"
                        ).toMap()
                    }
                    "raise" -> {
                        stake = (stake * 2L).coerceAtMost(room.bootAmount * 16L)
                        val bet = if (mySeat.seenCards) stake * 2L else stake
                        pot += bet
                        seatsMap[uid] = mySeat.copy(
                            totalBet = mySeat.totalBet + bet,
                            lastAction = "Raise $bet"
                        ).toMap()
                    }
                    "show" -> {
                        val bet = if (mySeat.seenCards) stake * 2L else stake
                        pot += bet
                        seatsMap[uid] = mySeat.copy(
                            seenCards = true,
                            totalBet = mySeat.totalBet + bet,
                            lastAction = "Show!"
                        ).toMap()
                    }
                }

                val activeSeats = room.playerUids.mapNotNull { id ->
                    seatsMap[id]?.let { RoomSeat.fromMap(it) }
                }.filter { !it.packed }

                if (activeSeats.size <= 1 || action == "show") {
                    newStatus = "finished"
                    val winnerSeat = if (activeSeats.size == 1) {
                        activeSeats.first()
                    } else {
                        activeSeats.maxByOrNull { seat ->
                            val cards = seat.cards.mapNotNull { CardEngine.parseCode(it) }
                            CardEngine.evaluateTeenPattiHand(cards).score
                        } ?: activeSeats.first()
                    }
                    winnerUid = winnerSeat.uid
                    val eval = CardEngine.evaluateTeenPattiHand(winnerSeat.cards.mapNotNull { CardEngine.parseCode(it) })
                    winnerSummary = "${winnerSeat.username} won $pot coins (${eval.rankName})"
                    wonPot = pot
                    winnerIdResult = winnerUid
                }

                val nextTurnUid = if (newStatus == "finished") {
                    room.hostUid
                } else {
                    val idx = room.playerUids.indexOf(uid)
                    var nextUid = uid
                    for (offset in 1..room.playerUids.size) {
                        val candidateUid = room.playerUids[(idx + offset) % room.playerUids.size]
                        val candidateSeat = seatsMap[candidateUid]?.let { RoomSeat.fromMap(it) }
                        if (candidateSeat != null && !candidateSeat.packed) {
                            nextUid = candidateUid
                            break
                        }
                    }
                    nextUid
                }

                tx.update(
                    roomRef,
                    mapOf(
                        "potAmount" to pot,
                        "currentStake" to stake,
                        "status" to newStatus,
                        "turnUid" to nextTurnUid,
                        "winnerUid" to winnerUid,
                        "winnerSummary" to winnerSummary,
                        "seats" to seatsMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Credit winner's account if round finished and current user won
            if (winnerIdResult == uid && wonPot > 0L) {
                PlayerRepository(db, auth).recordGameSettlement(
                    gameTitle = "Online Teen Patti",
                    netCoinDelta = wonPot.coerceAtMost(25000L),
                    won = true,
                    isTeenPatti = true
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val roomRef = db.collection("game_rooms").document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) return@runTransaction
                val room = snap.toObject(GameRoom::class.java) ?: return@runTransaction
                val remaining = room.playerUids.filter { it != uid }
                if (remaining.isEmpty()) {
                    tx.delete(roomRef)
                } else {
                    val updatedSeats = room.seats.toMutableMap().apply { remove(uid) }
                    val newHost = if (room.hostUid == uid) remaining.first() else room.hostUid
                    val newTurn = if (room.turnUid == uid) remaining.first() else room.turnUid
                    tx.update(
                        roomRef,
                        mapOf(
                            "hostUid" to newHost,
                            "turnUid" to newTurn,
                            "playerUids" to remaining,
                            "seats" to updatedSeats,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "game_rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun sendRoomChat(
        roomCode: String,
        sender: UserAccount,
        rawText: String,
        memberUids: List<String>,
        enableSafetyFilter: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val trimmed = rawText.trim().take(150)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val moderated = if (enableSafetyFilter) CardEngine.moderateChatMessage(trimmed) else trimmed
        val msgId = "msg_${UUID.randomUUID().toString().take(12)}"
        return try {
            db.collection("game_rooms").document(roomCode)
                .collection("chat").document(msgId)
                .set(
                    mapOf(
                        "roomId" to roomCode,
                        "senderUid" to uid,
                        "senderUsername" to sender.username,
                        "text" to moderated,
                        "memberUids" to memberUids.take(5),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "game_rooms/$roomCode/chat/$msgId")
            Result.failure(e)
        }
    }
}
