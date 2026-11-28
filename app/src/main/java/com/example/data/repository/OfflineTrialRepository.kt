package com.example.data.repository

import android.content.Context
import com.example.data.local.DevicePreferences
import com.example.data.model.BillAllocation
import com.example.data.model.AdminUsersPage
import com.example.data.model.AdminUsersStats
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.MemberRemainderStat
import com.example.data.model.SettlementRequest
import com.example.data.model.SplitCalculator
import com.example.data.model.UserProfile
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.random.Random

private data class LocalGroupBundle(
    val group: Group,
    val members: List<GroupMember>,
    val expenses: List<Expense>,
    val settlements: List<SettlementRequest>,
    val remainderStats: Map<String, MemberRemainderStat>
)

private data class OfflineTrialSnapshot(
    val profile: UserProfile,
    val groups: Map<String, LocalGroupBundle>
)

class OfflineTrialRepository private constructor(
    private val context: Context,
    private val prefs: DevicePreferences
) : AppBillRepository {

    private val mutex = Mutex()
    private val storageFile = File(context.filesDir, "offline_trial_state.json")
    private val stateFlow = MutableStateFlow(loadInitialSnapshot())

    private fun randomGroupCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }

    override fun observeAppLanguage(): Flow<AppLanguage> = prefs.languageFlow

    override suspend fun setAppLanguage(language: AppLanguage) {
        prefs.setAppLanguage(language)
    }

    override fun isCurrentUserVerifiedAdmin(): Boolean = false

    override fun observeUserProfile(userId: String): Flow<UserProfile> =
        stateFlow.map { it.profile }

    override suspend fun touchUserActivity(userId: String) {
        mutex.withLock {
            val current = stateFlow.value
            val now = System.currentTimeMillis()
            val updated = current.copy(
                profile = current.profile.copy(lastActiveAt = now)
            )
            stateFlow.value = updated
            persistSnapshot(updated)
        }
    }

    override suspend fun fetchAdminUsersStats(): Result<AdminUsersStats> =
        Result.success(AdminUsersStats(totalUsers = 0L, activeLast24h = 0L))

    override suspend fun fetchAdminUsersPage(pageSize: Int, cursorToken: String?): Result<AdminUsersPage> =
        Result.success(AdminUsersPage(users = emptyList(), hasMore = false, nextCursorToken = null))

    override suspend fun searchAdminUsers(query: String, limit: Int): Result<List<UserProfile>> =
        Result.success(emptyList())

    override suspend fun saveUserProfile(
        displayName: String,
        avatarData: String?,
        updateAvatar: Boolean
    ): Result<UserProfile> {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty() || trimmed.length > 50) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_NAME))
        }
        return mutex.withLock {
            val now = System.currentTimeMillis()
            val current = stateFlow.value
            val cleanAvatar = avatarData?.takeIf { it.isNotBlank() }
            val finalAvatar = if (updateAvatar) cleanAvatar else current.profile.avatarData
            val updatedProfile = current.profile.copy(
                userId = OFFLINE_USER_ID,
                displayName = trimmed,
                shortId = OFFLINE_SHORT_ID,
                avatarData = finalAvatar,
                createdAt = if (current.profile.createdAt > 0L) current.profile.createdAt else now,
                lastActiveAt = now
            )

            val updatedGroups = current.groups.mapValues { (_, bundle) ->
                val updatedMembers = bundle.members.map { member ->
                    if (member.userId == OFFLINE_USER_ID) {
                        member.copy(displayName = trimmed, avatarData = finalAvatar, activeNow = true)
                    } else {
                        member
                    }
                }
                bundle.copy(members = updatedMembers)
            }

            val updated = OfflineTrialSnapshot(profile = updatedProfile, groups = updatedGroups)
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(updatedProfile)
        }
    }

    override fun observeUserGroups(userId: String): Flow<List<Group>> =
        stateFlow.map { snapshot ->
            snapshot.groups.values
                .map { it.group }
                .sortedByDescending { it.updatedAt }
        }

    override suspend fun generateUniqueGroupCode(): Result<String> {
        val existingCodes = stateFlow.value.groups.keys
        repeat(20) {
            val candidate = randomGroupCode()
            if (candidate !in existingCodes) {
                return Result.success(candidate)
            }
        }
        return Result.failure(IllegalStateException(AppErrorCodes.GENERATE_CODE_FAILED))
    }

    override suspend fun createGroup(
        name: String,
        groupCode: String,
        password: String?,
        currency: CurrencyOption,
        avatarData: String?,
        profile: UserProfile
    ): Result<String> {
        val trimmedName = name.trim()
        val cleanCode = groupCode.trim().uppercase()
        val cleanPassword = password?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAvatar = avatarData?.takeIf { it.isNotBlank() }
        if (trimmedName.isEmpty() || trimmedName.length > 60) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_GROUP_NAME))
        }
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.INVALID_GROUP_CODE))
        }

        return mutex.withLock {
            val current = stateFlow.value
            if (cleanCode in current.groups) {
                return@withLock Result.failure(IllegalStateException(AppErrorCodes.CODE_ALREADY_USED))
            }
            val now = System.currentTimeMillis()
            val ownerMember = GroupMember(
                userId = OFFLINE_USER_ID,
                displayName = profile.displayName.ifBlank { current.profile.displayName }.ifBlank { "You" },
                shortId = OFFLINE_SHORT_ID,
                avatarData = profile.avatarData ?: current.profile.avatarData,
                role = "OWNER",
                activeNow = true,
                joinedAt = now
            )
            val newGroup = Group(
                groupCode = cleanCode,
                name = trimmedName,
                currency = currency.code,
                hasPassword = cleanPassword != null,
                password = cleanPassword,
                avatarData = cleanAvatar,
                ownerId = OFFLINE_USER_ID,
                memberUids = listOf(OFFLINE_USER_ID),
                memberCount = 1L,
                createdAt = now,
                updatedAt = now
            )
            val updated = current.copy(
                groups = current.groups + (cleanCode to LocalGroupBundle(
                    group = newGroup,
                    members = listOf(ownerMember),
                    expenses = emptyList(),
                    settlements = emptyList(),
                    remainderStats = emptyMap()
                ))
            )
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(cleanCode)
        }
    }

    override suspend fun lookupGroupByCode(groupCode: String): Result<Group?> {
        val cleanCode = groupCode.trim().uppercase()
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.INVALID_GROUP_CODE))
        }
        val local = stateFlow.value.groups[cleanCode]?.group
        return if (local != null) {
            Result.success(local)
        } else {
            Result.failure(IllegalStateException(AppErrorCodes.OFFLINE_JOIN_NOT_SUPPORTED))
        }
    }

    override suspend fun joinGroup(
        groupCode: String,
        password: String?,
        profile: UserProfile
    ): Result<Unit> {
        val cleanCode = groupCode.trim().uppercase()
        val local = stateFlow.value.groups[cleanCode]?.group
            ?: return Result.failure(IllegalStateException(AppErrorCodes.OFFLINE_JOIN_NOT_SUPPORTED))
        if (local.hasPassword && local.password != null && local.password != password?.trim()) {
            return Result.failure(IllegalStateException(AppErrorCodes.WRONG_PASSWORD))
        }
        return Result.success(Unit)
    }

    override fun observeGroup(groupCode: String): Flow<Group?> =
        stateFlow.map { it.groups[groupCode]?.group }

    override fun observeGroupMembers(groupCode: String, currentUserId: String): Flow<List<GroupMember>> =
        stateFlow.map { it.groups[groupCode]?.members.orEmpty() }

    override fun observeGroupExpenses(groupCode: String): Flow<List<Expense>> =
        stateFlow.map { snapshot ->
            snapshot.groups[groupCode]?.expenses
                ?.sortedByDescending { it.createdAt }
                .orEmpty()
        }

    override fun observeGroupSettlements(groupCode: String): Flow<List<SettlementRequest>> =
        stateFlow.map { snapshot ->
            snapshot.groups[groupCode]?.settlements
                ?.sortedByDescending { it.createdAt }
                .orEmpty()
        }

    override suspend fun addFriendMember(groupCode: String, friendName: String): Result<Unit> {
        val trimmed = friendName.trim().take(50)
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_FRIEND_NAME))
        }
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            if (bundle.members.size >= 50) {
                return@withLock Result.failure(IllegalStateException(AppErrorCodes.ADD_MEMBER_FAILED))
            }
            val now = System.currentTimeMillis()
            val friendUid = "friend_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val friendShortId = "LOCAL-${friendUid.takeLast(4).uppercase()}"
            val newMember = GroupMember(
                userId = friendUid,
                displayName = trimmed,
                shortId = friendShortId,
                avatarData = null,
                role = "MEMBER",
                activeNow = true,
                joinedAt = now
            )
            val updatedMembers = bundle.members + newMember
            val updatedGroup = bundle.group.copy(
                memberUids = updatedMembers.map { it.userId },
                memberCount = updatedMembers.size.toLong(),
                updatedAt = now
            )
            val updated = current.copy(
                groups = current.groups + (groupCode to bundle.copy(group = updatedGroup, members = updatedMembers))
            )
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun removeMember(groupCode: String, userId: String): Result<Unit> {
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            if (userId == OFFLINE_USER_ID || userId == bundle.group.ownerId) {
                return@withLock Result.failure(IllegalStateException(AppErrorCodes.ACTION_FAILED))
            }
            val now = System.currentTimeMillis()
            val updatedMembers = bundle.members.filterNot { it.userId == userId }
            val updatedGroup = bundle.group.copy(
                memberUids = updatedMembers.map { it.userId },
                memberCount = updatedMembers.size.toLong(),
                updatedAt = now
            )
            val updated = current.copy(
                groups = current.groups + (groupCode to bundle.copy(group = updatedGroup, members = updatedMembers))
            )
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun updateGroupDetails(
        groupCode: String,
        name: String,
        currency: CurrencyOption,
        avatarData: String?
    ): Result<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.length > 60) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_GROUP_NAME))
        }
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            val now = System.currentTimeMillis()
            val updatedGroup = bundle.group.copy(
                name = trimmed,
                currency = currency.code,
                avatarData = avatarData?.takeIf { it.isNotBlank() },
                updatedAt = now
            )
            val updated = current.copy(
                groups = current.groups + (groupCode to bundle.copy(group = updatedGroup))
            )
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun leaveGroup(groupCode: String, userId: String): Result<Unit> =
        deleteGroup(groupCode)

    override suspend fun deleteGroup(groupCode: String): Result<Unit> {
        return mutex.withLock {
            val current = stateFlow.value
            val updated = current.copy(groups = current.groups - groupCode)
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun addExpense(
        groupCode: String,
        description: String,
        amount: Double,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?,
        createdByUid: String
    ): Result<Unit> {
        val trimmedDesc = description.trim()
        val distinctParticipants = participantUids.distinct().filter { it.isNotBlank() }
        if (trimmedDesc.isEmpty() || trimmedDesc.length > 120) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_EXPENSE_DESC))
        }
        if (amount <= 0.0 || amount > 1_000_000_000_000.0) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.INVALID_AMOUNT))
        }
        if (distinctParticipants.isEmpty()) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.EMPTY_PARTICIPANTS))
        }

        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            val now = System.currentTimeMillis()
            val currency = bundle.group.currencyOption
            val splitResult = SplitCalculator.allocateBill(
                amount = amount,
                currency = currency,
                participantUids = distinctParticipants,
                existingStats = bundle.remainderStats,
                calculatedAt = now
            )
            val expense = Expense(
                id = "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                groupId = groupCode,
                description = trimmedDesc,
                amount = currency.toMajorAmount(splitResult.totalMinorUnits),
                paidByUid = payer.userId,
                paidByName = payer.displayName.ifBlank { "Member" },
                paidByAvatarData = payer.avatarData?.takeIf { it.isNotBlank() },
                participantUids = distinctParticipants,
                allocations = splitResult.allocations,
                receiptData = receiptData?.takeIf { it.isNotBlank() },
                createdByUid = OFFLINE_USER_ID,
                createdAt = now,
                updatedAt = now
            )
            val mergedStats = bundle.remainderStats.toMutableMap().apply {
                putAll(splitResult.updatedStats)
            }
            val updatedBundle = bundle.copy(
                group = bundle.group.copy(updatedAt = now),
                expenses = listOf(expense) + bundle.expenses,
                remainderStats = mergedStats
            )
            val updated = current.copy(groups = current.groups + (groupCode to updatedBundle))
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun deleteExpense(groupCode: String, expenseId: String): Result<Unit> {
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            val now = System.currentTimeMillis()
            val remainingExpenses = bundle.expenses.filterNot { it.id == expenseId }

            val statsByUser = mutableMapOf<String, MemberRemainderStat>()
            for (exp in remainingExpenses) {
                if (exp.allocations.none { it.remainderUnits > 0 }) continue
                exp.allocations.forEachIndexed { idx, alloc ->
                    val prev = statsByUser[alloc.userId]
                    val opp = (prev?.opportunityCount ?: 0L) + 1L
                    val rec = (prev?.receivedUnits ?: 0L) + alloc.remainderUnits.toLong()
                    val lastRec = if (alloc.remainderUnits > 0) {
                        maxOf(prev?.lastReceivedAt ?: 0L, exp.createdAt)
                    } else {
                        prev?.lastReceivedAt ?: 0L
                    }
                    statsByUser[alloc.userId] = MemberRemainderStat(
                        userId = alloc.userId,
                        opportunityCount = opp,
                        receivedUnits = rec,
                        lastReceivedAt = lastRec,
                        rotationOrder = prev?.rotationOrder ?: idx
                    )
                }
            }

            val updatedBundle = bundle.copy(
                group = bundle.group.copy(updatedAt = now),
                expenses = remainingExpenses,
                remainderStats = statsByUser
            )
            val updated = current.copy(groups = current.groups + (groupCode to updatedBundle))
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun submitSettlement(
        groupCode: String,
        fromMember: GroupMember,
        toMember: GroupMember,
        amount: Double,
        receiptData: String?,
        note: String,
        autoApprove: Boolean
    ): Result<Unit> {
        if (fromMember.userId == toMember.userId) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.SAME_PAYER_RECEIVER))
        }
        if (amount <= 0.0 || amount > 1_000_000_000_000.0) {
            return Result.failure(IllegalArgumentException(AppErrorCodes.INVALID_AMOUNT))
        }
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            val now = System.currentTimeMillis()
            val settlement = SettlementRequest(
                id = "settle_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                groupId = groupCode,
                fromUid = fromMember.userId,
                fromName = fromMember.displayName.ifBlank { "Member" },
                fromAvatarData = fromMember.avatarData?.takeIf { it.isNotBlank() },
                toUid = toMember.userId,
                toName = toMember.displayName.ifBlank { "Member" },
                toAvatarData = toMember.avatarData?.takeIf { it.isNotBlank() },
                amount = amount,
                receiptData = receiptData?.takeIf { it.isNotBlank() },
                note = note.trim().take(200),
                status = if (autoApprove) "APPROVED" else "PENDING",
                createdAt = now,
                updatedAt = now
            )
            val updatedBundle = bundle.copy(
                group = bundle.group.copy(updatedAt = now),
                settlements = listOf(settlement) + bundle.settlements
            )
            val updated = current.copy(groups = current.groups + (groupCode to updatedBundle))
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    override suspend fun respondToSettlementRequest(
        groupCode: String,
        requestId: String,
        approve: Boolean
    ): Result<Unit> {
        return mutex.withLock {
            val current = stateFlow.value
            val bundle = current.groups[groupCode]
                ?: return@withLock Result.failure(IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND))
            val now = System.currentTimeMillis()
            val updatedSettlements = bundle.settlements.map { item ->
                if (item.id == requestId) {
                    item.copy(status = if (approve) "APPROVED" else "REJECTED", updatedAt = now)
                } else {
                    item
                }
            }
            val updatedBundle = bundle.copy(
                group = bundle.group.copy(updatedAt = now),
                settlements = updatedSettlements
            )
            val updated = current.copy(groups = current.groups + (groupCode to updatedBundle))
            stateFlow.value = updated
            persistSnapshot(updated)
            Result.success(Unit)
        }
    }

    private fun defaultSnapshot(): OfflineTrialSnapshot = OfflineTrialSnapshot(
        profile = UserProfile(
            userId = OFFLINE_USER_ID,
            displayName = "",
            shortId = OFFLINE_SHORT_ID,
            avatarData = null,
            createdAt = 0L,
            lastActiveAt = 0L
        ),
        groups = emptyMap()
    )

    private fun loadInitialSnapshot(): OfflineTrialSnapshot {
        return try {
            if (!storageFile.exists()) return defaultSnapshot()
            val raw = storageFile.readText()
            if (raw.isBlank()) return defaultSnapshot()
            val root = JSONObject(raw)
            val profileJson = root.optJSONObject("profile")
            val profile = if (profileJson != null) {
                UserProfile(
                    userId = OFFLINE_USER_ID,
                    displayName = profileJson.optString("displayName", ""),
                    shortId = OFFLINE_SHORT_ID,
                    avatarData = profileJson.optString("avatarData", "").takeIf { it.isNotBlank() },
                    createdAt = profileJson.optLong("createdAt", 0L),
                    lastActiveAt = profileJson.optLong("lastActiveAt", 0L)
                )
            } else {
                defaultSnapshot().profile
            }

            val groupsArr = root.optJSONArray("groups") ?: JSONArray()
            val groupsMap = linkedMapOf<String, LocalGroupBundle>()
            for (i in 0 until groupsArr.length()) {
                val gObj = groupsArr.optJSONObject(i) ?: continue
                val code = gObj.optString("groupCode", "").trim().uppercase()
                if (code.isBlank()) continue

                val membersArr = gObj.optJSONArray("members") ?: JSONArray()
                val members = buildList {
                    for (m in 0 until membersArr.length()) {
                        val mObj = membersArr.optJSONObject(m) ?: continue
                        add(
                            GroupMember(
                                userId = mObj.optString("userId", ""),
                                displayName = mObj.optString("displayName", "Member"),
                                shortId = mObj.optString("shortId", ""),
                                avatarData = mObj.optString("avatarData", "").takeIf { it.isNotBlank() },
                                role = mObj.optString("role", "MEMBER"),
                                activeNow = mObj.optBoolean("activeNow", true),
                                joinedAt = mObj.optLong("joinedAt", 0L)
                            )
                        )
                    }
                }

                val expensesArr = gObj.optJSONArray("expenses") ?: JSONArray()
                val expenses = buildList {
                    for (e in 0 until expensesArr.length()) {
                        val eObj = expensesArr.optJSONObject(e) ?: continue
                        val pArr = eObj.optJSONArray("participantUids") ?: JSONArray()
                        val participantUids = buildList {
                            for (p in 0 until pArr.length()) {
                                pArr.optString(p, "").takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                        val aArr = eObj.optJSONArray("allocations") ?: JSONArray()
                        val allocations = buildList {
                            for (a in 0 until aArr.length()) {
                                val aObj = aArr.optJSONObject(a) ?: continue
                                add(
                                    BillAllocation(
                                        userId = aObj.optString("userId", ""),
                                        allocatedMinorUnits = aObj.optLong("allocatedMinorUnits", 0L),
                                        allocatedAmount = aObj.optDouble("allocatedAmount", 0.0),
                                        remainderUnits = aObj.optInt("remainderUnits", 0)
                                    )
                                )
                            }
                        }
                        add(
                            Expense(
                                id = eObj.optString("id", ""),
                                groupId = code,
                                description = eObj.optString("description", ""),
                                amount = eObj.optDouble("amount", 0.0),
                                paidByUid = eObj.optString("paidByUid", ""),
                                paidByName = eObj.optString("paidByName", ""),
                                paidByAvatarData = eObj.optString("paidByAvatarData", "").takeIf { it.isNotBlank() },
                                participantUids = participantUids,
                                allocations = allocations,
                                receiptData = eObj.optString("receiptData", "").takeIf { it.isNotBlank() },
                                createdByUid = eObj.optString("createdByUid", OFFLINE_USER_ID),
                                createdAt = eObj.optLong("createdAt", 0L),
                                updatedAt = eObj.optLong("updatedAt", 0L)
                            )
                        )
                    }
                }

                val settleArr = gObj.optJSONArray("settlements") ?: JSONArray()
                val settlements = buildList {
                    for (s in 0 until settleArr.length()) {
                        val sObj = settleArr.optJSONObject(s) ?: continue
                        add(
                            SettlementRequest(
                                id = sObj.optString("id", ""),
                                groupId = code,
                                fromUid = sObj.optString("fromUid", ""),
                                fromName = sObj.optString("fromName", ""),
                                fromAvatarData = sObj.optString("fromAvatarData", "").takeIf { it.isNotBlank() },
                                toUid = sObj.optString("toUid", ""),
                                toName = sObj.optString("toName", ""),
                                toAvatarData = sObj.optString("toAvatarData", "").takeIf { it.isNotBlank() },
                                amount = sObj.optDouble("amount", 0.0),
                                receiptData = sObj.optString("receiptData", "").takeIf { it.isNotBlank() },
                                note = sObj.optString("note", ""),
                                status = sObj.optString("status", "APPROVED"),
                                createdAt = sObj.optLong("createdAt", 0L),
                                updatedAt = sObj.optLong("updatedAt", 0L)
                            )
                        )
                    }
                }

                val statsArr = gObj.optJSONArray("remainderStats") ?: JSONArray()
                val statsMap = mutableMapOf<String, MemberRemainderStat>()
                for (st in 0 until statsArr.length()) {
                    val stObj = statsArr.optJSONObject(st) ?: continue
                    val uId = stObj.optString("userId", "")
                    if (uId.isNotBlank()) {
                        statsMap[uId] = MemberRemainderStat(
                            userId = uId,
                            opportunityCount = stObj.optLong("opportunityCount", 0L),
                            receivedUnits = stObj.optLong("receivedUnits", 0L),
                            lastReceivedAt = stObj.optLong("lastReceivedAt", 0L),
                            rotationOrder = stObj.optInt("rotationOrder", 0)
                        )
                    }
                }

                val group = Group(
                    groupCode = code,
                    name = gObj.optString("name", ""),
                    currency = gObj.optString("currency", CurrencyOption.LAK.code),
                    hasPassword = gObj.optBoolean("hasPassword", false),
                    password = gObj.optString("password", "").takeIf { it.isNotBlank() },
                    avatarData = gObj.optString("avatarData", "").takeIf { it.isNotBlank() },
                    ownerId = gObj.optString("ownerId", OFFLINE_USER_ID),
                    memberUids = members.map { it.userId },
                    memberCount = members.size.toLong(),
                    createdAt = gObj.optLong("createdAt", 0L),
                    updatedAt = gObj.optLong("updatedAt", 0L)
                )
                groupsMap[code] = LocalGroupBundle(
                    group = group,
                    members = members,
                    expenses = expenses,
                    settlements = settlements,
                    remainderStats = statsMap
                )
            }
            OfflineTrialSnapshot(profile = profile, groups = groupsMap)
        } catch (_: Exception) {
            defaultSnapshot()
        }
    }

    private suspend fun persistSnapshot(snapshot: OfflineTrialSnapshot) {
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject()
                val pJson = JSONObject().apply {
                    put("userId", snapshot.profile.userId)
                    put("displayName", snapshot.profile.displayName)
                    put("shortId", snapshot.profile.shortId)
                    snapshot.profile.avatarData?.let { put("avatarData", it) }
                    put("createdAt", snapshot.profile.createdAt)
                    put("lastActiveAt", snapshot.profile.lastActiveAt)
                }
                root.put("profile", pJson)

                val groupsArr = JSONArray()
                snapshot.groups.values.forEach { bundle ->
                    val gObj = JSONObject().apply {
                        put("groupCode", bundle.group.groupCode)
                        put("name", bundle.group.name)
                        put("currency", bundle.group.currency)
                        put("hasPassword", bundle.group.hasPassword)
                        bundle.group.password?.let { put("password", it) }
                        bundle.group.avatarData?.let { put("avatarData", it) }
                        put("ownerId", bundle.group.ownerId)
                        put("createdAt", bundle.group.createdAt)
                        put("updatedAt", bundle.group.updatedAt)
                    }

                    val mArr = JSONArray()
                    bundle.members.forEach { member ->
                        mArr.put(
                            JSONObject().apply {
                                put("userId", member.userId)
                                put("displayName", member.displayName)
                                put("shortId", member.shortId)
                                member.avatarData?.let { put("avatarData", it) }
                                put("role", member.role)
                                put("activeNow", member.activeNow)
                                put("joinedAt", member.joinedAt)
                            }
                        )
                    }
                    gObj.put("members", mArr)

                    val eArr = JSONArray()
                    bundle.expenses.forEach { exp ->
                        val pArr = JSONArray().apply { exp.participantUids.forEach(::put) }
                        val aArr = JSONArray().apply {
                            exp.allocations.forEach { alloc ->
                                put(
                                    JSONObject().apply {
                                        put("userId", alloc.userId)
                                        put("allocatedMinorUnits", alloc.allocatedMinorUnits)
                                        put("allocatedAmount", alloc.allocatedAmount)
                                        put("remainderUnits", alloc.remainderUnits)
                                    }
                                )
                            }
                        }
                        eArr.put(
                            JSONObject().apply {
                                put("id", exp.id)
                                put("description", exp.description)
                                put("amount", exp.amount)
                                put("paidByUid", exp.paidByUid)
                                put("paidByName", exp.paidByName)
                                exp.paidByAvatarData?.let { put("paidByAvatarData", it) }
                                put("participantUids", pArr)
                                put("allocations", aArr)
                                exp.receiptData?.let { put("receiptData", it) }
                                put("createdByUid", exp.createdByUid)
                                put("createdAt", exp.createdAt)
                                put("updatedAt", exp.updatedAt)
                            }
                        )
                    }
                    gObj.put("expenses", eArr)

                    val sArr = JSONArray()
                    bundle.settlements.forEach { st ->
                        sArr.put(
                            JSONObject().apply {
                                put("id", st.id)
                                put("fromUid", st.fromUid)
                                put("fromName", st.fromName)
                                st.fromAvatarData?.let { put("fromAvatarData", it) }
                                put("toUid", st.toUid)
                                put("toName", st.toName)
                                st.toAvatarData?.let { put("toAvatarData", it) }
                                put("amount", st.amount)
                                st.receiptData?.let { put("receiptData", it) }
                                put("note", st.note)
                                put("status", st.status)
                                put("createdAt", st.createdAt)
                                put("updatedAt", st.updatedAt)
                            }
                        )
                    }
                    gObj.put("settlements", sArr)

                    val stArr = JSONArray()
                    bundle.remainderStats.values.forEach { stat ->
                        stArr.put(
                            JSONObject().apply {
                                put("userId", stat.userId)
                                put("opportunityCount", stat.opportunityCount)
                                put("receivedUnits", stat.receivedUnits)
                                put("lastReceivedAt", stat.lastReceivedAt)
                                put("rotationOrder", stat.rotationOrder)
                            }
                        )
                    }
                    gObj.put("remainderStats", stArr)

                    groupsArr.put(gObj)
                }
                root.put("groups", groupsArr)

                storageFile.parentFile?.mkdirs()
                storageFile.writeText(root.toString())
            } catch (_: Exception) {
                // Keep in-memory state responsive if disk write encounters transient I/O issue
            }
        }
    }

    companion object {
        const val OFFLINE_USER_ID = "offline_guest"
        const val OFFLINE_SHORT_ID = "IGO-LOCAL"

        @Volatile
        private var instance: OfflineTrialRepository? = null

        fun getInstance(context: Context): OfflineTrialRepository {
            return instance ?: synchronized(this) {
                instance ?: OfflineTrialRepository(
                    context = context.applicationContext,
                    prefs = DevicePreferences(context.applicationContext)
                ).also { instance = it }
            }
        }
    }
}
