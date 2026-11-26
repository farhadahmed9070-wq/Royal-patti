package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.CoinHistoryEntry
import com.example.data.model.CoinTransfer
import com.example.data.model.DailyMission
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.GameRoom
import com.example.data.model.PlayerPreferences
import com.example.data.model.PublicProfile
import com.example.data.model.RoomChatMessage
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.repository.FriendsAndCoinsRepository
import com.example.data.repository.MultiplayerRoomRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.unwrapFirestoreMessage
import com.example.game.SoundEffectsManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RoyalPattiViewModel(
    val currentUserId: String,
    private val playerRepo: PlayerRepository,
    private val friendsRepo: FriendsAndCoinsRepository,
    private val roomRepo: MultiplayerRoomRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private companion object {
        const val TAG = "RoyalPattiVM"
        const val STOP_TIMEOUT = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Stream error [$label]", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
                initialValue = UiState.Loading
            )

    val accountState: StateFlow<UiState<UserAccount?>> =
        playerRepo.observeUserAccount(currentUserId).toUiStateFlow("account")

    val coinHistoryState: StateFlow<UiState<List<CoinHistoryEntry>>> =
        playerRepo.observeCoinHistory(currentUserId).toUiStateFlow("coin history")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        playerRepo.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val missionsState: StateFlow<UiState<List<DailyMission>>> =
        playerRepo.observeDailyMissions(currentUserId).toUiStateFlow("missions")

    val leaderboardState: StateFlow<UiState<List<PublicProfile>>> =
        playerRepo.observeLeaderboard().toUiStateFlow("rankings")

    val friendsState: StateFlow<UiState<List<FriendEntry>>> =
        friendsRepo.observeFriends(currentUserId).toUiStateFlow("friends")

    val friendRequestsState: StateFlow<UiState<List<FriendRequest>>> =
        friendsRepo.observeFriendRequests(currentUserId).toUiStateFlow("friend requests")

    val coinTransfersState: StateFlow<UiState<List<CoinTransfer>>> =
        friendsRepo.observeCoinTransfers(currentUserId)
            .onEach { transfers ->
                // Auto-settle incoming friend coin gifts atomically
                val pending = transfers.any { it.recipientId == currentUserId && !it.creditedToRecipient }
                if (pending) {
                    viewModelScope.launch {
                        friendsRepo.settleIncomingTransfers(transfers)
                    }
                }
            }
            .toUiStateFlow("transfers")

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> =
        roomRepo.observePublicRooms().toUiStateFlow("public rooms")

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> =
        roomRepo.observeMyRooms(currentUserId).toUiStateFlow("my rooms")

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val activeRoomState: StateFlow<UiState<GameRoom?>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(null)
            else roomRepo.observeRoom(roomId)
        }
        .toUiStateFlow("active room")

    val activeRoomChatState: StateFlow<UiState<List<RoomChatMessage>>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else roomRepo.observeRoomChat(roomId, currentUserId)
        }
        .toUiStateFlow("room chat")

    val preferences: StateFlow<PlayerPreferences> = prefsRepo.preferencesFlow
        .onEach { prefs ->
            SoundEffectsManager.soundEnabled = prefs.soundEnabled
            SoundEffectsManager.updateMusicState(prefs.musicEnabled)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
            initialValue = PlayerPreferences()
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PublicProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicProfile>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _lastTransferSuccess = MutableStateFlow<CoinTransfer?>(null)
    val lastTransferSuccess: StateFlow<CoinTransfer?> = _lastTransferSuccess.asStateFlow()

    init {
        viewModelScope.launch {
            val res = playerRepo.ensureUserInitialized()
            res.onFailure { err ->
                _statusMessage.value = err.unwrapFirestoreMessage("Failed to initialize player profile")
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearTransferSuccess() {
        _lastTransferSuccess.value = null
    }

    fun currentAccount(): UserAccount? = (accountState.value as? UiState.Success)?.data

    fun todayKey(): String = playerRepo.currentUtcDayKey()

    fun setActiveRoomId(roomId: String?) {
        _activeRoomId.value = roomId
    }

    suspend fun setOfflineBeforeSignOut() {
        playerRepo.setOnlineStatus("offline")
        SoundEffectsManager.updateMusicState(false)
    }

    fun updateProfile(username: String, avatarUrl: String, discoverable: Boolean) {
        viewModelScope.launch {
            playerRepo.updateProfile(username, avatarUrl, discoverable)
                .onSuccess {
                    prefsRepo.setDiscoverable(discoverable)
                    _statusMessage.value = "Profile updated!"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not update profile") }
        }
    }

    fun claimDailyLogin() {
        viewModelScope.launch {
            playerRepo.claimDailyLoginReward()
                .onSuccess { amt ->
                    SoundEffectsManager.playWinFanfare()
                    _statusMessage.value = "Claimed +$amt daily virtual coins!"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Daily reward already claimed") }
        }
    }

    fun claimFreeSpin(prize: Long) {
        viewModelScope.launch {
            playerRepo.claimFreeSpinReward(prize)
                .onSuccess { amt ->
                    SoundEffectsManager.playWinFanfare()
                    _statusMessage.value = "Lucky Spin won +$amt virtual coins!"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Spin unavailable") }
        }
    }

    fun claimFreeCoinRefill() {
        viewModelScope.launch {
            playerRepo.claimEmergencyTopUp()
                .onSuccess { amt ->
                    SoundEffectsManager.playChipClink()
                    _statusMessage.value = "Added +$amt free entertainment coins!"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Coin refill unavailable") }
        }
    }

    fun claimMission(mission: DailyMission) {
        viewModelScope.launch {
            playerRepo.claimMissionReward(mission)
                .onSuccess { amt ->
                    SoundEffectsManager.playWinFanfare()
                    _statusMessage.value = "Mission claimed: +$amt virtual coins!"
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Cannot claim mission") }
        }
    }

    fun settlePracticeOrSoloGame(title: String, netCoins: Long, won: Boolean, isTeenPatti: Boolean = false) {
        viewModelScope.launch {
            playerRepo.recordGameSettlement(title, netCoins, won, isTeenPatti)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not save match result") }
        }
    }

    fun searchPlayers(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            friendsRepo.searchPlayers(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Search failed") }
            _isSearching.value = false
        }
    }

    fun sendFriendRequest(target: PublicProfile) {
        val me = currentAccount() ?: return
        viewModelScope.launch {
            friendsRepo.sendFriendRequest(me, target)
                .onSuccess { _statusMessage.value = "Friend request sent to ${target.username}" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Request failed") }
        }
    }

    fun acceptFriendRequest(req: FriendRequest) {
        viewModelScope.launch {
            friendsRepo.acceptFriendRequest(req)
                .onSuccess { _statusMessage.value = "You and ${req.fromUsername} are now friends!" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Accept failed") }
        }
    }

    fun rejectFriendRequest(req: FriendRequest) {
        viewModelScope.launch {
            friendsRepo.rejectFriendRequest(req)
                .onSuccess { _statusMessage.value = "Friend request declined" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Decline failed") }
        }
    }

    fun sendCoinsToFriend(friend: FriendEntry, amount: Long, note: String, onDone: () -> Unit = {}) {
        val me = currentAccount() ?: return
        val reqId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        viewModelScope.launch {
            friendsRepo.sendCoinsToFriend(me, friend, amount, note, reqId)
                .onSuccess { transfer ->
                    SoundEffectsManager.playWinFanfare()
                    _lastTransferSuccess.value = transfer
                    onDone()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Coin transfer failed") }
        }
    }

    fun createOnlineRoom(gameMode: String, privateRoom: Boolean, bootAmount: Long, onCreated: (String) -> Unit) {
        val me = currentAccount() ?: return
        viewModelScope.launch {
            roomRepo.createRoom(me, gameMode, privateRoom, bootAmount)
                .onSuccess { code ->
                    _activeRoomId.value = code
                    playerRepo.setOnlineStatus("in_game")
                    onCreated(code)
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not create room") }
        }
    }

    fun joinRoomByCode(code: String, onJoined: (String) -> Unit) {
        val me = currentAccount() ?: return
        viewModelScope.launch {
            roomRepo.joinRoomByCode(code, me)
                .onSuccess { roomCode ->
                    _activeRoomId.value = roomCode
                    playerRepo.setOnlineStatus("in_game")
                    onJoined(roomCode)
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not join room") }
        }
    }

    fun quickMatchClassic(bootAmount: Long = 100L, onMatched: (String) -> Unit) {
        val me = currentAccount() ?: return
        viewModelScope.launch {
            roomRepo.quickMatchOrCreate(me, bootAmount)
                .onSuccess { code ->
                    _activeRoomId.value = code
                    playerRepo.setOnlineStatus("in_game")
                    onMatched(code)
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Matchmaking error") }
        }
    }

    fun inviteFriendToRoom(friend: FriendEntry, roomCode: String) {
        val me = currentAccount() ?: return
        viewModelScope.launch {
            roomRepo.inviteFriendToRoom(me, friend, roomCode)
                .onSuccess { _statusMessage.value = "Invited ${friend.friendUsername} to room $roomCode" }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Invite failed") }
        }
    }

    fun toggleReady(roomCode: String) {
        viewModelScope.launch {
            roomRepo.toggleReady(roomCode)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Failed to update ready state") }
        }
    }

    fun startOnlineRound(roomCode: String) {
        viewModelScope.launch {
            SoundEffectsManager.playCardDeal()
            roomRepo.startMultiplayerRound(roomCode)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not start round") }
        }
    }

    fun performOnlineAction(roomCode: String, action: String) {
        viewModelScope.launch {
            if (action in setOf("chaal", "raise", "show")) SoundEffectsManager.playChipClink()
            roomRepo.performPlayerAction(roomCode, action)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Action failed") }
        }
    }

    fun leaveOnlineRoom(roomCode: String, onLeft: () -> Unit = {}) {
        viewModelScope.launch {
            roomRepo.leaveRoom(roomCode)
                .onSuccess {
                    _activeRoomId.value = null
                    playerRepo.setOnlineStatus("online")
                    onLeft()
                }
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not leave room") }
        }
    }

    fun sendRoomChat(roomCode: String, text: String, memberUids: List<String>) {
        val me = currentAccount() ?: return
        val filterEnabled = preferences.value.chatSafetyFilter
        viewModelScope.launch {
            roomRepo.sendRoomChat(roomCode, me, text, memberUids, filterEnabled)
                .onFailure { _statusMessage.value = it.unwrapFirestoreMessage("Could not send message") }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { playerRepo.markNotificationRead(notifId) }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch { playerRepo.deleteNotification(notifId) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setMusicEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationsEnabled(enabled) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.setLanguage(lang) }
    }

    fun setDiscoverable(discoverable: Boolean) {
        val me = currentAccount() ?: return
        updateProfile(me.username, me.avatarUrl, discoverable)
    }

    fun setChatSafetyFilter(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setChatSafetyFilter(enabled) }
    }
}
