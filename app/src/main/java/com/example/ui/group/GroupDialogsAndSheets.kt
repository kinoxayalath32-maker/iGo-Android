package com.example.ui.group

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.MemberBalance
import com.example.data.model.SettlementRequest
import com.example.data.model.SplitCalculator
import com.example.data.model.formatMoney
import com.example.ui.components.GroupAvatar
import com.example.ui.components.ReceiptImagePreview
import com.example.ui.components.UserAvatar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SoftMintSurface
import com.example.ui.theme.TabularNumericFeatures
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.WhatsAppEmerald
import com.example.ui.theme.WhatsAppMintBubble
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailSheet(
    expense: Expense,
    currency: CurrencyOption,
    members: List<GroupMember>,
    canDelete: Boolean,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onOpenReceipt: (String, String) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val memberLookup = remember(members) { members.associateBy { it.userId } }
    val participants = remember(expense.participantUids, memberLookup, strings.roleMemberFull) {
        expense.participantUids.distinct().map { uid ->
            memberLookup[uid] ?: GroupMember(userId = uid, displayName = strings.roleMemberFull)
        }
    }
    val allocationByUid = remember(expense, currency) {
        val saved = expense.allocations
        if (saved.isNotEmpty()) {
            saved.associateBy { it.userId }
        } else if (expense.participantUids.isNotEmpty() && expense.amount > 0.0) {
            SplitCalculator.allocateBill(
                amount = expense.amount,
                currency = currency,
                participantUids = expense.participantUids,
                calculatedAt = expense.createdAt
            ).allocations.associateBy { it.userId }
        } else {
            emptyMap()
        }
    }
    val baseShare = remember(allocationByUid, expense.amount, participants.size) {
        allocationByUid.values.minOfOrNull { it.allocatedAmount }
            ?: if (participants.isNotEmpty()) expense.amount / participants.size.toDouble() else 0.0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.description,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.formatFullTimestamp(expense.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = formatMoney(expense.amount, currency, strings.language),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    displayName = expense.paidByName,
                    avatarData = memberLookup[expense.paidByUid]?.avatarData ?: expense.paidByAvatarData,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.expenseDetailPaidBy,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = expense.paidByName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = strings.eachAmount(formatMoney(baseShare, currency, strings.language)),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.expenseDetailParticipantsCount(participants.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                participants.forEach { member ->
                    val alloc = allocationByUid[member.userId]
                    val memberShare = alloc?.allocatedAmount ?: baseShare
                    val hasRemainder = (alloc?.remainderUnits ?: 0) > 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            UserAvatar(
                                displayName = member.displayName,
                                avatarData = member.avatarData,
                                size = 34.dp
                            )
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasRemainder) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = WhatsAppMintBubble
                                ) {
                                    Text(
                                        text = strings.remainderAdjustedTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WhatsAppEmerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatMoney(memberShare, currency, strings.language),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TabularNumericFeatures
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val receipt = expense.receiptData
            if (!receipt.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.expenseDetailReceiptTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenReceipt(receipt, expense.description) }
                            .testTag("expense_detail_receipt_image")
                    ) {
                        ReceiptImagePreview(
                            receiptData = receipt,
                            contentDescription = "${strings.receiptThumbDesc} ${expense.description}",
                            modifier = Modifier.matchParentSize()
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.72f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomIn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.viewFullImageBtn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("close_expense_detail_button")
                ) {
                    Text(strings.closeBtnShort, fontWeight = FontWeight.Bold)
                }

                if (canDelete) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isMutating,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("delete_expense_button")
                    ) {
                        if (isMutating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.deleteExpenseBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteExpenseConfirmTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    strings.deleteExpenseConfirmText(
                        expense.description,
                        formatMoney(expense.amount, currency, strings.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteExpense(expense.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text(strings.deleteExpenseBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancelBtn, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    memberBalance: MemberBalance,
    isCurrentUser: Boolean,
    currency: CurrencyOption,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val member = memberBalance.member

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            UserAvatar(
                displayName = member.displayName,
                avatarData = member.avatarData,
                size = 82.dp,
                showOnlineDot = true,
                isOnline = member.activeNow || isCurrentUser
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isCurrentUser) "${member.displayName} (${strings.youLabel})" else member.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "User ID: ${member.shortId} • ${if (member.role == "OWNER") strings.roleOwnerFull else strings.roleMemberFull}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MemberStatBox(
                    label = strings.statTotalPaid,
                    value = formatMoney(memberBalance.totalPaid, currency, strings.language),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                MemberStatBox(
                    label = strings.statTotalShare,
                    value = formatMoney(memberBalance.totalShare, currency, strings.language),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            val eps = currency.settlementEpsilon
            val net = memberBalance.netBalance
            val netLabel = when {
                net > eps -> strings.statNetReceive
                net < -eps -> strings.statNetPay
                else -> strings.statNetSettled
            }
            val netColor = when {
                net > eps -> WhatsAppEmerald
                net < -eps -> NegativeRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            MemberStatBox(
                label = netLabel,
                value = (if (net > eps) "+" else if (net < -eps) "-" else "") +
                    formatMoney(abs(net), currency, strings.language),
                valueColor = netColor,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MemberStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllMembersSheet(
    members: List<GroupMember>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onRemoveMember: (String) -> Unit,
    onMemberClick: (GroupMember) -> Unit,
    onAddFriendClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.allMembersTitle} (${strings.membersCount(members.size)})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onAddFriendClick != null) {
                    TextButton(
                        onClick = onAddFriendClick,
                        modifier = Modifier.testTag("sheet_add_friend_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.addFriendMenu,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(members, key = { it.userId }) { member ->
                    val isMe = member.userId == currentUserId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable { onMemberClick(member) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(
                            displayName = member.displayName,
                            avatarData = member.avatarData,
                            size = 44.dp,
                            showOnlineDot = true,
                            isOnline = member.activeNow || isMe
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${member.displayName} (${strings.youLabel})" else member.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ID: ${member.shortId}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (member.role == "OWNER") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = strings.roleOwnerShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (!isMe) {
                            IconButton(
                                onClick = { onRemoveMember(member.userId) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = strings.removeMemberDesc,
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddFriendMemberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var friendName by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addMemberDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.addMemberDialogSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = friendName,
                    onValueChange = {
                        if (it.length <= 50) {
                            friendName = it
                            nameError = false
                        }
                    },
                    label = { Text(strings.memberNameLabel) },
                    placeholder = { Text(strings.memberNameHint) },
                    singleLine = true,
                    isError = nameError,
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_friend_name_input")
                )
                if (nameError) {
                    Text(
                        text = strings.errEmptyFriendName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = friendName.trim()
                    if (trimmed.isEmpty()) {
                        nameError = true
                    } else {
                        onConfirm(trimmed)
                    }
                },
                modifier = Modifier.testTag("confirm_add_friend_button")
            ) {
                Text(strings.addBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun GroupDetailsDialog(
    group: Group,
    isOwner: Boolean,
    isMutating: Boolean,
    onCopyGroupCode: (String) -> Unit,
    onDismiss: () -> Unit,
    onUpdateGroup: (String, CurrencyOption, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    var editName by rememberSaveable(group.id) { mutableStateOf(group.name) }
    var editCurrency by rememberSaveable(group.id) { mutableStateOf(group.currencyOption) }
    var editAvatarData by rememberSaveable(group.id) { mutableStateOf(group.avatarData) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    val code = group.groupCode

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val compressed = ImageUtils.compressUriToDataUri(
                    context = context,
                    uri = uri,
                    maxDimension = 512,
                    maxBase64Length = 180_000
                )
                isProcessingPhoto = false
                if (compressed != null) {
                    editAvatarData = compressed
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.groupDetailsTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (isOwner && !isProcessingPhoto) {
                                    Modifier.clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                } else Modifier
                            )
                            .testTag("group_details_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        GroupAvatar(
                            groupName = editName.ifBlank { group.name },
                            avatarData = editAvatarData,
                            size = 72.dp
                        )
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else if (isOwner) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(WhatsAppEmerald)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = strings.changeGroupPhotoBtn,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (isOwner) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessingPhoto && !isMutating
                            ) {
                                Text(
                                    text = if (editAvatarData.isNullOrBlank()) strings.chooseGroupPhotoBtn else strings.changeGroupPhotoBtn,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (!editAvatarData.isNullOrBlank()) {
                                TextButton(
                                    onClick = { editAvatarData = null },
                                    enabled = !isProcessingPhoto && !isMutating
                                ) {
                                    Text(
                                        text = strings.removeGroupPhotoBtn,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.groupIdLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = code,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(onClick = { onCopyGroupCode(code) }) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = strings.copyGroupCodeDesc,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (group.hasPassword) Icons.Filled.Lock else Icons.Filled.Public,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (group.hasPassword) strings.groupHasPasswordText else strings.groupOpenText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isOwner) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 60) editName = it },
                        label = { Text(strings.groupNameLabel) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyOption.entries.forEach { opt ->
                            FilterChip(
                                selected = editCurrency == opt,
                                onClick = { editCurrency = opt },
                                label = {
                                    Text(
                                        text = opt.localizedSymbol(strings.language),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isOwner) {
                Button(
                    onClick = { onUpdateGroup(editName, editCurrency, editAvatarData) },
                    enabled = !isMutating && !isProcessingPhoto && editName.isNotBlank()
                ) {
                    Text(strings.saveEditsBtn, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(strings.closeBtnShort, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (isOwner) {
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelBtn, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaySettlementSheet(
    targetBalance: MemberBalance,
    allBalances: List<MemberBalance>,
    currentUserId: String,
    currency: CurrencyOption,
    isMutating: Boolean,
    isOfflineTrial: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (
        fromMember: GroupMember,
        toMember: GroupMember,
        amountText: String,
        receiptData: String?,
        note: String,
        autoApprove: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val eps = currency.settlementEpsilon

    val members = remember(allBalances) { allBalances.map { it.member } }
    val defaultPair = remember(targetBalance, allBalances, currentUserId, eps) {
        val target = targetBalance.member
        val creditors = allBalances.filter { it.netBalance > eps && it.member.userId != target.userId }
        val debtors = allBalances.filter { it.netBalance < -eps && it.member.userId != target.userId }
        when {
            targetBalance.netBalance < -eps -> {
                val receiver = creditors.firstOrNull { it.member.userId == currentUserId }?.member
                    ?: creditors.maxByOrNull { it.netBalance }?.member
                    ?: members.firstOrNull { it.userId != target.userId }
                    ?: target
                target to receiver
            }
            targetBalance.netBalance > eps -> {
                val payer = debtors.firstOrNull { it.member.userId == currentUserId }?.member
                    ?: debtors.minByOrNull { it.netBalance }?.member
                    ?: members.firstOrNull { it.userId != target.userId }
                    ?: target
                payer to target
            }
            else -> {
                val me = members.firstOrNull { it.userId == currentUserId } ?: target
                val other = if (target.userId != me.userId) {
                    target
                } else {
                    members.firstOrNull { it.userId != me.userId } ?: target
                }
                me to other
            }
        }
    }

    var fromUid by rememberSaveable(targetBalance.member.userId) { mutableStateOf(defaultPair.first.userId) }
    var toUid by rememberSaveable(targetBalance.member.userId) { mutableStateOf(defaultPair.second.userId) }
    var showRoutePicker by rememberSaveable { mutableStateOf(false) }

    val suggestedAmount = remember(targetBalance, currency, eps) {
        val raw = abs(targetBalance.netBalance)
        if (raw <= eps) ""
        else if (currency == CurrencyOption.LAK || abs(raw - raw.roundToLong()) < eps) {
            raw.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.2f", raw)
        }
    }

    var amountText by rememberSaveable(targetBalance.member.userId) { mutableStateOf(suggestedAmount) }
    var note by rememberSaveable { mutableStateOf("") }
    var receiptData by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingImage = true
                val compressed = ImageUtils.compressUriToDataUri(context, uri, 900, 480_000)
                isProcessingImage = false
                if (compressed != null) receiptData = compressed
                else localError = strings.readSlipError
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                isProcessingImage = true
                val compressed = ImageUtils.compressUriToDataUri(context, uri, 900, 480_000)
                isProcessingImage = false
                if (compressed != null) receiptData = compressed
                else localError = strings.cameraSlipError
            }
        }
    }

    val fromMember = members.firstOrNull { it.userId == fromUid }
    val toMember = members.firstOrNull { it.userId == toUid }
    val localizedSymbol = currency.localizedSymbol(strings.language)

    val targetMember = targetBalance.member
    val targetNet = targetBalance.netBalance
    val targetRoleText = when {
        targetNet > eps -> strings.roleCreditor
        targetNet < -eps -> strings.roleDebtor
        else -> strings.roleDebtFree
    }
    val targetNetText = when {
        targetNet > eps -> "+${formatMoney(targetNet, currency, strings.language)}"
        targetNet < -eps -> "-${formatMoney(abs(targetNet), currency, strings.language)}"
        else -> formatMoney(0.0, currency, strings.language)
    }
    val targetNetColor = when {
        targetNet > eps -> PositiveGreen
        targetNet < -eps -> NegativeRed
        else -> TextSecondaryLight
    }
    val totalDebtDisplay = if (targetNet < -eps) {
        formatMoney(abs(targetNet), currency, strings.language)
    } else if (targetNet > eps) {
        formatMoney(targetNet, currency, strings.language)
    } else {
        formatMoney(0.0, currency, strings.language)
    }

    val canAutoApprove = isOfflineTrial || toMember?.userId == currentUserId

    val validateAndSend = { autoApprove: Boolean ->
        val parsed = amountText.replace(",", "").trim().toDoubleOrNull()
        val effectiveAutoApprove = autoApprove && canAutoApprove
        when {
            fromMember == null || toMember == null -> localError = strings.selectFromAndToError
            fromMember.userId == toMember.userId -> localError = strings.errSamePayerReceiver
            parsed == null || parsed <= 0.0 -> localError = strings.errInvalidAmount
            else -> onSubmit(fromMember, toMember, amountText, receiptData, note, effectiveAutoApprove)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = strings.debtReleaseTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_settlement_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.closeBtnShort
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { validateAndSend(false) },
                            enabled = !isMutating && !isProcessingImage && members.size >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .height(54.dp)
                                .testTag("submit_settlement_request_button")
                        ) {
                            if (isMutating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = strings.submitDebtReleaseRequestBtn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        if (members.size >= 2 && canAutoApprove) {
                            TextButton(
                                onClick = { validateAndSend(true) },
                                enabled = !isMutating && !isProcessingImage,
                                modifier = Modifier.testTag("approve_settlement_now_button")
                            ) {
                                Text(
                                    text = strings.settleImmediatelyBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WhatsAppEmerald
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 1. Target Member Summary Card (matching mockup)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CardBorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = targetMember.displayName,
                                    avatarData = targetMember.avatarData,
                                    size = 50.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (targetMember.userId == currentUserId) {
                                            "${targetMember.displayName} (${strings.youLabel})"
                                        } else {
                                            targetMember.displayName
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = targetRoleText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = targetNetText,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        fontFeatureSettings = TabularNumericFeatures
                                    ),
                                    color = targetNetColor
                                )
                            }

                            if (members.size >= 2) {
                                HorizontalDivider(color = CardBorderLight.copy(alpha = 0.7f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showRoutePicker = !showRoutePicker }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (fromMember?.userId == currentUserId) strings.youLabel else (fromMember?.displayName ?: "-"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = WhatsAppEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (toMember?.userId == currentUserId) strings.youLabel else (toMember?.displayName ?: "-"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = WhatsAppEmerald
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = strings.changeRouteBtn,
                                            tint = WhatsAppEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.changeRouteBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = WhatsAppEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (members.size < 2) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.needTwoMembersMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        if (showRoutePicker) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, CardBorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.fromMemberLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(members, key = { "from_${it.userId}" }) { m ->
                                            val selected = m.userId == fromUid
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) WhatsAppMintBubble else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                border = if (selected) BorderStroke(1.5.dp, WhatsAppEmerald) else null,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        fromUid = m.userId
                                                        localError = null
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    UserAvatar(m.displayName, m.avatarData, size = 24.dp)
                                                    Text(
                                                        text = if (m.userId == currentUserId) strings.youLabel else m.displayName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = strings.toMemberLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(members, key = { "to_${it.userId}" }) { m ->
                                            val selected = m.userId == toUid
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) WhatsAppMintBubble else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                border = if (selected) BorderStroke(1.5.dp, WhatsAppEmerald) else null,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        toUid = m.userId
                                                        localError = null
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    UserAvatar(m.displayName, m.avatarData, size = 24.dp)
                                                    Text(
                                                        text = if (m.userId == currentUserId) strings.youLabel else m.displayName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Amount to be Paid Section
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.amountToBePaidLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
                                        amountText = filtered
                                        localError = null
                                    }
                                },
                                placeholder = { Text(strings.enterAmountHint) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TabularNumericFeatures
                                ),
                                suffix = {
                                    Text(
                                        text = localizedSymbol,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settlement_amount_input")
                            )
                            Text(
                                text = "${strings.totalDebtPrefix}: $totalDebtDisplay",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = NumericFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable(enabled = abs(targetNet) > eps) {
                                    if (suggestedAmount.isNotBlank()) {
                                        amountText = suggestedAmount
                                        localError = null
                                    }
                                }
                            )
                        }

                        // 3. Attach Transfer Slip (Optional) Dashed Box (WhatsApp Green)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.attachTransferSlipOptionalLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = {
                                        val uri = ImageUtils.createCameraReceiptUri(context)
                                        pendingCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    },
                                    enabled = !isProcessingImage && !isMutating
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = strings.takeSlipBtn,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.takeSlipBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = WhatsAppEmerald
                                    )
                                }
                            }

                            if (isProcessingImage) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SoftMintSurface.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = WhatsAppEmerald)
                                }
                            } else if (!receiptData.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(175.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.5.dp, WhatsAppEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                ) {
                                    ReceiptImagePreview(
                                        receiptData = receiptData!!,
                                        contentDescription = strings.pickSlipBtn,
                                        modifier = Modifier.matchParentSize()
                                    )
                                    IconButton(
                                        onClick = { receiptData = null },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.errorContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = strings.removePhotoBtn,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(155.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SoftMintSurface.copy(alpha = 0.55f))
                                        .clickable {
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("pick_slip_dropzone"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        val strokeWidth = 1.5.dp.toPx()
                                        val radius = 16.dp.toPx()
                                        drawRoundRect(
                                            color = WhatsAppEmerald.copy(alpha = 0.65f),
                                            cornerRadius = CornerRadius(radius, radius),
                                            style = Stroke(
                                                width = strokeWidth,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                            )
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(WhatsAppMintBubble),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PhotoLibrary,
                                                contentDescription = strings.pickSlipBtn,
                                                tint = WhatsAppEmerald,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Text(
                                            text = strings.tapToAttachPhotoTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = strings.supportedImageFormatsHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Remarks (Optional) Section
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.remarksOptionalLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = note,
                                onValueChange = { if (it.length <= 100) note = it },
                                placeholder = { Text(strings.remarksHint) },
                                minLines = 3,
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "${note.length}/100",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = NumericFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (localError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = localError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementRequestsSheet(
    requests: List<SettlementRequest>,
    currentUserId: String,
    currency: CurrencyOption,
    isMutating: Boolean,
    isOfflineTrial: Boolean = false,
    onDismiss: () -> Unit,
    onOpenReceipt: (String, String) -> Unit,
    onRespond: (requestId: String, approve: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${strings.newDebtReliefTitle} (${requests.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (requests.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noPendingRequestsMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(requests, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatar(req.fromName, req.fromAvatarData, size = 34.dp)
                                        Text(
                                            text = if (req.fromUid == currentUserId) strings.youLabel else req.fromName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = strings.transferToDesc,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        UserAvatar(req.toName, req.toAvatarData, size = 34.dp)
                                        Text(
                                            text = if (req.toUid == currentUserId) strings.youLabel else req.toName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = formatMoney(req.amount, currency, strings.language),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = NumericFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = WhatsAppEmerald
                                    )
                                }

                                Text(
                                    text = strings.formatRelativeTime(req.createdAt) +
                                        if (req.note.isNotBlank()) " • ${req.note}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!req.receiptData.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onOpenReceipt(
                                                    req.receiptData,
                                                    "${strings.transferSlipTitlePrefix} ${req.fromName}"
                                                )
                                            }
                                    ) {
                                        ReceiptImagePreview(
                                            receiptData = req.receiptData,
                                            contentDescription = strings.pickSlipBtn,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                }

                                val canRespond = isOfflineTrial || req.toUid == currentUserId
                                if (canRespond) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onRespond(req.id, false) },
                                            enabled = !isMutating,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("reject_settlement_${req.id}")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.rejectBtn, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { onRespond(req.id, true) },
                                            enabled = !isMutating,
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .testTag("approve_settlement_${req.id}")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.approveSettlementBtn, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("waiting_recipient_${req.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.HourglassEmpty,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = strings.waitingRecipientApproval(req.toName),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
