package com.example.data.model

import com.example.ui.i18n.AppLanguage
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
    val minorUnitsPerMajor: Long,
    val decimalPlaces: Int
) {
    LAK("LAK", "กีบ", "LAK (กีบ)", 1L, 0),
    THB("THB", "บาท", "THB (บาท)", 100L, 2),
    USD("USD", "$", "USD ($)", 100L, 2);

    val settlementEpsilon: Double
        get() = 0.5 / minorUnitsPerMajor.toDouble()

    fun toMinorUnits(amount: Double): Long = (amount * minorUnitsPerMajor.toDouble()).roundToLong()

    fun toMajorAmount(minorUnits: Long): Double = minorUnits.toDouble() / minorUnitsPerMajor.toDouble()

    fun localizedSymbol(language: AppLanguage): String = when (this) {
        LAK -> when (language) {
            AppLanguage.TH -> "กีบ"
            AppLanguage.LO -> "ກີບ"
            AppLanguage.EN -> "K"
        }
        THB -> when (language) {
            AppLanguage.TH -> "บาท"
            AppLanguage.LO -> "ບາດ"
            AppLanguage.EN -> "THB"
        }
        USD -> "$"
    }

    fun localizedLabel(language: AppLanguage): String = when (this) {
        LAK -> when (language) {
            AppLanguage.TH -> "LAK (กีบ)"
            AppLanguage.LO -> "LAK (ກີບ)"
            AppLanguage.EN -> "LAK (K)"
        }
        THB -> when (language) {
            AppLanguage.TH -> "THB (บาท)"
            AppLanguage.LO -> "THB (ບາດ)"
            AppLanguage.EN -> "THB (฿)"
        }
        USD -> "USD ($)"
    }

    companion object {
        fun fromCode(raw: String?): CurrencyOption =
            entries.firstOrNull { it.code == raw } ?: LAK
    }
}

fun formatMoney(
    amount: Double,
    currency: CurrencyOption,
    language: AppLanguage = AppLanguage.TH
): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        val isWhole = abs(amount - amount.toLong().toDouble()) < currency.settlementEpsilon
        maximumFractionDigits = if (currency.decimalPlaces == 0 || isWhole) 0 else currency.decimalPlaces
        minimumFractionDigits = if (currency == CurrencyOption.USD && !isWhole) 2 else if (currency.decimalPlaces > 0 && !isWhole) 2 else 0
    }
    val formatted = formatter.format(amount)
    val sym = currency.localizedSymbol(language)
    return if (currency == CurrencyOption.USD) {
        "$sym$formatted"
    } else {
        "$formatted $sym"
    }
}

fun formatCount(count: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(count)

data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val shortId: String = "",
    val avatarData: String? = null,
    val createdAt: Long = 0L,
    val lastActiveAt: Long = 0L
)

data class AdminUsersStats(
    val totalUsers: Long = 0L,
    val activeLast24h: Long = 0L
)

data class AdminUsersPage(
    val users: List<UserProfile> = emptyList(),
    val hasMore: Boolean = false,
    val nextCursorToken: String? = null
)

data class Group(
    val groupCode: String = "",
    val name: String = "",
    val currency: String = CurrencyOption.LAK.code,
    val hasPassword: Boolean = false,
    val password: String? = null,
    val avatarData: String? = null,
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val id: String get() = groupCode
    val currencyOption: CurrencyOption
        get() = CurrencyOption.fromCode(currency)
}

data class GroupMember(
    val userId: String = "",
    val displayName: String = "",
    val shortId: String = "",
    val avatarData: String? = null,
    val role: String = "MEMBER",
    val activeNow: Boolean = true,
    val joinedAt: Long = 0L
)

data class BillAllocation(
    val userId: String,
    val allocatedMinorUnits: Long,
    val allocatedAmount: Double,
    val remainderUnits: Int = 0
)

data class MemberRemainderStat(
    val userId: String,
    val opportunityCount: Long = 0L,
    val receivedUnits: Long = 0L,
    val lastReceivedAt: Long = 0L,
    val rotationOrder: Int = 0
) {
    val remainderRate: Double
        get() = if (opportunityCount <= 0L) 0.0 else receivedUnits.toDouble() / opportunityCount.toDouble()
}

data class BillSplitResult(
    val totalMinorUnits: Long,
    val baseMinorUnits: Long,
    val remainderUnits: Int,
    val allocations: List<BillAllocation>,
    val updatedStats: Map<String, MemberRemainderStat>,
    val calculatedAt: Long
)

