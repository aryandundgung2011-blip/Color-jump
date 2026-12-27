package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerRepository
import com.example.model.CharacterCatalog
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileEvent {
    data class Toast(val message: String) : ProfileEvent
    data object CharacterUnlocked : ProfileEvent
    data object CharacterEquipped : ProfileEvent
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class GameProfileViewModel(
    private val repository: PlayerRepository,
    val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    private val profileRetryTrigger = MutableStateFlow(0)
    private val leaderboardRetryTrigger = MutableStateFlow(0)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<ProfileEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ProfileEvent> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> = profileRetryTrigger
        .flatMapLatest {
            repository.observeProfile(currentUserId)
                .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                    if (profile != null) {
                        UiState.Success(profile)
                    } else {
                        UiState.Success(
                            PlayerProfile(
                                userId = currentUserId,
                                displayName = initialDisplayName?.takeIf { it.isNotBlank() }?.take(24) ?: "Sky Jumper"
                            )
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing profile", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load profile"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = leaderboardRetryTrigger
        .flatMapLatest {
            repository.observeLeaderboard(50L)
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing leaderboard", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load rankings"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, initialDisplayName)
                .onFailure { Log.w(TAG, "ensureProfileExists failed: ${it.message}") }
        }
    }

    fun retryProfile() {
        profileRetryTrigger.value += 1
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, null)
        }
    }

    fun retryLeaderboard() {
        leaderboardRetryTrigger.value += 1
    }

    fun recordRunCompleted(score: Long, coinsEarned: Long) {
        viewModelScope.launch {
            repository.recordRunCompleted(currentUserId, score, coinsEarned)
                .onFailure { err ->
                    Log.w(TAG, "Failed saving run: ${err.message}")
                    _events.tryEmit(ProfileEvent.Toast("Run saved locally; cloud sync will retry."))
                }
        }
    }

    fun unlockOrEquipCharacter(characterId: String) {
        val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
        val def = CharacterCatalog.all.firstOrNull { it.id == characterId } ?: return
        val unlocked = currentProfile.unlockedCharacterIds.contains(characterId) || characterId == "pip"

        if (unlocked) {
            if (currentProfile.selectedCharacterId == characterId) return
            viewModelScope.launch {
                _isBusy.value = true
                repository.selectCharacter(currentUserId, characterId)
                    .onSuccess {
                        _events.tryEmit(ProfileEvent.CharacterEquipped)
                        _events.tryEmit(ProfileEvent.Toast("${def.name} is ready to jump!"))
                    }
                    .onFailure {
                        _events.tryEmit(ProfileEvent.Toast("Couldn't equip ${def.name}. Try again."))
                    }
                _isBusy.value = false
            }
        } else {
            val missing = def.price - currentProfile.totalCoins
            if (missing > 0) {
                _events.tryEmit(ProfileEvent.Toast("Need $missing more coins to unlock ${def.name}!"))
                return
            }
            viewModelScope.launch {
                _isBusy.value = true
                repository.unlockAndEquipCharacter(currentUserId, characterId)
                    .onSuccess {
                        _events.tryEmit(ProfileEvent.CharacterUnlocked)
                        _events.tryEmit(ProfileEvent.Toast("${def.name} unlocked!"))
                    }
                    .onFailure {
                        _events.tryEmit(ProfileEvent.Toast("Couldn't unlock ${def.name}. Try again."))
                    }
                _isBusy.value = false
            }
        }
    }

    fun setAudioPreferences(musicEnabled: Boolean, sfxEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateAudioPreferences(currentUserId, musicEnabled, sfxEnabled)
        }
    }

    fun updateDisplayName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.length !in 2..24) {
            _events.tryEmit(ProfileEvent.Toast("Nickname must be 2 to 24 characters."))
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateDisplayName(currentUserId, trimmed)
                .onSuccess {
                    _events.tryEmit(ProfileEvent.Toast("Nickname updated!"))
                }
                .onFailure {
                    _events.tryEmit(ProfileEvent.Toast("Couldn't update nickname."))
                }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "GameProfileVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
