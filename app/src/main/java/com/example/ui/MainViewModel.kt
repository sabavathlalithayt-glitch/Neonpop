package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.EastDuoAudioEngine
import com.example.data.PlayerRepository
import com.example.data.PowerUpType
import com.example.model.AppScreen
import com.example.model.CoinOrder
import com.example.model.CoinPack
import com.example.model.GameConstants
import com.example.model.LevelScore
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: PlayerRepository,
    val audioEngine: EastDuoAudioEngine
) : ViewModel() {

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showAdDialog = MutableStateFlow(false)
    val showAdDialog: StateFlow<Boolean> = _showAdDialog.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile()
        .onEach { profile ->
            if (profile != null) {
                audioEngine.musicMuted = profile.musicMuted
                audioEngine.sfxMuted = profile.sfxMuted
                if (profile.musicMuted) audioEngine.stopMusic()
            }
        }
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile == null) {
                UiState.Loading
            } else {
                UiState.Success(profile)
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Unable to sync your NeonPop profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val levelScoresState: StateFlow<UiState<Map<Int, LevelScore>>> = repository.observeLevelScores()
        .map<Map<Int, LevelScore>, UiState<Map<Int, LevelScore>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Unable to load level scores."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val coinOrdersState: StateFlow<UiState<List<CoinOrder>>> = repository.observeCoinOrders()
        .map<List<CoinOrder>, UiState<List<CoinOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Unable to load coin orders."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to initialize profile."
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun navigateBack() {
        _currentScreen.value = when (_currentScreen.value) {
            AppScreen.Home -> AppScreen.Home
            AppScreen.Levels -> AppScreen.Home
            AppScreen.Shop -> AppScreen.Levels
            is AppScreen.Game -> AppScreen.Levels
        }
    }

    fun openAdDialog() {
        _showAdDialog.value = true
    }

    fun closeAdDialog() {
        _showAdDialog.value = false
    }

    fun openSettingsSheet() {
        _showSettingsSheet.value = true
    }

    fun closeSettingsSheet() {
        _showSettingsSheet.value = false
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun currentProfileOrNull(): UserProfile? = (profileState.value as? UiState.Success)?.data

    fun claimAdReward() {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.claimAdReward(profile)
                .onSuccess {
                    _showAdDialog.value = false
                    _snackbarMessage.value = "+${GameConstants.AD_COIN_REWARD} coins added!"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not claim ad reward."
                }
        }
    }

    fun claimLevelWin(levelNumber: Int, stars: Int, score: Int) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.claimLevelWin(profile, levelNumber, stars, score)
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not save win reward."
                }
        }
    }

    fun buyPowerUp(type: PowerUpType) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.buyPowerUp(profile, type)
                .onSuccess {
                    val label = if (type == PowerUpType.FIREBALL) "Fireball" else "Bomb"
                    _snackbarMessage.value = "$label added to your inventory!"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Purchase failed."
                }
        }
    }

    suspend fun consumeOrBuyPowerUp(type: PowerUpType): Boolean {
        val profile = currentProfileOrNull() ?: return false
        val result = repository.consumeOrBuyPowerUp(profile, type)
        result.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Not enough coins for power-up."
        }
        return result.isSuccess
    }

    fun buyOrEquipSkin(skinId: String, skinName: String) {
        val profile = currentProfileOrNull() ?: return
        val alreadyOwned = profile.unlockedSkins.contains(skinId)
        viewModelScope.launch {
            repository.buyAndEquipSkin(profile, skinId)
                .onSuccess {
                    _snackbarMessage.value = if (alreadyOwned) {
                        "$skinName equipped!"
                    } else {
                        "Unlocked & equipped $skinName!"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not unlock skin."
                }
        }
    }

    fun saveSettings(displayName: String, phoneNumber: String?, musicMuted: Boolean, sfxMuted: Boolean) {
        audioEngine.musicMuted = musicMuted
        audioEngine.sfxMuted = sfxMuted
        if (musicMuted) audioEngine.stopMusic()
        viewModelScope.launch {
            repository.saveProfileSettings(displayName, phoneNumber, musicMuted, sfxMuted)
                .onSuccess {
                    _snackbarMessage.value = "Settings saved!"
                    _showSettingsSheet.value = false
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to save settings."
                }
        }
    }

    fun toggleMusicMute() {
        val profile = currentProfileOrNull() ?: return
        val nextMuted = !profile.musicMuted
        audioEngine.musicMuted = nextMuted
        if (nextMuted) audioEngine.stopMusic() else audioEngine.startMusic()
        viewModelScope.launch {
            repository.updateAudioPreferences(nextMuted, profile.sfxMuted)
        }
    }

    fun submitCoinOrder(pack: CoinPack, utrReference: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.submitCoinOrder(pack, utrReference)
                .onSuccess {
                    _snackbarMessage.value = "Order recorded as PENDING for ₹${pack.amountInr} (${pack.coins} coins)."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not submit order."
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appCtx = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        repository = PlayerRepository(appCtx),
                        audioEngine = EastDuoAudioEngine()
                    ) as T
                }
            }
        }
    }
}
