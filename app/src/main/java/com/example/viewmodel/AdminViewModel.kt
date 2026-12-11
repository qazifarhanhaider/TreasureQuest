package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminSnapshot
import com.example.data.TreasureRepository
import com.example.model.GameSettings
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorldConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: TreasureRepository
) : ViewModel() {

    private val _snapshotState = MutableStateFlow<UiState<AdminSnapshot>>(UiState.Loading)
    val snapshotState: StateFlow<UiState<AdminSnapshot>> = _snapshotState.asStateFlow()

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    init {
        refresh()
    }

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            _snapshotState.value = UiState.Loading
            repository.adminFetchDashboardSnapshot()
                .onSuccess { _snapshotState.value = UiState.Success(it) }
                .onFailure { _snapshotState.value = UiState.Error(it.localizedMessage ?: "Admin access required") }
        }
    }

    fun saveSettings(settings: GameSettings) {
        viewModelScope.launch {
            repository.adminSaveGameSettings(settings)
                .onSuccess {
                    _adminMessage.value = "Server reward & ad settings updated."
                    refresh()
                }
                .onFailure { _adminMessage.value = it.localizedMessage }
        }
    }

    fun saveWorld(world: WorldConfig) {
        viewModelScope.launch {
            repository.adminSaveWorldConfig(world)
                .onSuccess {
                    _adminMessage.value = "World ${world.worldNumber} updated."
                    refresh()
                }
                .onFailure { _adminMessage.value = it.localizedMessage }
        }
    }

    fun createMission(
        title: String,
        description: String,
        type: String,
        metric: String,
        target: Long,
        rewardCoins: Long
    ) {
        if (title.isBlank() || description.isBlank()) {
            _adminMessage.value = "Enter a mission title and description."
            return
        }
        viewModelScope.launch {
            repository.adminCreateMission(title, description, type, metric, target, rewardCoins)
                .onSuccess {
                    _adminMessage.value = "New mission published to players!"
                    refresh()
                }
                .onFailure { _adminMessage.value = it.localizedMessage }
        }
    }

    fun updateUserAccount(
        user: UserProfile,
        newStatus: String,
        coinBonusDelta: Long,
        promoPointsDelta: Long
    ) {
        viewModelScope.launch {
            repository.adminUpdateUserStatusAndBonus(user, newStatus, coinBonusDelta, promoPointsDelta)
                .onSuccess {
                    _adminMessage.value = "Updated ${user.displayName}'s account."
                    refresh()
                }
                .onFailure { _adminMessage.value = it.localizedMessage }
        }
    }
}
