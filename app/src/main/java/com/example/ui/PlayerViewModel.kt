package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerProfile
import com.example.data.ProgressRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class PlayerViewModel(
    private val repository: ProgressRepository
) : ViewModel() {

    private companion object {
        const val TAG = "PlayerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val isOfflineMode: Boolean = repository.isOfflineMode

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile()
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل ملف الطيار"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun retryInitialization() {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun upgradeFireRate(onSuccess: () -> Unit = {}) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.upgradeFireRate()
            result.onSuccess { onSuccess() }
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر ترقية سرعة الإطلاق"
            }
            _isMutating.value = false
        }
    }

    fun upgradeDamage(onSuccess: () -> Unit = {}) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.upgradeDamage()
            result.onSuccess { onSuccess() }
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر ترقية قوة الضرر"
            }
            _isMutating.value = false
        }
    }

    fun recordRunRewards(
        earnedCoins: Long,
        score: Long,
        waveReached: Int,
        enemiesDestroyed: Long
    ) {
        viewModelScope.launch {
            val result = repository.recordRunRewards(
                earnedCoins = earnedCoins,
                score = score,
                waveReached = waveReached,
                enemiesDestroyed = enemiesDestroyed
            )
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ نتائج الجولة"
            }
        }
    }
}
