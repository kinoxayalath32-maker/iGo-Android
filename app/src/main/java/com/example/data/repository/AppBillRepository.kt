package com.example.data.repository

import com.example.data.model.AdminUsersPage
import com.example.data.model.AdminUsersStats
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.SettlementRequest
import com.example.data.model.UserProfile
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow

interface AppBillRepository {
    fun observeAppLanguage(): Flow<AppLanguage>
    suspend fun setAppLanguage(language: AppLanguage)
    fun isCurrentUserVerifiedAdmin(): Boolean

    fun observeUserProfile(userId: String): Flow<UserProfile>
    suspend fun touchUserActivity(userId: String)
    suspend fun fetchAdminUsersStats(): Result<AdminUsersStats>
    suspend fun fetchAdminUsersPage(pageSize: Int = 30, cursorToken: String? = null): Result<AdminUsersPage>
    suspend fun searchAdminUsers(query: String, limit: Int = 30): Result<List<UserProfile>>
    suspend fun saveUserProfile(
        displayName: String,
        avatarData: String?,
        updateAvatar: Boolean = false
    ): Result<UserProfile>

    fun observeUserGroups(userId: String): Flow<List<Group>>
    suspend fun generateUniqueGroupCode(): Result<String>
    suspend fun createGroup(
        name: String,
        groupCode: String,
        password: String?,
        currency: CurrencyOption,
        avatarData: String? = null,
        profile: UserProfile
    ): Result<String>

    suspend fun lookupGroupByCode(groupCode: String): Result<Group?>
    suspend fun joinGroup(
        groupCode: String,
        password: String?,
        profile: UserProfile
    ): Result<Unit>

    fun observeGroup(groupCode: String): Flow<Group?>
    fun observeGroupMembers(groupCode: String, currentUserId: String): Flow<List<GroupMember>>
    fun observeGroupExpenses(groupCode: String): Flow<List<Expense>>
    fun observeGroupSettlements(groupCode: String): Flow<List<SettlementRequest>>

    suspend fun addFriendMember(groupCode: String, friendName: String): Result<Unit>
    suspend fun removeMember(groupCode: String, userId: String): Result<Unit>
    suspend fun updateGroupDetails(
        groupCode: String,
        name: String,
        currency: CurrencyOption,
        avatarData: String? = null
    ): Result<Unit>

    suspend fun leaveGroup(groupCode: String, userId: String): Result<Unit>
    suspend fun deleteGroup(groupCode: String): Result<Unit>

    suspend fun addExpense(
        groupCode: String,
        description: String,
        amount: Double,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?,
        createdByUid: String
    ): Result<Unit>

    suspend fun deleteExpense(groupCode: String, expenseId: String): Result<Unit>

    suspend fun submitSettlement(
        groupCode: String,
        fromMember: GroupMember,
        toMember: GroupMember,
        amount: Double,
        receiptData: String?,
        note: String,
        autoApprove: Boolean
    ): Result<Unit>

    suspend fun respondToSettlementRequest(
        groupCode: String,
        requestId: String,
        approve: Boolean
    ): Result<Unit>
}
