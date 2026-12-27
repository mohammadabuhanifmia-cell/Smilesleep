package com.example.knowledge

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArenaUserProfile
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private class RetryPermissionException : RuntimeException()

sealed interface ShareKnowledgeUiState {
    data object SignedOut : ShareKnowledgeUiState
    data object Loading : ShareKnowledgeUiState
    data class Success(val items: List<SharedKnowledgeItem>) : ShareKnowledgeUiState
    data class Error(val message: String) : ShareKnowledgeUiState
}

class ShareKnowledgeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ShareKnowledgeRepository(application)

    private val _rawItems = MutableStateFlow<List<SharedKnowledgeItem>>(emptyList())
    private val _uiState = MutableStateFlow<ShareKnowledgeUiState>(ShareKnowledgeUiState.SignedOut)
    val uiState: StateFlow<ShareKnowledgeUiState> = _uiState.asStateFlow()

    private val _sortMode = MutableStateFlow(KnowledgeSortMode.LATEST)
    val sortMode: StateFlow<KnowledgeSortMode> = _sortMode.asStateFlow()

    private val _formatFilter = MutableStateFlow(KnowledgeFormatFilter.ALL)
    val formatFilter: StateFlow<KnowledgeFormatFilter> = _formatFilter.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var observeJob: Job? = null
    private var observingSignedIn = false

    private val _sessionViewedKeys = mutableSetOf<String>()

    val filteredItems: StateFlow<List<SharedKnowledgeItem>> = combine(
        _rawItems,
        _sortMode,
        _formatFilter,
        _selectedCategory,
    ) { list, sort, format, cat ->
        val filtered = list.filter { item ->
            val matchFormat = when (format) {
                KnowledgeFormatFilter.ALL -> true
                KnowledgeFormatFilter.VIDEOS -> !item.shortVideo
                KnowledgeFormatFilter.SHORTS -> item.shortVideo
            }
            val matchCat = cat == null || item.category.equals(cat, ignoreCase = true)
            matchFormat && matchCat
        }
        when (sort) {
            KnowledgeSortMode.LATEST -> filtered.sortedByDescending { it.createdAtMs }
            KnowledgeSortMode.MOST_VIEWED -> filtered.sortedWith(
                compareByDescending<SharedKnowledgeItem> { it.uniqueViewCount }
                    .thenByDescending { it.createdAtMs },
            )
            KnowledgeSortMode.MOST_LOVED -> filtered.sortedWith(
                compareByDescending<SharedKnowledgeItem> { it.loveCount }
                    .thenByDescending { it.uniqueViewCount }
                    .thenByDescending { it.createdAtMs },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun syncAuth(isSignedIn: Boolean) {
        if (!isSignedIn) {
            observingSignedIn = false
            observeJob?.cancel()
            observeJob = null
            _rawItems.value = emptyList()
            _uiState.value = ShareKnowledgeUiState.SignedOut
            return
        }
        if (observingSignedIn && observeJob?.isActive == true) return
        startObserving()
    }

    fun retry() {
        startObserving()
    }

    private fun startObserving() {
        observeJob?.cancel()
        observingSignedIn = true
        _uiState.value = ShareKnowledgeUiState.Loading
        observeJob = viewModelScope.launch {
            var attempt = 0
            while (true) {
                val user = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }.getOrNull()
                if (user != null) {
                    runCatching { user.getIdToken(attempt > 0).await() }
                }
                var shouldRetry = false
                try {
                    repository.observeItems().collect { result ->
                        result.onSuccess { list ->
                            attempt = 0
                            _rawItems.value = list
                            _uiState.value = ShareKnowledgeUiState.Success(list)
                        }.onFailure { err ->
                            val msg = err.message.orEmpty()
                            val isPerm = msg.contains("permission", ignoreCase = true) ||
                                msg.contains("PERMISSION_DENIED", ignoreCase = true)
                            if (isPerm && attempt < 2 && user != null) {
                                shouldRetry = true
                                _uiState.value = ShareKnowledgeUiState.Loading
                                throw RetryPermissionException()
                            } else {
                                _uiState.value = ShareKnowledgeUiState.Error(
                                    err.message ?: "Unable to load shared videos right now.",
                                )
                            }
                        }
                    }
                } catch (_: RetryPermissionException) {
                    attempt += 1
                    delay(if (attempt == 1) 450L else 950L)
                }
                if (!shouldRetry) break
            }
        }
    }

    fun setSortMode(mode: KnowledgeSortMode) {
        _sortMode.value = mode
    }

    fun setFormatFilter(filter: KnowledgeFormatFilter) {
        _formatFilter.value = filter
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun clearNotice() {
        _notice.value = null
    }

    fun publishItem(
        user: FirebaseUser?,
        profile: ArenaUserProfile?,
        parsedLink: ParsedYouTubeLink,
        title: String,
        valuableNote: String,
        category: String,
        onSuccess: () -> Unit,
    ) {
        if (user == null) {
            _notice.value = "Please sign in with Google to share a video."
            return
        }
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            val res = repository.publishItem(
                user = user,
                profile = profile,
                parsedLink = parsedLink,
                title = title,
                valuableNote = valuableNote,
                category = category,
            )
            _isPublishing.value = false
            res.onSuccess {
                _notice.value = if (parsedLink.isShort) "Short shared with the community!" else "Video shared with the community!"
                onSuccess()
            }.onFailure { err ->
                _notice.value = err.message ?: "Could not publish video."
            }
        }
    }

    fun recordView(item: SharedKnowledgeItem, currentUid: String?) {
        val uid = currentUid?.trim().orEmpty()
        if (uid.isEmpty() || item.id.isBlank()) return
        if (uid in item.viewedByUids) return
        val sessionKey = "${uid}_${item.id}"
        if (!_sessionViewedKeys.add(sessionKey)) return
        viewModelScope.launch {
            val res = repository.recordUniqueView(item.id, uid)
            if (res.isFailure) {
                _sessionViewedKeys.remove(sessionKey)
            }
        }
    }

    fun toggleLove(item: SharedKnowledgeItem, currentUid: String?) {
        if (currentUid.isNullOrBlank()) {
            _notice.value = "Sign in with Google to love videos."
            return
        }
        val currentlyLoved = currentUid in item.lovedByUids
        viewModelScope.launch {
            val res = repository.toggleLove(item.id, currentUid, currentlyLoved)
            res.onFailure { err ->
                _notice.value = err.message ?: "Could not update reaction."
            }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteItem(itemId)
            res.onSuccess {
                _notice.value = "Removed shared item."
            }.onFailure { err ->
                _notice.value = err.message ?: "Could not delete item."
            }
        }
    }

    suspend fun fetchSuggestedTitle(normalizedUrl: String): Result<String> =
        YouTubeOEmbedFetcher.fetchSuggestedTitle(normalizedUrl)
}
