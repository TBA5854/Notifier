package com.tba5854.notifier.ui.pages.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tba5854.notifier.network.RedisJobRepository
import com.tba5854.notifier.network.RedisResult
import com.tba5854.notifier.utils.RedisPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val url: String = "",
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: RedisPrefs,
    private val repository: RedisJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    fun setUrl(url: String) = _state.update { it.copy(url = url, error = null) }

    fun clearError() = _state.update { it.copy(error = null) }

    fun connect(onSuccess: () -> Unit) {
        val url = _state.value.url.trim()
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.testConnection(url)) {
                is RedisResult.Success -> {
                    prefs.setRedisUrl(url)
                    _state.update { it.copy(loading = false) }
                    onSuccess()
                }
                is RedisResult.Error -> {
                    _state.update { it.copy(loading = false, error = result.message) }
                }
            }
        }
    }
}
