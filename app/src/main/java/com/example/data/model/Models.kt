package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerCode: String = "",
    val username: String = "Royal Player",
    val usernameLower: String = "royal player",
    val avatarUrl: String = "preset:crown",
    val level: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 10000L,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val dailySentCoins: Long = 0L,
    val lastTransferDay: String = "",
    val lastDailyClaimDay: String = "",
    val lastSpinDay: String = "",
    val onlineStatus: String = "online",
    val discoverable: Boolean = true,
    val lastClaimedTransferId: String = "",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerCode: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val avatarUrl: String = "preset:crown",
    val level: Long = 1L,
    val coins: Long = 0L,
    val gamesWon: Long = 0L,
    val onlineStatus: String = "offline",
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val friendCode: String = "",
    val friendUsername: String = "",
    val friendAvatarUrl: String = "preset:crown",
    val status: String = "accepted",
    val requestId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val fromPlayerCode: String = "",
    val fromAvatarUrl: String = "preset:crown",
    val toUid: String = "",
    val toUsername: String = "",
    val toPlayerCode: String = "",
    val toAvatarUrl: String = "preset:crown",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransfer(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderUsername: String = "",
    val senderPlayerCode: String = "",
    val recipientId: String = "",
    val recipientUsername: String = "",
    val recipientPlayerCode: String = "",
    val amount: Long = 0L,
    val note: String = "",
    val participantUids: List<String> = emptyList(),
    val creditedToRecipient: Boolean = false,
    val clientRequestId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "daily_reward",
    val amount: Long = 0L,
    val counterpartyName: String = "",
    val counterpartyCode: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val notifType: String = "system",
    val roomCode: String = "",
    val senderUid: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyMission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val missionKey: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val rewardCoins: Long = 200L,
    val claimedFlag: Boolean = false,
    val dayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RoomSeat(
    val uid: String = "",
    val username: String = "",
    val playerCode: String = "",
    val avatarUrl: String = "preset:crown",
    val ready: Boolean = false,
    val packed: Boolean = false,
    val seenCards: Boolean = false,
    val totalBet: Long = 0L,
    val lastAction: String = "",
    val cards: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "username" to username,
        "playerCode" to playerCode,
        "avatarUrl" to avatarUrl,
        "ready" to ready,
        "packed" to packed,
        "seenCards" to seenCards,
        "totalBet" to totalBet,
        "lastAction" to lastAction,
        "cards" to cards
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): RoomSeat {
            val rawCards = (map["cards"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return RoomSeat(
                uid = map["uid"] as? String ?: "",
                username = map["username"] as? String ?: "Player",
                playerCode = map["playerCode"] as? String ?: "",
                avatarUrl = map["avatarUrl"] as? String ?: "preset:crown",
                ready = map["ready"] as? Boolean ?: false,
                packed = map["packed"] as? Boolean ?: false,
                seenCards = map["seenCards"] as? Boolean ?: false,
                totalBet = (map["totalBet"] as? Number)?.toLong() ?: 0L,
                lastAction = map["lastAction"] as? String ?: "",
                cards = rawCards
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val gameMode: String = "teen_patti_classic",
    val privateRoom: Boolean = false,
    val bootAmount: Long = 100L,
    val potAmount: Long = 0L,
    val currentStake: Long = 100L,
    val status: String = "waiting",
    val roundNumber: Long = 0L,
    val turnUid: String = "",
    val winnerUid: String = "",
    val winnerSummary: String = "",
    val playerUids: List<String> = emptyList(),
    val seats: Map<String, Map<String, Any>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedSeats(): List<RoomSeat> {
        return playerUids.mapNotNull { uid ->
            val raw = seats[uid] ?: return@mapNotNull null
            RoomSeat.fromMap(raw)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RoomChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderUsername: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PlayerPreferences(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = "English",
    val discoverable: Boolean = true,
    val chatSafetyFilter: Boolean = true
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
