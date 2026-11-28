package com.example

import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.GroupMember
import com.example.data.model.MemberRemainderStat
import com.example.data.model.SettlementRequest
import com.example.data.model.SplitCalculator
import com.example.data.model.formatMoney
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LaoStrings
import com.example.ui.i18n.ThaiStrings
import com.example.ui.i18n.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun splitCalculator_payerNotParticipant_computesExactBalancesAndTransfers() {
        val mass = GroupMember(userId = "u_mass", displayName = "Mass")
        val ying = GroupMember(userId = "u_ying", displayName = "Ying")
        val dong = GroupMember(userId = "u_dong", displayName = "Dong")

        // Mass paid 120,000 solely for Ying & Dong (Mass is NOT a participant)
        val exp1 = Expense(
            id = "e1",
            groupId = "A7K9M2",
            description = "Paid for ice",
            amount = 120000.0,
            paidByUid = "u_mass",
            paidByName = "Mass",
            participantUids = listOf("u_ying", "u_dong")
        )
        // Ying paid 150,000 split among all 3 (50,000 each)
        val exp2 = Expense(
            id = "e2",
            groupId = "A7K9M2",
            description = "Paid for drinking water",
            amount = 150000.0,
            paidByUid = "u_ying",
            paidByName = "Ying",
            participantUids = listOf("u_mass", "u_ying", "u_dong")
        )

        val summary = SplitCalculator.calculate(listOf(mass, ying, dong), listOf(exp1, exp2), currency = CurrencyOption.LAK)

        assertEquals(270000.0, summary.totalSpent, 0.01)
        assertEquals(2, summary.expenseCount)

        val byUid = summary.memberBalances.associateBy { it.member.userId }
        // Mass: paid 120k, share 50k -> +70k
        assertEquals(70000.0, byUid["u_mass"]!!.netBalance, 0.01)
        // Ying: paid 150k, share 60k + 50k = 110k -> +40k
        assertEquals(40000.0, byUid["u_ying"]!!.netBalance, 0.01)
        // Dong: paid 0, share 60k + 50k = 110k -> -110k
        assertEquals(-110000.0, byUid["u_dong"]!!.netBalance, 0.01)

        // Dong transfers 70k to Mass and 40k to Ying
        assertEquals(2, summary.transfers.size)
        assertEquals("u_dong", summary.transfers[0].from.userId)
        assertEquals("u_mass", summary.transfers[0].to.userId)
        assertEquals(70000.0, summary.transfers[0].amount, 0.01)
        assertEquals("u_dong", summary.transfers[1].from.userId)
        assertEquals("u_ying", summary.transfers[1].to.userId)
        assertEquals(40000.0, summary.transfers[1].amount, 0.01)
    }

    @Test
    fun splitCalculator_withApprovedSettlement_reducesBalancesWithoutChangingTotalSpent() {
        val mass = GroupMember(userId = "u_mass", displayName = "Mass")
        val ying = GroupMember(userId = "u_ying", displayName = "Ying")
        val exp = Expense(
            id = "e1",
            groupId = "A7K9M2",
            description = "Dinner",
            amount = 200000.0,
            paidByUid = "u_mass",
            paidByName = "Mass",
            participantUids = listOf("u_mass", "u_ying")
        )
        val approved = SettlementRequest(
            id = "s1",
            groupId = "A7K9M2",
            fromUid = "u_ying",
            fromName = "Ying",
            toUid = "u_mass",
            toName = "Mass",
            amount = 100000.0,
            status = "APPROVED"
        )
        val pending = SettlementRequest(
            id = "s2",
            groupId = "A7K9M2",
            fromUid = "u_ying",
            fromName = "Ying",
            toUid = "u_mass",
            toName = "Mass",
            amount = 50000.0,
            status = "PENDING"
        )

        val summary = SplitCalculator.calculate(
            members = listOf(mass, ying),
            expenses = listOf(exp),
            approvedSettlements = listOf(approved, pending),
            currency = CurrencyOption.LAK
        )

        assertEquals(200000.0, summary.totalSpent, 0.01)
        val byUid = summary.memberBalances.associateBy { it.member.userId }
        assertEquals(0.0, byUid["u_mass"]!!.netBalance, 0.01)
        assertEquals(0.0, byUid["u_ying"]!!.netBalance, 0.01)
        assertEquals(0, summary.transfers.size)
    }

    @Test
    fun splitCalculator_ordersCreditorsThenDebtorsThenZeroAtBottom() {
        val creditor = GroupMember(userId = "u_cred", displayName = "Creditor", joinedAt = 3L)
        val zero = GroupMember(userId = "u_zero", displayName = "Zero", joinedAt = 1L)
        val debtor = GroupMember(userId = "u_debt", displayName = "Debtor", joinedAt = 2L)

        // Creditor paid 100 for Creditor + Debtor (Creditor +50, Debtor -50, Zero 0)
        val exp = Expense(
            id = "e1",
            groupId = "IGO123",
            description = "Lunch",
            amount = 100.0,
            paidByUid = "u_cred",
            paidByName = "Creditor",
            participantUids = listOf("u_cred", "u_debt")
        )

        val summary = SplitCalculator.calculate(
            members = listOf(zero, debtor, creditor),
            expenses = listOf(exp),
            currency = CurrencyOption.THB
        )

        assertEquals(listOf("u_cred", "u_debt", "u_zero"), summary.memberBalances.map { it.member.userId })
        assertTrue(summary.memberBalances[0].netBalance > 0.0)
        assertTrue(summary.memberBalances[1].netBalance < 0.0)
        assertEquals(0.0, summary.memberBalances[2].netBalance, 0.001)
    }

    @Test
    fun allocateBill_thb100Among3_produces3334And3333WithExactSum() {
        val result = SplitCalculator.allocateBill(
            amount = 100.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("u_a", "u_b", "u_c"),
            calculatedAt = 1000L
        )
        assertEquals(10000L, result.totalMinorUnits)
        assertEquals(3333L, result.baseMinorUnits)
        assertEquals(1, result.remainderUnits)
        assertEquals(10000L, result.allocations.sumOf { it.allocatedMinorUnits })
        assertEquals(33.34, result.allocations[0].allocatedAmount, 0.0001)
        assertEquals(33.33, result.allocations[1].allocatedAmount, 0.0001)
        assertEquals(33.33, result.allocations[2].allocatedAmount, 0.0001)
        assertEquals(1, result.allocations.maxOf { it.allocatedMinorUnits } - result.allocations.minOf { it.allocatedMinorUnits })
    }

    @Test
    fun allocateBill_usesLowestRemainderRateBeforeCountingTieBreakers() {
        val stats = mapOf(
            "A" to MemberRemainderStat(userId = "A", opportunityCount = 10L, receivedUnits = 4L, lastReceivedAt = 500L), // 40%
            "B" to MemberRemainderStat(userId = "B", opportunityCount = 5L, receivedUnits = 1L, lastReceivedAt = 400L),  // 20%
            "C" to MemberRemainderStat(userId = "C", opportunityCount = 8L, receivedUnits = 2L, lastReceivedAt = 300L)   // 25%
        )
        val result = SplitCalculator.allocateBill(
            amount = 10.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("A", "B", "C"),
            existingStats = stats,
            calculatedAt = 2000L
        )
        val byUid = result.allocations.associateBy { it.userId }
        assertEquals(1, byUid["B"]!!.remainderUnits)
        assertEquals(0, byUid["A"]!!.remainderUnits)
        assertEquals(0, byUid["C"]!!.remainderUnits)
        assertEquals(6L, result.updatedStats["B"]!!.opportunityCount)
        assertEquals(2L, result.updatedStats["B"]!!.receivedUnits)
    }

    @Test
    fun allocateBill_exactDivisionDoesNotIncrementStats() {
        val existing = mapOf(
            "A" to MemberRemainderStat(userId = "A", opportunityCount = 3L, receivedUnits = 1L)
        )
        val result = SplitCalculator.allocateBill(
            amount = 90.0,
            currency = CurrencyOption.THB,
            participantUids = listOf("A", "B", "C"),
            existingStats = existing,
            calculatedAt = 3000L
        )
        assertEquals(0, result.remainderUnits)
        assertTrue(result.updatedStats.isEmpty())
        assertTrue(result.allocations.all { it.allocatedMinorUnits == 3000L && it.remainderUnits == 0 })
    }

    @Test
    fun allocateBill_lakUsesIntegerMinorUnits() {
        val result = SplitCalculator.allocateBill(
            amount = 100000.0,
            currency = CurrencyOption.LAK,
            participantUids = listOf("A", "B", "C"),
            calculatedAt = 4000L
        )
        assertEquals(100000L, result.totalMinorUnits)
        assertEquals(33333L, result.baseMinorUnits)
        assertEquals(1, result.remainderUnits)
        assertEquals(33334.0, result.allocations[0].allocatedAmount, 0.0001)
        assertEquals(33333.0, result.allocations[1].allocatedAmount, 0.0001)
        assertEquals(33333.0, result.allocations[2].allocatedAmount, 0.0001)
        assertEquals(100000L, result.allocations.sumOf { it.allocatedMinorUnits })
    }

    @Test
    fun formatMoney_formatsLakThbUsdCleanly_acrossAllLanguages() {
        assertEquals("120,000 กีบ", formatMoney(120000.0, CurrencyOption.LAK))
        assertEquals("1,500 บาท", formatMoney(1500.0, CurrencyOption.THB))
        assertEquals("$45.50", formatMoney(45.5, CurrencyOption.USD))

        assertEquals("120,000 กีบ", formatMoney(120000.0, CurrencyOption.LAK, AppLanguage.TH))
        assertEquals("120,000 ກີບ", formatMoney(120000.0, CurrencyOption.LAK, AppLanguage.LO))
        assertEquals("120,000 K", formatMoney(120000.0, CurrencyOption.LAK, AppLanguage.EN))

        assertEquals("1,500 ບາດ", formatMoney(1500.0, CurrencyOption.THB, AppLanguage.LO))
        assertEquals("1,500 THB", formatMoney(1500.0, CurrencyOption.THB, AppLanguage.EN))
    }

    @Test
    fun appLanguageAndTranslations_resolveAllThreeLanguagesCleanly() {
        assertEquals(AppLanguage.TH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.LO, AppLanguage.fromCode("lo"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("EN"))

        assertEquals(ThaiStrings, stringsForLanguage(AppLanguage.TH))
        assertEquals(LaoStrings, stringsForLanguage(AppLanguage.LO))
        assertEquals(EnglishStrings, stringsForLanguage(AppLanguage.EN))

        val errorCodes = listOf(
            AppErrorCodes.LOAD_USER_FAILED,
            AppErrorCodes.LOAD_GROUPS_FAILED,
            AppErrorCodes.EMPTY_NAME,
            AppErrorCodes.SAVE_FAILED,
            AppErrorCodes.INVALID_GROUP_CODE,
            AppErrorCodes.JOIN_GROUP_FAILED,
            AppErrorCodes.EMPTY_PASSWORD,
            AppErrorCodes.WRONG_PASSWORD,
            AppErrorCodes.GENERATE_CODE_FAILED,
            AppErrorCodes.EMPTY_GROUP_NAME,
            AppErrorCodes.CREATE_GROUP_FAILED,
            AppErrorCodes.CODE_ALREADY_USED,
            AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND,
            AppErrorCodes.LOAD_GROUP_FAILED,
            AppErrorCodes.EMPTY_FRIEND_NAME,
            AppErrorCodes.ADD_MEMBER_FAILED,
            AppErrorCodes.EMPTY_EXPENSE_DESC,
            AppErrorCodes.INVALID_AMOUNT,
            AppErrorCodes.EMPTY_PARTICIPANTS,
            AppErrorCodes.SAVE_EXPENSE_FAILED,
            AppErrorCodes.DELETE_EXPENSE_FAILED,
            AppErrorCodes.UPDATE_GROUP_FAILED,
            AppErrorCodes.LEAVE_GROUP_FAILED,
            AppErrorCodes.DELETE_GROUP_FAILED,
            AppErrorCodes.SAME_PAYER_RECEIVER,
            AppErrorCodes.SAVE_SETTLEMENT_FAILED,
            AppErrorCodes.ACTION_FAILED
        )

        listOf(ThaiStrings, LaoStrings, EnglishStrings).forEach { strings ->
            errorCodes.forEach { code ->
                val translated = strings.translateMessage(code)
                assertTrue("Untranslated code $code for ${strings.language}", !translated.startsWith(AppErrorCodes.PREFIX))
            }
            val notFound = strings.translateMessage(AppErrorCodes.withArg(AppErrorCodes.GROUP_NOT_FOUND, "ABC123"))
            assertTrue(notFound.contains("ABC123"))
            assertTrue(!notFound.startsWith(AppErrorCodes.PREFIX))
        }
    }
}
