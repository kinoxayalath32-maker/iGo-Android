package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
import com.example.data.model.formatCount
import com.example.data.remote.FirebaseConfig
import com.example.data.repository.AppBillRepository
import com.example.data.repository.OfflineTrialRepository
import com.example.ui.home.HomeViewModel
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("I GO", appName)
        assertEquals("kinoxayalath32@gmail.com", FirebaseConfig.ADMIN_EMAIL)
        assertFalse(FirebaseConfig.isVerifiedAdmin(null))

        val gameHtml = context.assets.open("igo_play_together.html").bufferedReader().use { it.readText() }
        assertTrue(gameHtml.contains("<title>iGo Play Together</title>"))
        assertTrue(gameHtml.contains("handleAndroidBack"))
        assertTrue(gameHtml.contains("AndroidGameBridge"))
    }

    @Test
    fun `split calculator rotates remainder fairly and preserves frozen allocations`() {
        val memberA = GroupMember(userId = "u_a", displayName = "Alice", shortId = "IGO-AAAAAA", role = "OWNER")
        val memberB = GroupMember(userId = "u_b", displayName = "Bob", shortId = "IGO-BBBBBB", role = "MEMBER")
        val memberC = GroupMember(userId = "u_c", displayName = "Charlie", shortId = "IGO-CCCCCC", role = "MEMBER")
        val memberD = GroupMember(userId = "u_d", displayName = "Dan", shortId = "IGO-DDDDDD", role = "MEMBER")

        // Bill 1: 100.00 THB split among A, B, C -> 33.34 + 33.33 + 33.33
        val bill1Split = SplitCalculator.allocateBill(
            amount = 100.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("u_a", "u_b", "u_c"),
            existingStats = emptyMap(),
            calculatedAt = 1000L
        )
        assertEquals(10000L, bill1Split.totalMinorUnits)
        assertEquals(10000L, bill1Split.allocations.sumOf { it.allocatedMinorUnits })
        val firstWinner = bill1Split.allocations.first { it.remainderUnits == 1 }.userId

        // Exact split bill: 90.00 THB among A, B, C -> does not change remainder stats
        val exactSplit = SplitCalculator.allocateBill(
            amount = 90.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("u_a", "u_b", "u_c"),
            existingStats = bill1Split.updatedStats,
            calculatedAt = 2000L
        )
        assertEquals(0, exactSplit.remainderUnits)
        assertTrue(exactSplit.updatedStats.isEmpty())

        // Bill 2: 100.00 THB split among A, B, C -> winner rotates to a different member
        val bill2Split = SplitCalculator.allocateBill(
            amount = 100.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("u_a", "u_b", "u_c"),
            existingStats = bill1Split.updatedStats,
            calculatedAt = 3000L
        )
        val secondWinner = bill2Split.allocations.first { it.remainderUnits == 1 }.userId
        assertTrue(firstWinner != secondWinner)

        // Frozen allocations + Dan added afterward -> Dan owes 0, summary tiers Creditors -> Debtors -> Zero
        val expense1 = Expense(
            id = "e1",
            groupId = "IGO123",
            description = "Coffee",
            amount = 100.0,
            paidByUid = "u_a",
            paidByName = "Alice",
            participantUids = listOf("u_a", "u_b", "u_c"),
            allocations = bill1Split.allocations,
            createdByUid = "u_a",
            createdAt = 1000L
        )
        val summary = SplitCalculator.calculate(
            members = listOf(memberA, memberB, memberC, memberD),
            expenses = listOf(expense1),
            currency = CurrencyOption.THB
        )
        val dBalance = summary.memberBalances.first { it.member.userId == "u_d" }
        assertEquals(0.0, dBalance.totalShare, 0.001)
        assertEquals(0.0, dBalance.netBalance, 0.001)
        // Balance sorting: Creditor (Alice) first, Debtors (Bob, Charlie) middle, Debt-free (Dan) at bottom
        assertEquals("u_a", summary.memberBalances.first().member.userId)
        assertEquals("u_d", summary.memberBalances.last().member.userId)
    }

    @Test
    fun `offline trial repository supports local profile, group, friend, and bill split`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OfflineTrialRepository.getInstance(context)

        val profileRes = repo.saveUserProfile("Somchai", null, updateAvatar = false)
        assertTrue(profileRes.isSuccess)
        val profile = profileRes.getOrThrow()

        val codeRes = repo.generateUniqueGroupCode()
        assertTrue(codeRes.isSuccess)
        val code = codeRes.getOrThrow()

        val createRes = repo.createGroup(
            name = "Offline Trip",
            groupCode = code,
            password = null,
            currency = CurrencyOption.THB,
            avatarData = null,
            profile = profile
        )
        assertTrue(createRes.isSuccess)

        val addFriendRes = repo.addFriendMember(code, "Nong")
        assertTrue(addFriendRes.isSuccess)

        val members = repo.observeGroupMembers(code, profile.userId).first()
        assertEquals(2, members.size)

        val payer = members.first { it.userId == profile.userId }
        val expenseRes = repo.addExpense(
            groupCode = code,
            description = "Lunch",
            amount = 100.0,
            payer = payer,
            participantUids = members.map { it.userId },
            receiptData = null,
            createdByUid = profile.userId
        )
        assertTrue(expenseRes.isSuccess)

        val expenses = repo.observeGroupExpenses(code).first()
        assertEquals(1, expenses.size)
        assertEquals(100.0, expenses.first().amount, 0.001)

        val remoteLookup = repo.lookupGroupByCode("ZZZZ99")
        assertTrue(remoteLookup.isFailure)
        assertEquals(AppErrorCodes.OFFLINE_JOIN_NOT_SUPPORTED, remoteLookup.exceptionOrNull()?.message)
    }

    @Test
    fun `settlement updates creditor +10 to +20 when sending 10 to zero-balance member, who becomes -10`() {
        val alice = GroupMember(userId = "u_a", displayName = "Alice", shortId = "IGO-AAAAAA", role = "OWNER")
        val bob = GroupMember(userId = "u_b", displayName = "Bob", shortId = "IGO-BBBBBB", role = "MEMBER")
        val charlie = GroupMember(userId = "u_c", displayName = "Charlie", shortId = "IGO-CCCCCC", role = "MEMBER")

        // Alice pays 20 split between Alice & Charlie -> Alice +10, Bob 0, Charlie -10
        val bill = SplitCalculator.allocateBill(
            amount = 20.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("u_a", "u_c"),
            calculatedAt = 1000L
        )
        val expense = Expense(
            id = "e1",
            groupId = "IGO123",
            description = "Snack",
            amount = 20.0,
            paidByUid = "u_a",
            paidByName = "Alice",
            participantUids = listOf("u_a", "u_c"),
            allocations = bill.allocations,
            createdByUid = "u_a",
            createdAt = 1000L
        )

        val transferAtoB = SettlementRequest(
            id = "s1",
            groupId = "IGO123",
            fromUid = "u_a",
            fromName = "Alice",
            toUid = "u_b",
            toName = "Bob",
            amount = 10.0,
            status = "APPROVED"
        )

        val afterAtoB = SplitCalculator.calculate(
            members = listOf(alice, bob, charlie),
            expenses = listOf(expense),
            approvedSettlements = listOf(transferAtoB),
            currency = CurrencyOption.THB
        )
        assertEquals(20.0, afterAtoB.memberBalances.first { it.member.userId == "u_a" }.netBalance, 0.001)
        assertEquals(-10.0, afterAtoB.memberBalances.first { it.member.userId == "u_b" }.netBalance, 0.001)
        assertEquals(-10.0, afterAtoB.memberBalances.first { it.member.userId == "u_c" }.netBalance, 0.001)

        // Charlie (-10) pays 10 to Alice (+20) -> Charlie becomes 0, Alice becomes +10
        val transferCtoA = SettlementRequest(
            id = "s2",
            groupId = "IGO123",
            fromUid = "u_c",
            fromName = "Charlie",
            toUid = "u_a",
            toName = "Alice",
            amount = 10.0,
            status = "APPROVED"
        )
        val afterCtoA = SplitCalculator.calculate(
            members = listOf(alice, bob, charlie),
            expenses = listOf(expense),
            approvedSettlements = listOf(transferAtoB, transferCtoA),
            currency = CurrencyOption.THB
        )
        assertEquals(10.0, afterCtoA.memberBalances.first { it.member.userId == "u_a" }.netBalance, 0.001)
        assertEquals(-10.0, afterCtoA.memberBalances.first { it.member.userId == "u_b" }.netBalance, 0.001)
        assertEquals(0.0, afterCtoA.memberBalances.first { it.member.userId == "u_c" }.netBalance, 0.001)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `homeViewModel handles 100k registered users via aggregate count, 30-item pagination, and search`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val totalSimulatedUsers = 100_000
            val repo = Fake100kAdminRepository(totalSimulatedUsers)
            val vm = HomeViewModel(repo, "admin_uid")

            advanceUntilIdle()

            // On startup, only aggregate stats load (0 full user documents pulled into RAM)
            val initialState = vm.adminPanelState.value
            assertTrue(initialState.statsLoaded)
            assertEquals(100_000L, initialState.stats.totalUsers)
            assertEquals(24_500L, initialState.stats.activeLast24h)
            assertEquals("100,000", formatCount(initialState.stats.totalUsers))
            assertTrue(initialState.users.isEmpty())
            assertEquals(0, repo.pageFetches)

            // Opening sheet fetches strictly 1 page (30 items)
            vm.openAdminUsersSheet()
            advanceUntilIdle()
            val afterOpen = vm.adminPanelState.value
            assertEquals(30, afterOpen.users.size)
            assertTrue(afterOpen.hasMore)
            assertEquals(1, repo.pageFetches)

            // Load more fetches next 30 items cleanly with no duplicates
            vm.loadMoreAdminUsers()
            advanceUntilIdle()
            val afterLoadMore = vm.adminPanelState.value
            assertEquals(60, afterLoadMore.users.size)
            assertEquals(60, afterLoadMore.users.map { it.userId }.distinct().size)
            assertTrue(afterLoadMore.hasMore)
            assertEquals(2, repo.pageFetches)

            // Searching for user #99,999 out of 100,000 locates them without loading all 100k docs
            vm.updateAdminSearchQuery("IGO-099999")
            advanceTimeBy(350L)
            advanceUntilIdle()
            val afterSearch = vm.adminPanelState.value
            assertEquals(1, afterSearch.users.size)
            assertEquals("IGO-099999", afterSearch.users.first().shortId)
            assertFalse(afterSearch.hasMore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `split calculator sustains 100k member balance calculations and heavy single group with zero drift`() {
        val startNs = System.nanoTime()

        // 1) Simulate 2,000 active groups x 50 members = 100,000 member balance computations
        val groupSize = 50
        val numGroups = 2_000
        val templateMembers = (0 until groupSize).map { idx ->
            GroupMember(
                userId = "u_$idx",
                displayName = "Member $idx",
                shortId = "IGO-%06d".format(idx),
                role = if (idx == 0) "OWNER" else "MEMBER",
                joinedAt = idx.toLong()
            )
        }
        val participantUids = templateMembers.map { it.userId }
        val split = SplitCalculator.allocateBill(
            amount = 1_234.57,
            currency = CurrencyOption.THB,
            participantUids = participantUids,
            calculatedAt = 1_000_000L
        )
        val templateExpense = Expense(
            id = "e_1",
            groupId = "GRP001",
            description = "Group Dinner",
            amount = 1_234.57,
            paidByUid = "u_0",
            paidByName = "Member 0",
            participantUids = participantUids,
            allocations = split.allocations,
            createdByUid = "u_0",
            createdAt = 1_000_000L
        )
        val templateSettlement = SettlementRequest(
            id = "s_1",
            groupId = "GRP001",
            fromUid = "u_1",
            fromName = "Member 1",
            toUid = "u_0",
            toName = "Member 0",
            amount = 24.69,
            status = "APPROVED"
        )

        var totalMembersProcessed = 0
        repeat(numGroups) {
            val summary = SplitCalculator.calculate(
                members = templateMembers,
                expenses = listOf(templateExpense),
                approvedSettlements = listOf(templateSettlement),
                currency = CurrencyOption.THB
            )
            totalMembersProcessed += summary.memberBalances.size
            val netSum = summary.memberBalances.sumOf { it.netBalance }
            assertTrue("Net balance conservation violated: $netSum", abs(netSum) < 0.01)
        }
        assertEquals(100_000, totalMembersProcessed)

        // 2) Stress-test a single heavy 50-member group with 1,000 bills + 500 settlements
        val heavyExpenses = (0 until 1_000).map { i ->
            templateExpense.copy(id = "exp_$i", paidByUid = "u_${i % groupSize}")
        }
        val heavySettlements = (0 until 500).map { i ->
            templateSettlement.copy(id = "set_$i", fromUid = "u_${(i + 1) % groupSize}", toUid = "u_0")
        }
        val heavySummary = SplitCalculator.calculate(
            members = templateMembers,
            expenses = heavyExpenses,
            approvedSettlements = heavySettlements,
            currency = CurrencyOption.THB
        )
        assertEquals(50, heavySummary.memberBalances.size)
        assertTrue(abs(heavySummary.memberBalances.sumOf { it.netBalance }) < 0.05)

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue("100k calculation stress test took too long: ${elapsedMs}ms", elapsedMs < 15_000L)
    }

    private class Fake100kAdminRepository(private val totalUsers: Int) : AppBillRepository {
        var pageFetches = 0

        private fun syntheticUser(index: Int): UserProfile {
            val padded = "%06d".format(index)
            return UserProfile(
                userId = "uid_$padded",
                displayName = "User $padded",
                shortId = "IGO-$padded",
                createdAt = 1_700_000_000_000L + index,
                lastActiveAt = 1_700_100_000_000L - index
            )
        }

        override fun observeAppLanguage(): Flow<AppLanguage> = flowOf(AppLanguage.TH)
        override suspend fun setAppLanguage(language: AppLanguage) {}
        override fun isCurrentUserVerifiedAdmin(): Boolean = true
        override fun observeUserProfile(userId: String): Flow<UserProfile> = flowOf(syntheticUser(0))
        override suspend fun touchUserActivity(userId: String) {}

        override suspend fun fetchAdminUsersStats(): Result<AdminUsersStats> =
            Result.success(AdminUsersStats(totalUsers = totalUsers.toLong(), activeLast24h = 24_500L))

        override suspend fun fetchAdminUsersPage(pageSize: Int, cursorToken: String?): Result<AdminUsersPage> {
            pageFetches++
            val startIndex = cursorToken?.toIntOrNull() ?: 0
            val endIndex = minOf(startIndex + pageSize, totalUsers)
            val list = (startIndex until endIndex).map { syntheticUser(it) }
            val hasMore = endIndex < totalUsers
            return Result.success(
                AdminUsersPage(
                    users = list,
                    hasMore = hasMore,
                    nextCursorToken = if (hasMore) endIndex.toString() else null
                )
            )
        }

        override suspend fun searchAdminUsers(query: String, limit: Int): Result<List<UserProfile>> {
            val q = query.trim().uppercase()
            val matches = if (q.startsWith("IGO-")) {
                val idx = q.removePrefix("IGO-").toIntOrNull()
                if (idx != null && idx in 0 until totalUsers) listOf(syntheticUser(idx)) else emptyList()
            } else {
                emptyList()
            }
            return Result.success(matches.take(limit))
        }

        override suspend fun saveUserProfile(displayName: String, avatarData: String?, updateAvatar: Boolean) =
            Result.success(syntheticUser(0))
        override fun observeUserGroups(userId: String): Flow<List<Group>> = flowOf(emptyList())
        override suspend fun generateUniqueGroupCode() = Result.success("ABC123")
        override suspend fun createGroup(name: String, groupCode: String, password: String?, currency: CurrencyOption, avatarData: String?, profile: UserProfile) =
            Result.success(groupCode)
        override suspend fun lookupGroupByCode(groupCode: String) = Result.success<Group?>(null)
        override suspend fun joinGroup(groupCode: String, password: String?, profile: UserProfile) = Result.success(Unit)
        override fun observeGroup(groupCode: String): Flow<Group?> = flowOf(null)
        override fun observeGroupMembers(groupCode: String, currentUserId: String) = flowOf(emptyList<GroupMember>())
        override fun observeGroupExpenses(groupCode: String) = flowOf(emptyList<Expense>())
        override fun observeGroupSettlements(groupCode: String) = flowOf(emptyList<SettlementRequest>())
        override suspend fun addFriendMember(groupCode: String, friendName: String) = Result.success(Unit)
        override suspend fun removeMember(groupCode: String, userId: String) = Result.success(Unit)
        override suspend fun updateGroupDetails(groupCode: String, name: String, currency: CurrencyOption, avatarData: String?) = Result.success(Unit)
        override suspend fun leaveGroup(groupCode: String, userId: String) = Result.success(Unit)
        override suspend fun deleteGroup(groupCode: String) = Result.success(Unit)
        override suspend fun addExpense(groupCode: String, description: String, amount: Double, payer: GroupMember, participantUids: List<String>, receiptData: String?, createdByUid: String) = Result.success(Unit)
        override suspend fun deleteExpense(groupCode: String, expenseId: String) = Result.success(Unit)
        override suspend fun submitSettlement(groupCode: String, fromMember: GroupMember, toMember: GroupMember, amount: Double, receiptData: String?, note: String, autoApprove: Boolean) = Result.success(Unit)
        override suspend fun respondToSettlementRequest(groupCode: String, requestId: String, approve: Boolean) = Result.success(Unit)
    }
}
