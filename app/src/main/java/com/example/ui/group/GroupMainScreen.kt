package com.example.ui.group

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.GroupMember
import com.example.data.model.MemberBalance
import com.example.data.model.SettlementRequest
import com.example.data.model.SettlementTransfer
import com.example.data.model.formatMoney
import com.example.ui.components.FullScreenReceiptDialog
import com.example.ui.components.GroupAvatar
import com.example.ui.components.ReceiptImagePreview
import com.example.ui.components.UiState
import com.example.ui.components.UserAvatar
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DividerLight
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SoftMintSurface
import com.example.ui.theme.TabBarContainerLight
import com.example.ui.theme.TabularNumericFeatures
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.WhatsAppDarkGreen
import com.example.ui.theme.WhatsAppEmerald
import com.example.ui.theme.WhatsAppMintBubble
import com.example.ui.theme.WhatsAppTealGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class GroupTab {
    BILL_TOTAL,
    SUMMARY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupMainScreen(
    uiState: UiState<GroupDetailData>,
    currentUserId: String,
    isOfflineTrial: Boolean = false,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    isMutating: Boolean,
    actionError: String?,
    onClearError: () -> Unit,
    onAddFriendMember: (String, onDone: () -> Unit) -> Unit,
    onRemoveMember: (String) -> Unit,
    onAddExpense: (
        description: String,
        amountText: String,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteExpense: (String, onDone: () -> Unit) -> Unit,
    onUpdateGroup: (String, CurrencyOption, String?, onDone: () -> Unit) -> Unit,
    onLeaveGroup: (onDone: () -> Unit) -> Unit,
    onDeleteGroup: (onDone: () -> Unit) -> Unit,
    onSubmitSettlement: (
        fromMember: GroupMember,
        toMember: GroupMember,
        amountText: String,
        receiptData: String?,
        note: String,
        autoApprove: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onRespondToSettlement: (requestId: String, approve: Boolean, onDone: () -> Unit) -> Unit,
    onBackClick: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = LocalAppStrings.current

    var activeTab by rememberSaveable { mutableStateOf(GroupTab.BILL_TOTAL) }
    var showAddExpenseForm by rememberSaveable { mutableStateOf(false) }
    var selectedExpense by remember { mutableStateOf<Expense?>(null) }
    var selectedMemberForDetail by remember { mutableStateOf<GroupMember?>(null) }
    var payTargetBalance by remember { mutableStateOf<MemberBalance?>(null) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showAllMembersSheet by remember { mutableStateOf(false) }
    var showGroupMenu by remember { mutableStateOf(false) }
    var showGroupDetailsDialog by remember { mutableStateOf(false) }
    var showLeaveOrDeleteDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var receiptViewerData by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (showAddExpenseForm && uiState is UiState.Success) {
        AddExpenseScreen(
            members = uiState.data.members,
            currency = uiState.data.group.currencyOption,
            currentUserId = currentUserId,
            isSubmitting = isMutating,
            errorMessage = actionError,
            onClearError = onClearError,
            onCancel = {
                onClearError()
                showAddExpenseForm = false
            },
            onConfirm = { desc, amt, payer, participants, receipt ->
                onAddExpense(desc, amt, payer, participants, receipt) {
                    showAddExpenseForm = false
                    scope.launch {
                        snackbarHostState.showSnackbar(strings.addedExpenseMsg)
                    }
                }
            }
        )
        return
    }

    val successData = (uiState as? UiState.Success)?.data
    val group = successData?.group
    val isOwner = group?.ownerId == currentUserId

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (group != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GroupAvatar(
                                groupName = group.name,
                                avatarData = group.avatarData,
                                size = 40.dp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showGroupDetailsDialog = true }
                                    .testTag("group_header_avatar")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                Text(
                                    text = strings.membersCount(successData.members.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .testTag("group_id_chip")
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val code = group.groupCode
                                            clipboard.setText(AnnotatedString(code))
                                            scope.launch {
                                                snackbarHostState.showSnackbar(strings.copiedGroupId(code))
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = group.groupCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = NumericFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = strings.copyGroupCodeDesc,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                val groupPwd = group.password?.takeIf { it.isNotBlank() }
                                if (groupPwd != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .testTag("group_password_chip")
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                clipboard.setText(AnnotatedString(groupPwd))
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(strings.copiedGroupPassword(groupPwd))
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = strings.hasPasswordDesc,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = groupPwd,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = NumericFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = strings.copyGroupPasswordDesc,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                        modifier = Modifier.testTag("group_no_password_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LockOpen,
                                                contentDescription = strings.openGroupDesc,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = strings.noGroupPasswordBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    } else {
                        Text(strings.loadingGroup, fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("group_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backDesc
                        )
                    }
                },
                actions = {
                    if (group != null) {
                        Box {
                            IconButton(
                                onClick = { showGroupMenu = true },
                                modifier = Modifier.testTag("group_more_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = strings.groupMenuDesc
                                )
                            }
                            DropdownMenu(
                                expanded = showGroupMenu,
                                onDismissRequest = { showGroupMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.manageMembersMenu(successData.members.size), fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Group, contentDescription = null)
                                    },
                                    onClick = {
                                        showGroupMenu = false
                                        showAllMembersSheet = true
                                    }
                                )
                                if (isOfflineTrial) {
                                    DropdownMenuItem(
                                        text = { Text(strings.addFriendMenu, fontWeight = FontWeight.Medium) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = null)
                                        },
                                        onClick = {
                                            showGroupMenu = false
                                            showAddFriendDialog = true
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.groupDetailsMenu, fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Info, contentDescription = null)
                                    },
                                    onClick = {
                                        showGroupMenu = false
                                        showGroupDetailsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.languageMenuLabel, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Language,
                                            contentDescription = null,
                                            tint = WhatsAppEmerald
                                        )
                                    },
                                    onClick = {
                                        showGroupMenu = false
                                        showLanguageDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isOwner) strings.deleteGroupMenu else strings.leaveGroupMenu,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isOwner) Icons.Filled.Delete else Icons.Filled.ExitToApp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showGroupMenu = false
                                        showLeaveOrDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (uiState is UiState.Success) {
                val data = uiState.data
                val currency = data.group.currencyOption
                val myBalance = data.summary.memberBalances
                    .firstOrNull { it.member.userId == currentUserId }
                val myTotalShare = myBalance?.totalShare ?: 0.0
                val myNet = myBalance?.netBalance ?: 0.0
                if (activeTab == GroupTab.BILL_TOTAL) {
                    val lastUpdatedMillis = maxOf(
                        data.group.updatedAt,
                        data.expenses.maxOfOrNull { it.updatedAt } ?: 0L
                    )
                    BillTotalBottomArea(
                        totalSpent = data.summary.totalSpent,
                        memberCount = data.members.size,
                        myNetBalance = myNet,
                        lastUpdatedMillis = lastUpdatedMillis,
                        currency = currency,
                        onAddExpenseClick = {
                            onClearError()
                            showAddExpenseForm = true
                        }
                    )
                } else {
                    SummaryBottomGradientBar(
                        myTotalShare = myTotalShare,
                        myNetBalance = myNet,
                        currency = currency,
                        onCopySummaryClick = {
                            val summaryText = strings.buildSummaryShareText(
                                groupName = data.group.name,
                                groupCode = data.group.groupCode,
                                totalSpent = data.summary.totalSpent,
                                currency = currency,
                                transfers = data.summary.transfers,
                                currentUserId = currentUserId
                            )
                            clipboard.setText(AnnotatedString(summaryText))
                            scope.launch {
                                snackbarHostState.showSnackbar(strings.copiedSummaryMsg)
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.translateMessage(uiState.message),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onBackClick) {
                            Text(strings.backToHomeBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = uiState.data
                val currency = data.group.currencyOption
                val memberLookup = remember(data.members) { data.members.associateBy { it.userId } }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val myBalance = data.summary.memberBalances.firstOrNull { it.member.userId == currentUserId }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Members Avatar Row
                        item {
                            MembersAvatarRow(
                                members = data.members,
                                currentUserId = currentUserId,
                                onMemberClick = { member -> selectedMemberForDetail = member },
                                onOverflowClick = { showAllMembersSheet = true }
                            )
                        }

                        // Tab Switcher: Bill Total vs Summary (with pending request badge)
                        item {
                            GroupTabSwitcher(
                                activeTab = activeTab,
                                pendingRequestsCount = data.pendingSettlements.size,
                                onTabSelected = { activeTab = it }
                            )
                        }

                        if (activeTab == GroupTab.BILL_TOTAL) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.expensesAddedTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimaryLight
                                    )
                                    if (data.expenses.isNotEmpty()) {
                                        Text(
                                            text = strings.itemsCount(data.expenses.size),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextSecondaryLight
                                        )
                                    }
                                }
                            }

                            if (data.expenses.isEmpty()) {
                                item {
                                    EmptyExpensesCard()
                                }
                            } else {
                                item {
                                    ExpensesGroupedCard(
                                        expenses = data.expenses,
                                        memberLookup = memberLookup,
                                        currentUserId = currentUserId,
                                        currency = currency,
                                        onCardClick = { selectedExpense = it },
                                        onReceiptClick = { receipt, desc ->
                                            receiptViewerData = receipt to desc
                                        }
                                    )
                                }
                            }
                        } else {
                            // Summary Tab
                            if (data.pendingSettlements.isNotEmpty()) {
                                item {
                                    DebtReliefNotificationCard(
                                        requests = data.pendingSettlements,
                                        currency = currency,
                                        onViewRequestsClick = { showRequestsSheet = true }
                                    )
                                }
                            }

                            val eps = currency.settlementEpsilon
                            val creditors = data.summary.memberBalances.filter { it.netBalance > eps }
                            val debtors = data.summary.memberBalances.filter { it.netBalance < -eps }
                            val debtFree = data.summary.memberBalances.filter { abs(it.netBalance) <= eps }

                            if (creditors.isNotEmpty()) {
                                item {
                                    Text(
                                        text = strings.creditorsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimaryLight
                                    )
                                }
                                item {
                                    BalanceGroupCard(
                                        balances = creditors,
                                        roleLabel = strings.roleCreditor,
                                        currentUserId = currentUserId,
                                        currency = currency,
                                        onMemberClick = { selectedMemberForDetail = it.member },
                                        onPayClick = { payTargetBalance = it }
                                    )
                                }
                            }

                            if (debtors.isNotEmpty()) {
                                item {
                                    Text(
                                        text = strings.debtorsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimaryLight
                                    )
                                }
                                item {
                                    BalanceGroupCard(
                                        balances = debtors,
                                        roleLabel = strings.roleDebtor,
                                        currentUserId = currentUserId,
                                        currency = currency,
                                        onMemberClick = { selectedMemberForDetail = it.member },
                                        onPayClick = { payTargetBalance = it }
                                    )
                                }
                            }

                            if (debtFree.isNotEmpty()) {
                                item {
                                    Text(
                                        text = strings.debtFreeTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimaryLight
                                    )
                                }
                                item {
                                    BalanceGroupCard(
                                        balances = debtFree,
                                        roleLabel = strings.roleDebtFree,
                                        currentUserId = currentUserId,
                                        currency = currency,
                                        onMemberClick = { selectedMemberForDetail = it.member },
                                        onPayClick = { payTargetBalance = it }
                                    )
                                }
                            }

                            if (data.summary.transfers.isNotEmpty()) {
                                item {
                                    Text(
                                        text = strings.suggestedTransfersTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimaryLight,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(
                                    data.summary.transfers,
                                    key = { "${it.from.userId}_${it.to.userId}" }
                                ) { transfer ->
                                    SettlementTransferCard(
                                        transfer = transfer,
                                        currentUserId = currentUserId,
                                        currency = currency
                                    )
                                }
                            }
                        }

                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }

                selectedExpense?.let { exp ->
                    val canDelete = exp.createdByUid == currentUserId ||
                        exp.paidByUid == currentUserId ||
                        isOwner
                    ExpenseDetailSheet(
                        expense = exp,
                        currency = currency,
                        members = data.members,
                        canDelete = canDelete,
                        isMutating = isMutating,
                        onDismiss = { selectedExpense = null },
                        onOpenReceipt = { receipt, title ->
                            receiptViewerData = receipt to title
                        },
                        onDeleteExpense = { expenseId ->
                            onDeleteExpense(expenseId) {
                                selectedExpense = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.deletedExpenseMsg)
                                }
                            }
                        }
                    )
                }

                selectedMemberForDetail?.let { member ->
                    val balance = data.summary.memberBalances.firstOrNull { it.member.userId == member.userId }
                        ?: MemberBalance(member, 0.0, 0.0, 0.0)
                    MemberDetailSheet(
                        memberBalance = balance,
                        isCurrentUser = member.userId == currentUserId,
                        currency = currency,
                        onDismiss = { selectedMemberForDetail = null }
                    )
                }

                if (showAllMembersSheet) {
                    AllMembersSheet(
                        members = data.members,
                        currentUserId = currentUserId,
                        onDismiss = { showAllMembersSheet = false },
                        onRemoveMember = { uid -> onRemoveMember(uid) },
                        onMemberClick = { member ->
                            showAllMembersSheet = false
                            selectedMemberForDetail = member
                        },
                        onAddFriendClick = if (isOfflineTrial) {
                            {
                                showAllMembersSheet = false
                                showAddFriendDialog = true
                            }
                        } else {
                            null
                        }
                    )
                }

                if (showAddFriendDialog && isOfflineTrial) {
                    AddFriendMemberDialog(
                        onDismiss = { showAddFriendDialog = false },
                        onConfirm = { friendName ->
                            onAddFriendMember(friendName) {
                                showAddFriendDialog = false
                            }
                        }
                    )
                }

                if (showGroupDetailsDialog) {
                    GroupDetailsDialog(
                        group = data.group,
                        isOwner = isOwner,
                        isMutating = isMutating,
                        onCopyGroupCode = { code ->
                            clipboard.setText(AnnotatedString(code))
                            scope.launch {
                                snackbarHostState.showSnackbar(strings.copiedGroupId(code))
                            }
                        },
                        onDismiss = { showGroupDetailsDialog = false },
                        onUpdateGroup = { newName, newCurrency, newAvatar ->
                            onUpdateGroup(newName, newCurrency, newAvatar) {
                                showGroupDetailsDialog = false
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.savedGroupMsg)
                                }
                            }
                        }
                    )
                }

                if (showLeaveOrDeleteDialog) {
                    AlertDialog(
                        onDismissRequest = { showLeaveOrDeleteDialog = false },
                        title = {
                            Text(
                                text = if (isOwner) strings.deleteGroupDialogTitle else strings.leaveGroupDialogTitle,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                if (isOwner) {
                                    strings.deleteGroupConfirmText(data.group.name)
                                } else {
                                    strings.leaveGroupConfirmText(data.group.name)
                                }
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showLeaveOrDeleteDialog = false
                                    if (isOwner) {
                                        onDeleteGroup { onBackClick() }
                                    } else {
                                        onLeaveGroup { onBackClick() }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text(
                                    text = if (isOwner) strings.deleteGroupBtn else strings.leaveGroupBtn,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showLeaveOrDeleteDialog = false }) {
                                Text(strings.cancelBtn, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }

                payTargetBalance?.let { target ->
                    PaySettlementSheet(
                        targetBalance = target,
                        allBalances = data.summary.memberBalances,
                        currentUserId = currentUserId,
                        currency = currency,
                        isMutating = isMutating,
                        isOfflineTrial = isOfflineTrial,
                        onDismiss = { payTargetBalance = null },
                        onSubmit = { from, to, amt, receipt, note, autoApprove ->
                            onSubmitSettlement(from, to, amt, receipt, note, autoApprove) {
                                payTargetBalance = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (autoApprove) strings.settlementApprovedMsg else strings.settlementSentMsg
                                    )
                                }
                            }
                        }
                    )
                }

                if (showRequestsSheet) {
                    SettlementRequestsSheet(
                        requests = data.pendingSettlements,
                        currentUserId = currentUserId,
                        currency = currency,
                        isMutating = isMutating,
                        isOfflineTrial = isOfflineTrial,
                        onDismiss = { showRequestsSheet = false },
                        onOpenReceipt = { receipt, title ->
                            receiptViewerData = receipt to title
                        },
                        onRespond = { reqId, approve ->
                            onRespondToSettlement(reqId, approve) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (approve) strings.settlementApprovedAndRecalcMsg else strings.settlementRejectedMsg
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onSelectLanguage = {
                onSelectLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    receiptViewerData?.let { (receipt, title) ->
        FullScreenReceiptDialog(
            receiptData = receipt,
            title = title,
            onDismiss = { receiptViewerData = null }
        )
    }
}

@Composable
private fun MembersAvatarRow(
    members: List<GroupMember>,
    currentUserId: String,
    onMemberClick: (GroupMember) -> Unit,
    onOverflowClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        val slotWidth = 58.dp
        val maxSlots = (maxWidth / slotWidth).toInt().coerceAtLeast(4)
        val hasOverflow = members.size > maxSlots
        val visibleMembers = if (hasOverflow) {
            members.take((maxSlots - 1).coerceAtLeast(1))
        } else {
            members
        }
        val overflowCount = (members.size - visibleMembers.size).coerceAtLeast(0)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
            visibleMembers.forEach { member ->
                val isMe = member.userId == currentUserId
                Column(
                    modifier = Modifier
                        .width(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onMemberClick(member) }
                        .padding(vertical = 2.dp)
                        .testTag("member_avatar_${member.userId}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatar(
                        displayName = member.displayName,
                        avatarData = member.avatarData,
                        size = 48.dp,
                        showOnlineDot = isMe,
                        isOnline = isMe || member.activeNow
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = if (isMe) strings.youLabel else member.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
                        color = TextPrimaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasOverflow && overflowCount > 0) {
                Column(
                    modifier = Modifier
                        .width(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOverflowClick)
                        .padding(vertical = 2.dp)
                        .testTag("members_overflow_button"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.5.dp, WhatsAppEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+$overflowCount",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = WhatsAppEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupTabSwitcher(
    activeTab: GroupTab,
    pendingRequestsCount: Int,
    onTabSelected: (GroupTab) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TabBarContainerLight,
        border = BorderStroke(1.dp, CardBorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TabPillButton(
                title = strings.billTotalTab,
                selected = activeTab == GroupTab.BILL_TOTAL,
                badgeCount = 0,
                onClick = { onTabSelected(GroupTab.BILL_TOTAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_bill_total")
            )
            TabPillButton(
                title = strings.summaryTab,
                selected = activeTab == GroupTab.SUMMARY,
                badgeCount = pendingRequestsCount,
                onClick = { onTabSelected(GroupTab.SUMMARY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_summary")
            )
        }
    }
}

@Composable
private fun TabPillButton(
    title: String,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        label = "tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) WhatsAppEmerald else TextSecondaryLight,
        label = "tab_fg"
    )
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                if (badgeCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(NegativeRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                fontFeatureSettings = TabularNumericFeatures
                            ),
                            color = Color.White
                        )
                    }
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.45f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(WhatsAppEmerald)
                )
            }
        }
    }
}

@Composable
private fun DebtReliefNotificationCard(
    requests: List<SettlementRequest>,
    currency: CurrencyOption,
    onViewRequestsClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val latest = requests.first()
    val totalPendingAmount = requests.sumOf { it.amount }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewRequestsClick)
            .testTag("debt_relief_notification_card"),
        shape = RoundedCornerShape(18.dp),
        color = SoftMintSurface,
        border = BorderStroke(1.2.dp, WhatsAppEmerald.copy(alpha = 0.32f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(WhatsAppMintBubble.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = strings.newDebtReliefTitle,
                    tint = WhatsAppEmerald,
                    modifier = Modifier.size(28.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-1).dp, y = 1.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(NegativeRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = requests.size.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            fontFeatureSettings = TabularNumericFeatures
                        ),
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.newDebtReliefTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    color = WhatsAppDarkGreen
                )
                Text(
                    text = strings.someoneRequestedSettlement(formatMoney(totalPendingAmount, currency, strings.language)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryLight
                )
                Text(
                    text = strings.formatRelativeTime(latest.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = TextMutedLight
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(WhatsAppTealGreen, WhatsAppDarkGreen)
                        )
                    )
                    .clickable(onClick = onViewRequestsClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("view_debt_requests_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.viewRequestsBtn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceGroupCard(
    balances: List<MemberBalance>,
    roleLabel: String,
    currentUserId: String,
    currency: CurrencyOption,
    onMemberClick: (MemberBalance) -> Unit,
    onPayClick: (MemberBalance) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderLight),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            balances.forEachIndexed { index, balance ->
                val isMe = balance.member.userId == currentUserId
                val net = balance.netBalance
                val eps = currency.settlementEpsilon
                val amountText = when {
                    net > eps -> "+${formatMoney(net, currency, strings.language)}"
                    net < -eps -> "-${formatMoney(abs(net), currency, strings.language)}"
                    else -> formatMoney(0.0, currency, strings.language)
                }
                val amountColor = when {
                    net > eps -> PositiveGreen
                    net < -eps -> NegativeRed
                    else -> TextSecondaryLight
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMemberClick(balance) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = balance.member.displayName,
                        avatarData = balance.member.avatarData,
                        size = 46.dp,
                        showOnlineDot = isMe || balance.member.activeNow,
                        isOnline = isMe
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isMe) strings.youLabel else balance.member.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondaryLight
                        )
                    }
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.5.sp,
                            fontFeatureSettings = TabularNumericFeatures
                        ),
                        color = amountColor
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onPayClick(balance) },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("pay_button_${balance.member.userId}")
                    ) {
                        Text(
                            text = strings.payBtn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (index < balances.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = DividerLight
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryBottomGradientBar(
    myTotalShare: Double,
    myNetBalance: Double,
    currency: CurrencyOption,
    onCopySummaryClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val eps = currency.settlementEpsilon
    val valueText = when {
        myNetBalance > eps -> "+${formatMoney(myNetBalance, currency, strings.language)}"
        myNetBalance < -eps -> "-${formatMoney(abs(myNetBalance), currency, strings.language)}"
        else -> formatMoney(0.0, currency, strings.language)
    }
    val statusText = when {
        myNetBalance > eps -> strings.statusYouWillReceive
        myNetBalance < -eps -> strings.statusYouHaveToPay
        else -> strings.statusDebtFree
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(WhatsAppTealGreen, WhatsAppDarkGreen)
                    )
                )
                .clickable(onClick = onCopySummaryClick)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("summary_purple_bottom_bar")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.totalSplitPerPersonLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatMoney(myTotalShare, currency, strings.language),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            fontFeatureSettings = TabularNumericFeatures
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = strings.perPersonUnit,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(48.dp)
                        .background(Color.White.copy(alpha = 0.32f))
                )

                val netAccentColor = when {
                    myNetBalance > eps -> PositiveGreen
                    myNetBalance < -eps -> NegativeRed
                    else -> Color.White
                }
                val netStatusColor = when {
                    myNetBalance > eps -> Color(0xFFB9F6CA)
                    myNetBalance < -eps -> Color(0xFFFFD6D6)
                    else -> Color.White.copy(alpha = 0.92f)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.yourCurrentValueLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(4.dp))
                    if (myNetBalance > eps || myNetBalance < -eps) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White
                        ) {
                            Text(
                                text = valueText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    fontFeatureSettings = TabularNumericFeatures
                                ),
                                color = netAccentColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                fontFeatureSettings = TabularNumericFeatures
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = netStatusColor
                    )
                }

                Spacer(Modifier.width(6.dp))

                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = strings.copySummaryDesc,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
private fun BillTotalBottomArea(
    totalSpent: Double,
    memberCount: Int,
    myNetBalance: Double,
    lastUpdatedMillis: Long,
    currency: CurrencyOption,
    onAddExpenseClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val updatedTimeText = remember(lastUpdatedMillis) {
        if (lastUpdatedMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastUpdatedMillis))
        } else {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        }
    }
    val eps = currency.settlementEpsilon
    val dueValueText = when {
        myNetBalance < -eps -> "-${formatMoney(abs(myNetBalance), currency, strings.language)}"
        myNetBalance > eps -> "+${formatMoney(myNetBalance, currency, strings.language)}"
        else -> formatMoney(0.0, currency, strings.language)
    }
    val dueSubLabel = when {
        myNetBalance < -eps -> strings.dueStatusToPay
        myNetBalance > eps -> strings.dueStatusToReceive
        else -> strings.dueStatusSettled
    }
    val dueValueColor = when {
        myNetBalance < -eps -> NegativeRed
        myNetBalance > eps -> PositiveGreen
        else -> TextPrimaryLight
    }
    val dueAccentColor = when {
        myNetBalance < -eps -> NegativeRed
        myNetBalance > eps -> PositiveGreen
        else -> WhatsAppEmerald
    }
    val dueIconBg = when {
        myNetBalance < -eps -> NegativeRed.copy(alpha = 0.12f)
        myNetBalance > eps -> PositiveGreen.copy(alpha = 0.12f)
        else -> WhatsAppMintBubble.copy(alpha = 0.72f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onAddExpenseClick,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.6.dp, WhatsAppEmerald),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = WhatsAppEmerald
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(50.dp)
                .testTag("add_expense_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.addExpenseCta,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(WhatsAppTealGreen, WhatsAppDarkGreen)
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("current_summary_bottom_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.currentSummaryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Group,
                                    contentDescription = strings.totalPeopleLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.peopleCount(memberCount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = TabularNumericFeatures
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.lastUpdated(updatedTimeText),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CurrentSummaryMiniCard(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        label = strings.totalAmountLabel,
                        value = formatMoney(totalSpent, currency, strings.language),
                        subLabel = null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CurrentSummaryMiniCard(
                        icon = Icons.Outlined.MonetizationOn,
                        label = strings.yourCurrentDueLabel,
                        value = dueValueText,
                        subLabel = dueSubLabel,
                        valueColor = dueValueColor,
                        subLabelColor = dueAccentColor,
                        iconTint = dueAccentColor,
                        iconBg = dueIconBg,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("your_current_due_card")
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrentSummaryMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    subLabel: String?,
    valueColor: Color = TextPrimaryLight,
    subLabelColor: Color = WhatsAppEmerald,
    iconTint: Color = WhatsAppEmerald,
    iconBg: Color = WhatsAppMintBubble.copy(alpha = 0.72f),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextSecondaryLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.5.sp,
                        fontFeatureSettings = TabularNumericFeatures
                    ),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = subLabelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpensesGroupedCard(
    expenses: List<Expense>,
    memberLookup: Map<String, GroupMember>,
    currentUserId: String,
    currency: CurrencyOption,
    onCardClick: (Expense) -> Unit,
    onReceiptClick: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderLight),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            expenses.forEachIndexed { index, expense ->
                val payerAvatar = memberLookup[expense.paidByUid]?.avatarData
                    ?: expense.paidByAvatarData
                val isCurrentUserPayer = expense.paidByUid == currentUserId

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCardClick(expense) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("expense_card_${expense.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = expense.paidByName,
                        avatarData = payerAvatar,
                        size = 46.dp
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isCurrentUserPayer) strings.youLabel else expense.paidByName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = expense.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondaryLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.formatRelativeTime(expense.createdAt)} • ${strings.peopleCount(expense.participantUids.size)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = TextMutedLight
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "+${formatMoney(expense.amount, currency, strings.language)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.5.sp,
                                    fontFeatureSettings = TabularNumericFeatures
                                ),
                                color = WhatsAppEmerald
                            )

                            val receipt = expense.receiptData
                            if (!receipt.isNullOrBlank()) {
                                ReceiptImagePreview(
                                    receiptData = receipt,
                                    contentDescription = "${strings.receiptThumbDesc} ${expense.description}",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, CardBorderLight, RoundedCornerShape(10.dp))
                                        .clickable { onReceiptClick(receipt, expense.description) }
                                        .testTag("expense_receipt_thumb_${expense.id}")
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = strings.viewExpenseDetailDesc,
                            tint = TextMutedLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (index < expenses.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = DividerLight
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyExpensesCard() {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = null,
                tint = WhatsAppEmerald.copy(alpha = 0.8f),
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = strings.emptyExpensesTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimaryLight
            )
            Text(
                text = strings.emptyExpensesSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight
            )
        }
    }
}

@Composable
private fun SettlementTransferCard(
    transfer: SettlementTransfer,
    currentUserId: String,
    currency: CurrencyOption
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                UserAvatar(
                    displayName = transfer.from.displayName,
                    avatarData = transfer.from.avatarData,
                    size = 36.dp
                )
                Text(
                    text = if (transfer.from.userId == currentUserId) strings.youLabel else transfer.from.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = strings.transferToDesc,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                UserAvatar(
                    displayName = transfer.to.displayName,
                    avatarData = transfer.to.avatarData,
                    size = 36.dp
                )
                Text(
                    text = if (transfer.to.userId == currentUserId) strings.youLabel else transfer.to.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = formatMoney(transfer.amount, currency, strings.language),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
