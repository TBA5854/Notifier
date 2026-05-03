package com.tba5854.notifier.ui.pages.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tba5854.notifier.network.RedisJobRepository
import com.tba5854.notifier.network.RedisResult
import com.tba5854.notifier.utils.RedisPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val url: String = "",
    val savedUrl: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: RedisPrefs,
    private val repository: RedisJobRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = prefs.redisUrl.first()
            _state.update { it.copy(url = saved ?: "", savedUrl = saved) }
        }
    }

    fun setUrl(url: String) = _state.update { it.copy(url = url, error = null) }

    fun clearError() = _state.update { it.copy(error = null) }

    fun clearSuccess() = _state.update { it.copy(success = false) }

    fun save() {
        val url = _state.value.url.trim()
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.testConnection(url)) {
                is RedisResult.Success -> {
                    prefs.setRedisUrl(url)
                    _state.update { it.copy(loading = false, savedUrl = url, success = true) }
                }
                is RedisResult.Error -> {
                    _state.update { it.copy(loading = false, error = result.message) }
                }
            }
        }
    }

    fun clearUrl() {
        viewModelScope.launch {
            prefs.clearRedisUrl()
            _state.update { it.copy(url = "", savedUrl = null) }
        }
    }
}
