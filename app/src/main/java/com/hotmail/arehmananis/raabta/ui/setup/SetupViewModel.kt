package com.hotmail.arehmananis.raabta.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.defaultUnmuteTimes
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.PermissionAudit
import com.hotmail.arehmananis.raabta.system.SetupItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SetupUiState(val profile: Profile = Profile.MALE, val missing: List<SetupItem> = SetupItem.entries)

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val audit: PermissionAudit,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = mutableState.asStateFlow()

    fun refresh() = viewModelScope.launch {
        val current = settings.current()
        mutableState.value = SetupUiState(current.profile, audit.status(current).missing)
    }

    fun chooseProfile(profile: Profile) = viewModelScope.launch {
        settings.update { it.copy(profile = profile, unmuteTimes = defaultUnmuteTimes(profile)) }
        refresh()
    }

    fun finish(done: () -> Unit) = viewModelScope.launch {
        settings.update { it.copy(setupCompleted = true) }
        done()
    }
}