data class Expense(
    val id: String = "",
    val groupId: String = "",
    val description: String = "",
    val amount: Double = 0.0,
    val paidByUid: String = "",
    val paidByName: String = "",
    val paidByAvatarData: String? = null,
    val participantUids: List<String> = emptyList(),
    val allocations: List<BillAllocation> = emptyList(),
    val receiptData: String? = null,
    val createdByUid: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class MemberBalance(
    val member: GroupMember,
    val totalPaid: Double,
    val totalShare: Double,
    val netBalance: Double // positive = owed money back, negative = owes money
)

data class SettlementTransfer(
    val from: GroupMember,
    val to: GroupMember,
    val amount: Double
)

data class SettlementRequest(
    val id: String = "",
    val groupId: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromAvatarData: String? = null,
    val toUid: String = "",
    val toName: String = "",
    val toAvatarData: String? = null,
    val amount: Double = 0.0,
    val receiptData: String? = null,
    val note: String = "",
    val status: String = "PENDING",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class GroupSummary(
    val totalSpent: Double,
    val expenseCount: Int,
    val memberBalances: List<MemberBalance>,
    val transfers: List<SettlementTransfer>
)

object SplitCalculator {
    fun allocateBill(
        amount: Double,
        currency: CurrencyOption,
        participantUids: List<String>,
        existingStats: Map<String, MemberRemainderStat> = emptyMap(),
        calculatedAt: Long = System.currentTimeMillis()
    ): BillSplitResult {
        val cleanParticipants = participantUids.distinct().filter { it.isNotBlank() }
        require(cleanParticipants.isNotEmpty()) { "At least one participant is required" }

        val totalMinorUnits = currency.toMinorUnits(amount)
        require(totalMinorUnits > 0L) { "Amount in minor units must be positive" }

        val count = cleanParticipants.size.toLong()
        val baseMinorUnits = totalMinorUnits / count
        val remainder = (totalMinorUnits % count).toInt()

        if (remainder == 0) {
            // Exact split: everyone pays equally; do NOT modify remainder stats (Rule 5)
            val equalAmount = currency.toMajorAmount(baseMinorUnits)
            val allocations = cleanParticipants.map { uid ->
                BillAllocation(
                    userId = uid,
                    allocatedMinorUnits = baseMinorUnits,
                    allocatedAmount = equalAmount,
                    remainderUnits = 0
                )
            }
            check(allocations.sumOf { it.allocatedMinorUnits } == totalMinorUnits) {
                "Allocation sum mismatch"
            }
            return BillSplitResult(
                totalMinorUnits = totalMinorUnits,
                baseMinorUnits = baseMinorUnits,
                remainderUnits = 0,
                allocations = allocations,
                updatedStats = emptyMap(),
                calculatedAt = calculatedAt
            )
        }

        // Priority: lowest remainderRate first, then fewest receivedUnits,
        // then oldest lastReceivedAt (round-robin rotation), then deterministic rotationOrder/userId.
        val prioritized = cleanParticipants
            .mapIndexed { idx, uid ->
                val stat = existingStats[uid] ?: MemberRemainderStat(userId = uid, rotationOrder = idx)
                idx to stat
            }
            .sortedWith(
                compareBy<Pair<Int, MemberRemainderStat>>(
                    { it.second.remainderRate },
                    { it.second.receivedUnits },
                    { it.second.lastReceivedAt },
                    { it.second.rotationOrder },
                    { it.first },
                    { it.second.userId }
                )
            )

        val winnerUids = prioritized.take(remainder).map { it.second.userId }.toSet()

        val allocations = cleanParticipants.map { uid ->
            val extra = if (uid in winnerUids) 1 else 0
            val minor = baseMinorUnits + extra
            BillAllocation(
                userId = uid,
                allocatedMinorUnits = minor,
                allocatedAmount = currency.toMajorAmount(minor),
                remainderUnits = extra
            )
        }

        check(allocations.sumOf { it.allocatedMinorUnits } == totalMinorUnits) {
            "Allocation sum (${allocations.sumOf { it.allocatedMinorUnits }}) != original ($totalMinorUnits)"
        }

        val updatedStats = cleanParticipants.mapIndexed { idx, uid ->
            val prev = existingStats[uid] ?: MemberRemainderStat(userId = uid, rotationOrder = idx)
            val wonExtra = if (uid in winnerUids) 1L else 0L
            uid to prev.copy(
                opportunityCount = prev.opportunityCount + 1L,
                receivedUnits = prev.receivedUnits + wonExtra,
                lastReceivedAt = if (wonExtra > 0L) calculatedAt else prev.lastReceivedAt
            )
        }.toMap()

        return BillSplitResult(
            totalMinorUnits = totalMinorUnits,
            baseMinorUnits = baseMinorUnits,
            remainderUnits = remainder,
            allocations = allocations,
            updatedStats = updatedStats,
            calculatedAt = calculatedAt
        )
    }

    fun calculate(
        members: List<GroupMember>,
        expenses: List<Expense>,
        approvedSettlements: List<SettlementRequest> = emptyList(),
        currency: CurrencyOption = CurrencyOption.THB
    ): GroupSummary {
        val memberMap = members.associateBy { it.userId }.toMutableMap()
        expenses.forEach { exp ->
            if (exp.paidByUid.isNotBlank() && exp.paidByUid !in memberMap) {
                memberMap[exp.paidByUid] = GroupMember(
                    userId = exp.paidByUid,
                    displayName = exp.paidByName.ifBlank { "Member" },
                    avatarData = exp.paidByAvatarData
                )
            }
        }

        val paidTotals = mutableMapOf<String, Double>()
        val shareTotals = mutableMapOf<String, Double>()
        val settlementNet = mutableMapOf<String, Double>()
        var grandTotal = 0.0

        for (expense in expenses) {
            if (expense.amount <= 0.0) continue
            grandTotal += expense.amount
            paidTotals[expense.paidByUid] = (paidTotals[expense.paidByUid] ?: 0.0) + expense.amount

            if (expense.allocations.isNotEmpty()) {
                // Use frozen per-bill allocations stored at creation time (Rules 1 & 6)
                for (alloc in expense.allocations) {
                    if (alloc.userId !in memberMap) {
                        memberMap[alloc.userId] = GroupMember(userId = alloc.userId, displayName = "Member")
                    }
                    shareTotals[alloc.userId] = (shareTotals[alloc.userId] ?: 0.0) + alloc.allocatedAmount
                }
            } else {
                val validParticipants = expense.participantUids.distinct().filter { it.isNotBlank() }
                if (validParticipants.isNotEmpty()) {
                    val split = allocateBill(
                        amount = expense.amount,
                        currency = currency,
                        participantUids = validParticipants,
                        calculatedAt = expense.createdAt
                    )
                    for (alloc in split.allocations) {
                        if (alloc.userId !in memberMap) {
                            memberMap[alloc.userId] = GroupMember(userId = alloc.userId, displayName = "Member")
                        }
                        shareTotals[alloc.userId] = (shareTotals[alloc.userId] ?: 0.0) + alloc.allocatedAmount
                    }
                }
            }
        }

        for (settlement in approvedSettlements) {
            if (settlement.status != "APPROVED" || settlement.amount <= 0.0) continue
            if (settlement.fromUid.isNotBlank() && settlement.toUid.isNotBlank() && settlement.fromUid != settlement.toUid) {
                if (settlement.fromUid !in memberMap) {
                    memberMap[settlement.fromUid] = GroupMember(
                        userId = settlement.fromUid,
                        displayName = settlement.fromName.ifBlank { "Member" },
                        avatarData = settlement.fromAvatarData
                    )
                }
                if (settlement.toUid !in memberMap) {
                    memberMap[settlement.toUid] = GroupMember(
                        userId = settlement.toUid,
                        displayName = settlement.toName.ifBlank { "Member" },
                        avatarData = settlement.toAvatarData
                    )
                }
                settlementNet[settlement.fromUid] = (settlementNet[settlement.fromUid] ?: 0.0) + settlement.amount
                settlementNet[settlement.toUid] = (settlementNet[settlement.toUid] ?: 0.0) - settlement.amount
            }
        }

        val eps = currency.settlementEpsilon
        val allMembers = memberMap.values.toList()
        val balances = allMembers.map { m ->
            val paid = paidTotals[m.userId] ?: 0.0
            val share = shareTotals[m.userId] ?: 0.0
            val settledAdjust = settlementNet[m.userId] ?: 0.0
            MemberBalance(
                member = m,
                totalPaid = paid,
                totalShare = share,
                netBalance = (paid - share) + settledAdjust
            )
        }.sortedWith(
            compareBy<MemberBalance>(
                {
                    when {
                        it.netBalance > eps -> 0
                        it.netBalance < -eps -> 1
                        else -> 2
                    }
                },
                {
                    when {
                        it.netBalance > eps -> -it.netBalance
                        it.netBalance < -eps -> -abs(it.netBalance)
                        else -> 0.0
                    }
                },
                { it.member.joinedAt },
                { it.member.displayName }
            )
        )
        val debtors = balances
            .filter { it.netBalance < -eps }
            .map { it.member to (-it.netBalance) }
            .sortedByDescending { it.second }
            .toMutableList()

        val creditors = balances
            .filter { it.netBalance > eps }
            .map { it.member to it.netBalance }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<SettlementTransfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtor, debtAmt) = debtors[i]
            val (creditor, credAmt) = creditors[j]
            val settled = min(debtAmt, credAmt)
            if (settled > eps) {
                transfers.add(SettlementTransfer(from = debtor, to = creditor, amount = settled))
            }
            val remDebt = debtAmt - settled
            val remCred = credAmt - settled
            if (remDebt <= eps) i++ else debtors[i] = debtor to remDebt
            if (remCred <= eps) j++ else creditors[j] = creditor to remCred
        }

        return GroupSummary(
            totalSpent = grandTotal,
            expenseCount = expenses.size,
            memberBalances = balances,
            transfers = transfers
        )
    }
}
