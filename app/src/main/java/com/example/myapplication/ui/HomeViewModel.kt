package com.example.myapplication.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Anime
import com.example.myapplication.data.AnimeCache
import com.example.myapplication.data.AnimeRepository
import com.example.myapplication.glass.AnimeStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** What the screen is currently showing. */
sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val message: String) : HomeUiState
    data class Success(val anime: List<Anime>) : HomeUiState
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    // Plain fields, not constructor parameters: the default viewModel() factory
    // needs a constructor taking exactly one Application argument.
    private val repository = AnimeRepository()
    private val cache = AnimeCache(File(application.filesDir, "planning_cache.json"))

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Shows the cached list immediately, then refreshes it in the background. */
    fun load() {
        viewModelScope.launch {
            val cached = readCache()
            if (cached != null) {
                AnimeStore.install(cached)
                _uiState.value = HomeUiState.Success(cached)
            } else {
                _uiState.value = HomeUiState.Loading
            }
            refresh()
        }
    }

    /** Retry button: keeps a cached list on screen rather than flashing a spinner over it. */
    fun retry() {
        viewModelScope.launch {
            if (_uiState.value !is HomeUiState.Success) {
                _uiState.value = HomeUiState.Loading
            }
            refresh()
        }
    }

    private suspend fun refresh() {
        try {
            val raw = repository.fetchRawPlanningList(USER_NAME)
            // Parse before caching, so only a body we can actually read gets written.
            val list = repository.parsePlanningList(raw)
            AnimeStore.install(list)
            _uiState.value = HomeUiState.Success(list)
            cache.write(raw)
        } catch (e: Exception) {
            // Offline with a list already on screen is a non-event: keep showing it.
            if (_uiState.value !is HomeUiState.Success) {
                _uiState.value = HomeUiState.Error(e.message ?: "Something went wrong")
            }
        }
    }

    private suspend fun readCache(): List<Anime>? {
        val raw = cache.read() ?: return null
        return try {
            repository.parsePlanningList(raw)
        } catch (e: Exception) {
            // Corrupt or truncated cache: drop it and behave as if nothing was stored.
            cache.clear()
            null
        }
    }

    companion object {
        /** The AniList username whose PLANNING list we show. */
        const val USER_NAME = "kusokohei"
    }
}