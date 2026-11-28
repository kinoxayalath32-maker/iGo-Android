package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminUsersStats
import com.example.data.model.CurrencyOption
import com.example.data.model.Group
import com.example.data.model.UserProfile
import com.example.data.remote.unwrapFirestoreException
import com.example.data.repository.AppBillRepository
import com.example.ui.components.UiState
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminPanelState(
    val stats: AdminUsersStats = AdminUsersStats(),
    val statsLoaded: Boolean = false,
    val users: List<UserProfile> = emptyList(),
    val searchQuery: String = "",
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isSearching: Boolean = false,
    val hasMore: Boolean = false,
    val nextCursorToken: String? = null,
    val error: String? = null
)

sealed interface JoinActionState {
    data object Idle : JoinActionState
    data object Loading : JoinActionState
    data class RequirePassword(val group: Group) : JoinActionState
    data class Error(val message: String) : JoinActionState
    data class Success(val groupCode: String) : JoinActionState
}

class HomeViewModel(
    private val repository: AppBillRepository,
    private val userId: String
) : ViewModel() {

    companion object {
        const val ADMIN_PAGE_SIZE = 30
    }

    val isAdmin: Boolean = repository.isCurrentUserVerifiedAdmin()

    private val _adminPanelState = MutableStateFlow(AdminPanelState())
    val adminPanelState: StateFlow<AdminPanelState> = _adminPanelState.asStateFlow()
    private var adminSearchJob: Job? = null

    init {
        if (userId.isNotBlank()) {
            viewModelScope.launch {
                repository.touchUserActivity(userId)
            }
        }
        if (isAdmin) {
            refreshAdminStats()
        }
    }

    fun refreshAdminStats() {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.fetchAdminUsersStats()
                .onSuccess { stats ->
                    _adminPanelState.update {
                        it.copy(stats = stats, statsLoaded = true)
                    }
                }
        }
    }

    fun openAdminUsersSheet() {
        if (!isAdmin) return
        refreshAdminStats()
        val current = _adminPanelState.value
        if (current.users.isEmpty() && !current.isLoadingInitial && current.searchQuery.isBlank()) {
            loadFirstAdminPage()
        }
    }

    fun refreshAdminPanel() {
        if (!isAdmin) return
        refreshAdminStats()
        val q = _adminPanelState.value.searchQuery.trim()
        if (q.isNotBlank()) {
            performAdminSearch(q)
        } else {
            loadFirstAdminPage()
        }
    }

    private fun loadFirstAdminPage() {
        viewModelScope.launch {
            _adminPanelState.update {
                it.copy(isLoadingInitial = true, error = null)
            }
            repository.fetchAdminUsersPage(pageSize = ADMIN_PAGE_SIZE, cursorToken = null)
                .onSuccess { page ->
                    _adminPanelState.update {
                        it.copy(
                            users = page.users,
                            hasMore = page.hasMore,
                            nextCursorToken = page.nextCursorToken,
                            isLoadingInitial = false,
                            isSearching = false,
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _adminPanelState.update {
                        it.copy(
                            isLoadingInitial = false,
                            error = err.message ?: AppErrorCodes.LOAD_USER_FAILED
                        )
                    }
                }
        }
    }

    fun loadMoreAdminUsers() {
        if (!isAdmin) return
        val current = _adminPanelState.value
        if (current.isLoadingMore || current.isLoadingInitial || !current.hasMore || current.searchQuery.isNotBlank()) {
            return
        }
        val cursor = current.nextCursorToken ?: return
        viewModelScope.launch {
            _adminPanelState.update { it.copy(isLoadingMore = true, error = null) }
            repository.fetchAdminUsersPage(pageSize = ADMIN_PAGE_SIZE, cursorToken = cursor)
                .onSuccess { page ->
                    _adminPanelState.update { state ->
                        val merged = (state.users + page.users).distinctBy { it.userId }
                        state.copy(
                            users = merged,
                            hasMore = page.hasMore,
                            nextCursorToken = page.nextCursorToken,
                            isLoadingMore = false,
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _adminPanelState.update {
                        it.copy(
                            isLoadingMore = false,
                            error = err.message ?: AppErrorCodes.LOAD_USER_FAILED
                        )
                    }
                }
        }
    }

    fun updateAdminSearchQuery(query: String) {
        if (!isAdmin) return
        _adminPanelState.update { it.copy(searchQuery = query, error = null) }
        adminSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            loadFirstAdminPage()
            return
        }
        adminSearchJob = viewModelScope.launch {
            delay(280L)
            performAdminSearch(trimmed)
        }
    }

    private fun performAdminSearch(trimmedQuery: String) {
        viewModelScope.launch {
            _adminPanelState.update { it.copy(isSearching = true, error = null) }
            repository.searchAdminUsers(trimmedQuery, limit = ADMIN_PAGE_SIZE)
                .onSuccess { matches ->
                    _adminPanelState.update { state ->
                        if (state.searchQuery.trim() == trimmedQuery) {
                            state.copy(
                                users = matches,
                                hasMore = false,
                                nextCursorToken = null,
                                isSearching = false,
                                error = null
                            )
                        } else {
                            state
                        }
                    }
                }
                .onFailure { err ->
                    _adminPanelState.update {
                        it.copy(
                            isSearching = false,
                            error = err.message ?: AppErrorCodes.LOAD_USER_FAILED
                        )
                    }
                }
        }
    }

    val appLanguage: StateFlow<AppLanguage> = repository.observeAppLanguage()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppLanguage.TH
        )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(userId)
        .map<UserProfile, UiState<UserProfile>> { profile ->
            if (profile.userId.isBlank()) {
                UiState.Loading
            } else {
                UiState.Success(profile)
            }
        }
        .catch { err ->
            val fsErr = err.unwrapFirestoreException()
            if (err is CancellationException && fsErr == null) throw err
            emit(UiState.Error(fsErr?.localizedMessage ?: err.message ?: AppErrorCodes.LOAD_USER_FAILED))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val groupsState: StateFlow<UiState<List<Group>>> = repository.observeUserGroups(userId)
        .map<List<Group>, UiState<List<Group>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = err.unwrapFirestoreException()
            if (err is CancellationException && fsErr == null) throw err
            emit(UiState.Error(fsErr?.localizedMessage ?: err.message ?: AppErrorCodes.LOAD_GROUPS_FAILED))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()

    private val _joinState = MutableStateFlow<JoinActionState>(JoinActionState.Idle)
    val joinState: StateFlow<JoinActionState> = _joinState.asStateFlow()

    private val _generatedGroupCode = MutableStateFlow("")
    val generatedGroupCode: StateFlow<String> = _generatedGroupCode.asStateFlow()

    private val _isGeneratingCode = MutableStateFlow(false)
    val isGeneratingCode: StateFlow<Boolean> = _isGeneratingCode.asStateFlow()

    private val _isCreatingGroup = MutableStateFlow(false)
    val isCreatingGroup: StateFlow<Boolean> = _isCreatingGroup.asStateFlow()

    private val _createGroupError = MutableStateFlow<String?>(null)
    val createGroupError: StateFlow<String?> = _createGroupError.asStateFlow()

    fun clearProfileError() {
        _profileError.value = null
    }

    fun clearJoinState() {
        _joinState.value = JoinActionState.Idle
    }

    fun clearCreateGroupError() {
        _createGroupError.value = null
    }

    fun saveProfile(
        displayName: String,
        avatarData: String? = null,
        updateAvatar: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty()) {
            _profileError.value = AppErrorCodes.EMPTY_NAME
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileError.value = null
            val res = repository.saveUserProfile(trimmed, avatarData, updateAvatar)
            _isSavingProfile.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _profileError.value = err.message ?: AppErrorCodes.SAVE_FAILED
            }
        }
    }

    fun updateAvatarOnly(currentProfile: UserProfile, avatarData: String?) {
        saveProfile(
            displayName = currentProfile.displayName,
            avatarData = avatarData,
            updateAvatar = true
        )
    }

    fun lookupAndJoinGroup(rawCode: String, profile: UserProfile) {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            _joinState.value = JoinActionState.Error(AppErrorCodes.INVALID_GROUP_CODE)
            return
        }
        viewModelScope.launch {
            _joinState.value = JoinActionState.Loading
            val lookupRes = repository.lookupGroupByCode(code)
            lookupRes.onSuccess { group ->
                when {
                    group == null -> {
                        _joinState.value = JoinActionState.Error(AppErrorCodes.withArg(AppErrorCodes.GROUP_NOT_FOUND, code))
                    }
                    group.hasPassword -> {
                        val currentGroups = (groupsState.value as? UiState.Success)?.data.orEmpty()
                        if (currentGroups.any { it.groupCode == code }) {
                            _joinState.value = JoinActionState.Success(code)
                        } else {
                            _joinState.value = JoinActionState.RequirePassword(group)
                        }
                    }
                    else -> {
                        val joinRes = repository.joinGroup(code, null, profile)
                        joinRes.onSuccess {
                            _joinState.value = JoinActionState.Success(code)
                        }.onFailure { err ->
                            _joinState.value = JoinActionState.Error(err.message ?: AppErrorCodes.JOIN_GROUP_FAILED)
                        }
                    }
                }
            }.onFailure { err ->
                _joinState.value = JoinActionState.Error(err.message ?: AppErrorCodes.LOAD_GROUP_FAILED)
            }
        }
    }

    fun submitGroupPassword(group: Group, password: String, profile: UserProfile) {
        if (password.isBlank()) {
            _joinState.value = JoinActionState.Error(AppErrorCodes.EMPTY_PASSWORD)
            return
        }
        viewModelScope.launch {
            _joinState.value = JoinActionState.Loading
            val res = repository.joinGroup(group.groupCode, password, profile)
            res.onSuccess {
                _joinState.value = JoinActionState.Success(group.groupCode)
            }.onFailure { err ->
                _joinState.value = JoinActionState.Error(err.message ?: AppErrorCodes.WRONG_PASSWORD)
            }
        }
    }

    fun prepareNewGroupCode(forceReroll: Boolean = false) {
        if (!forceReroll && _generatedGroupCode.value.isNotBlank()) return
        viewModelScope.launch {
            _isGeneratingCode.value = true
            _createGroupError.value = null
            repository.generateUniqueGroupCode()
                .onSuccess { code -> _generatedGroupCode.value = code }
                .onFailure { err -> _createGroupError.value = err.message ?: AppErrorCodes.GENERATE_CODE_FAILED }
            _isGeneratingCode.value = false
        }
    }

    fun createGroup(
        name: String,
        groupCode: String,
        password: String,
        currency: CurrencyOption,
        avatarData: String? = null,
        profile: UserProfile,
        onCreated: (String) -> Unit
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            _createGroupError.value = AppErrorCodes.EMPTY_GROUP_NAME
            return
        }
        viewModelScope.launch {
            _isCreatingGroup.value = true
            _createGroupError.value = null
            val res = repository.createGroup(
                name = trimmedName,
                groupCode = groupCode,
                password = password.ifBlank { null },
                currency = currency,
                avatarData = avatarData,
                profile = profile
            )
            _isCreatingGroup.value = false
            res.onSuccess { createdCode ->
                _generatedGroupCode.value = ""
                onCreated(createdCode)
            }.onFailure { err ->
                _createGroupError.value = err.message ?: AppErrorCodes.CREATE_GROUP_FAILED
            }
        }
    }
}
