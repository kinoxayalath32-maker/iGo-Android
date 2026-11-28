package com.example.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.GroupSummary
import com.example.data.model.SettlementRequest
import com.example.data.model.SplitCalculator
import com.example.data.remote.unwrapFirestoreException
import com.example.data.repository.AppBillRepository
import com.example.ui.components.UiState
import com.example.ui.i18n.AppErrorCodes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GroupDetailData(
    val group: Group,
    val members: List<GroupMember>,
    val expenses: List<Expense>,
    val pendingSettlements: List<SettlementRequest>,
    val approvedSettlements: List<SettlementRequest>,
    val summary: GroupSummary
)

class GroupViewModel(
    private val repository: AppBillRepository,
    private val groupCode: String,
    val currentUserId: String
) : ViewModel() {

    val uiState: StateFlow<UiState<GroupDetailData>> = combine(
        repository.observeGroup(groupCode),
        repository.observeGroupMembers(groupCode, currentUserId),
        repository.observeGroupExpenses(groupCode),
        repository.observeGroupSettlements(groupCode)
    ) { group, members, expenses, settlements ->
        if (group == null) {
            UiState.Error(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND)
        } else {
            val pending = settlements.filter { it.status == "PENDING" }
            val approved = settlements.filter { it.status == "APPROVED" }
            val summary = SplitCalculator.calculate(members, expenses, approved, group.currencyOption)
            UiState.Success(
                GroupDetailData(
                    group = group,
                    members = members,
                    expenses = expenses,
                    pendingSettlements = pending,
                    approvedSettlements = approved,
                    summary = summary
                )
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            val firestoreErr = error.unwrapFirestoreException()
            if (error is CancellationException && firestoreErr == null) throw error
            emit(UiState.Error(firestoreErr?.localizedMessage ?: error.message ?: AppErrorCodes.LOAD_GROUP_FAILED))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    fun clearError() {
        _actionError.value = null
    }

    fun addFriendMember(friendName: String, onSuccess: () -> Unit) {
        val trimmed = friendName.trim()
        if (trimmed.isEmpty()) {
            _actionError.value = AppErrorCodes.EMPTY_FRIEND_NAME
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.addFriendMember(groupCode, trimmed)
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.ADD_MEMBER_FAILED }
        }
    }

    fun removeMember(userId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.removeMember(groupCode, userId)
            _isMutating.value = false
            res.onFailure { err ->
                _actionError.value = err.message ?: AppErrorCodes.ACTION_FAILED
            }
        }
    }

    fun addExpense(
        description: String,
        amountText: String,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?,
        onSuccess: () -> Unit
    ) {
        val trimmedDesc = description.trim()
        val parsedAmount = amountText.replace(",", "").trim().toDoubleOrNull()
        when {
            trimmedDesc.isEmpty() -> {
                _actionError.value = AppErrorCodes.EMPTY_EXPENSE_DESC
                return
            }
            parsedAmount == null || parsedAmount <= 0.0 -> {
                _actionError.value = AppErrorCodes.INVALID_AMOUNT
                return
            }
            participantUids.isEmpty() -> {
                _actionError.value = AppErrorCodes.EMPTY_PARTICIPANTS
                return
            }
        }

        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.addExpense(
                groupCode = groupCode,
                description = trimmedDesc,
                amount = parsedAmount!!,
                payer = payer,
                participantUids = participantUids,
                receiptData = receiptData,
                createdByUid = currentUserId
            )
            _isMutating.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _actionError.value = err.message ?: AppErrorCodes.SAVE_EXPENSE_FAILED
            }
        }
    }

    fun deleteExpense(expenseId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.deleteExpense(groupCode, expenseId)
            _isMutating.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _actionError.value = err.message ?: AppErrorCodes.DELETE_EXPENSE_FAILED
            }
        }
    }

    fun updateGroupDetails(
        name: String,
        currency: CurrencyOption,
        avatarData: String? = null,
        onSuccess: () -> Unit
    ) {
        if (name.isBlank()) {
            _actionError.value = AppErrorCodes.EMPTY_GROUP_NAME
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.updateGroupDetails(groupCode, name, currency, avatarData)
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.UPDATE_GROUP_FAILED }
        }
    }

    fun leaveGroup(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.leaveGroup(groupCode, currentUserId)
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.LEAVE_GROUP_FAILED }
        }
    }

    fun deleteGroup(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.deleteGroup(groupCode)
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.DELETE_GROUP_FAILED }
        }
    }

    fun submitSettlement(
        fromMember: GroupMember,
        toMember: GroupMember,
        amountText: String,
        receiptData: String?,
        note: String,
        autoApprove: Boolean,
        onSuccess: () -> Unit
    ) {
        val parsedAmount = amountText.replace(",", "").trim().toDoubleOrNull()
        if (parsedAmount == null || parsedAmount <= 0.0) {
            _actionError.value = AppErrorCodes.INVALID_AMOUNT
            return
        }
        if (fromMember.userId == toMember.userId) {
            _actionError.value = AppErrorCodes.SAME_PAYER_RECEIVER
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.submitSettlement(
                groupCode = groupCode,
                fromMember = fromMember,
                toMember = toMember,
                amount = parsedAmount,
                receiptData = receiptData,
                note = note,
                autoApprove = autoApprove
            )
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.SAVE_SETTLEMENT_FAILED }
        }
    }

    fun respondToSettlement(requestId: String, approve: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionError.value = null
            val res = repository.respondToSettlementRequest(groupCode, requestId, approve)
            _isMutating.value = false
            res.onSuccess { onSuccess() }
                .onFailure { err -> _actionError.value = err.message ?: AppErrorCodes.ACTION_FAILED }
        }
    }
}
