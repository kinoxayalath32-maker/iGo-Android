package com.example.ui.group

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyOption
import com.example.data.model.GroupMember
import com.example.data.model.formatMoney
import com.example.ui.components.FullScreenReceiptDialog
import com.example.ui.components.ReceiptImagePreview
import com.example.ui.components.UserAvatar
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DividerLight
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.SoftMintSurface
import com.example.ui.theme.TabularNumericFeatures
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.WhatsAppEmerald
import com.example.ui.theme.WhatsAppMintBubble
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    members: List<GroupMember>,
    currency: CurrencyOption,
    currentUserId: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: (
        description: String,
        amountText: String,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current

    var description by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedPayerUid by rememberSaveable { mutableStateOf(currentUserId) }
    var selectedParticipantUids by remember(members) {
        mutableStateOf(members.map { it.userId }.toSet())
    }
    var receiptData by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showSelectMembers by rememberSaveable { mutableStateOf(false) }
    var showReceiptViewer by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingImage = true
                localError = null
                val compressed = ImageUtils.compressUriToDataUri(
                    context = context,
                    uri = uri,
                    maxDimension = 900,
                    maxBase64Length = 520_000
                )
                isProcessingImage = false
                if (compressed != null) {
                    receiptData = compressed
                } else {
                    localError = strings.readReceiptError
                }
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
                localError = null
                val compressed = ImageUtils.compressUriToDataUri(
                    context = context,
                    uri = uri,
                    maxDimension = 900,
                    maxBase64Length = 520_000
                )
                isProcessingImage = false
                if (compressed != null) {
                    receiptData = compressed
                } else {
                    localError = strings.cameraReceiptError
                }
            }
        }
    }

    if (showSelectMembers) {
        SelectMembersScreen(
            members = members,
            initialSelectedUids = selectedParticipantUids,
            selectedPayerUid = selectedPayerUid,
            currentUserId = currentUserId,
            onClose = { showSelectMembers = false },
            onConfirm = { newSelection ->
                selectedParticipantUids = newSelection
                showSelectMembers = false
            }
        )
        return
    }

    BackHandler { onCancel() }

    val payerMember = members.firstOrNull { it.userId == selectedPayerUid }
        ?: members.firstOrNull()
    val rawError = localError ?: errorMessage
    val displayedError = rawError?.let { strings.translateMessage(it) }
    val localizedCurrencySymbol = currency.localizedSymbol(strings.language)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.addExpenseCta,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("add_expense_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backDesc
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showSelectMembers = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("select_friend_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${strings.selectFriendBtn} (${selectedParticipantUids.size}/${members.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            val previewAmount = amountText.replace(",", "").trim().toDoubleOrNull()
            val participantCount = selectedParticipantUids.size
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (displayedError != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = displayedError,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    } else if (previewAmount != null && previewAmount > 0.0 && participantCount > 0) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = SoftMintSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderLight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.splitAmongWithPayer(participantCount, payerMember?.displayName ?: "-"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = strings.eachAmount(
                                        formatMoney(
                                            amount = previewAmount / participantCount.toDouble(),
                                            currency = currency,
                                            language = strings.language
                                        )
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = TabularNumericFeatures
                                    ),
                                    color = WhatsAppEmerald
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val trimmedDesc = description.trim()
                            val parsedAmt = amountText.replace(",", "").trim().toDoubleOrNull()
                            when {
                                trimmedDesc.isEmpty() -> {
                                    localError = AppErrorCodes.EMPTY_EXPENSE_DESC
                                }
                                parsedAmt == null || parsedAmt <= 0.0 -> {
                                    localError = AppErrorCodes.INVALID_AMOUNT
                                }
                                selectedParticipantUids.isEmpty() -> {
                                    localError = AppErrorCodes.EMPTY_PARTICIPANTS
                                }
                                payerMember == null -> {
                                    localError = strings.noPayerFoundError
                                }
                                else -> {
                                    localError = null
                                    onConfirm(
                                        trimmedDesc,
                                        amountText,
                                        payerMember,
                                        selectedParticipantUids.toList(),
                                        receiptData
                                    )
                                }
                            }
                        },
                        enabled = !isSubmitting && !isProcessingImage,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(54.dp)
                            .testTag("confirm_add_expense_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = strings.confirmBtn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 1: Bill Details (Description + Amount)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderLight),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(WhatsAppMintBubble.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = WhatsAppEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = strings.billDetailsSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryLight
                            )
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                if (it.length <= 120) {
                                    description = it
                                    localError = null
                                    onClearError()
                                }
                            },
                            label = { Text(strings.paymentDescriptionLabel, fontWeight = FontWeight.Medium) },
                            placeholder = { Text(strings.paymentDescriptionHint) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_description_input")
                        )

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
                                    amountText = filtered
                                    localError = null
                                    onClearError()
                                }
                            },
                            label = { Text("${strings.amountLabel} ($localizedCurrencySymbol)", fontWeight = FontWeight.Medium) },
                            placeholder = { Text("0") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                fontFeatureSettings = TabularNumericFeatures
                            ),
                            suffix = {
                                Text(
                                    text = localizedCurrencySymbol,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WhatsAppEmerald
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_amount_input")
                        )
                    }
                }

                // Card 2: Payer & Split Participants
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderLight),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(WhatsAppMintBubble.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = WhatsAppEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = strings.whoPaidAndSplitSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryLight
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.paidByLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondaryLight
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(members, key = { it.userId }) { member ->
                                    val isSelected = member.userId == (payerMember?.userId ?: "")
                                    val isMe = member.userId == currentUserId
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedPayerUid = member.userId }
                                            .testTag("payer_chip_${member.userId}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) WhatsAppEmerald else CardBorderLight
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            UserAvatar(
                                                displayName = member.displayName,
                                                avatarData = member.avatarData,
                                                size = 26.dp
                                            )
                                            Text(
                                                text = if (isMe) "${member.displayName} (${strings.youLabel})" else member.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    TextPrimaryLight
                                                }
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = WhatsAppEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = DividerLight)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showSelectMembers = true }
                                .padding(vertical = 4.dp)
                                .testTag("participants_summary_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = strings.participantsCardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondaryLight
                                )
                                Text(
                                    text = "${strings.participantsLabel}: ${selectedParticipantUids.size} / ${members.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TabularNumericFeatures
                                    ),
                                    color = WhatsAppEmerald
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                                    members.filter { it.userId in selectedParticipantUids }
                                        .take(4)
                                        .forEach { member ->
                                            UserAvatar(
                                                displayName = member.displayName,
                                                avatarData = member.avatarData,
                                                size = 30.dp,
                                                borderColor = MaterialTheme.colorScheme.surface
                                            )
                                        }
                                }
                                Text(
                                    text = strings.editActionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WhatsAppEmerald
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = strings.selectFriendBtn,
                                    tint = WhatsAppEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Attach Receipt / Payment Voucher
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderLight),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(WhatsAppMintBubble.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Receipt,
                                    contentDescription = null,
                                    tint = WhatsAppEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = strings.attachReceiptLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryLight
                            )
                        }

                        if (isProcessingImage) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (!receiptData.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showReceiptViewer = true }
                                    .testTag("attached_receipt_preview")
                            ) {
                                ReceiptImagePreview(
                                    receiptData = receiptData!!,
                                    contentDescription = strings.selectedReceiptTitle,
                                    modifier = Modifier.matchParentSize()
                                )
                                IconButton(
                                    onClick = { receiptData = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .testTag("remove_receipt_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = strings.removePhotoBtn,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { receiptData = null },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.testTag("remove_receipt_text_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.removePhotoBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val uri = ImageUtils.createCameraReceiptUri(context)
                                        pendingCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("take_receipt_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.takePhotoBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                FilledTonalButton(
                                    onClick = {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_receipt_gallery_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.galleryBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (receiptData.isNullOrBlank() && !isProcessingImage) {
                    Text(
                        text = strings.skipReceiptHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showReceiptViewer && !receiptData.isNullOrBlank()) {
        FullScreenReceiptDialog(
            receiptData = receiptData!!,
            title = description.ifBlank { strings.selectedReceiptTitle },
            onDismiss = { showReceiptViewer = false }
        )
    }
}
