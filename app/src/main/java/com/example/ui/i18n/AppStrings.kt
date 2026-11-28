package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.CurrencyOption
import com.example.data.model.SettlementTransfer
import com.example.data.model.formatMoney
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String
) {
    TH("TH", "ไทย", "ไทย"),
    LO("LO", "ລາວ", "ລາວ"),
    EN("EN", "English", "EN");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: TH
    }
}

object AppErrorCodes {
    const val PREFIX = "APP_ERR:"
    const val LOAD_USER_FAILED = "${PREFIX}LOAD_USER_FAILED"
    const val LOAD_GROUPS_FAILED = "${PREFIX}LOAD_GROUPS_FAILED"
    const val EMPTY_NAME = "${PREFIX}EMPTY_NAME"
    const val SAVE_FAILED = "${PREFIX}SAVE_FAILED"
    const val INVALID_GROUP_CODE = "${PREFIX}INVALID_GROUP_CODE"
    const val GROUP_NOT_FOUND = "${PREFIX}GROUP_NOT_FOUND"
    const val JOIN_GROUP_FAILED = "${PREFIX}JOIN_GROUP_FAILED"
    const val EMPTY_PASSWORD = "${PREFIX}EMPTY_PASSWORD"
    const val WRONG_PASSWORD = "${PREFIX}WRONG_PASSWORD"
    const val GENERATE_CODE_FAILED = "${PREFIX}GENERATE_CODE_FAILED"
    const val EMPTY_GROUP_NAME = "${PREFIX}EMPTY_GROUP_NAME"
    const val CREATE_GROUP_FAILED = "${PREFIX}CREATE_GROUP_FAILED"
    const val CODE_ALREADY_USED = "${PREFIX}CODE_ALREADY_USED"
    const val GROUP_DELETED_OR_NOT_FOUND = "${PREFIX}GROUP_DELETED_OR_NOT_FOUND"
    const val LOAD_GROUP_FAILED = "${PREFIX}LOAD_GROUP_FAILED"
    const val EMPTY_FRIEND_NAME = "${PREFIX}EMPTY_FRIEND_NAME"
    const val ADD_MEMBER_FAILED = "${PREFIX}ADD_MEMBER_FAILED"
    const val EMPTY_EXPENSE_DESC = "${PREFIX}EMPTY_EXPENSE_DESC"
    const val INVALID_AMOUNT = "${PREFIX}INVALID_AMOUNT"
    const val EMPTY_PARTICIPANTS = "${PREFIX}EMPTY_PARTICIPANTS"
    const val SAVE_EXPENSE_FAILED = "${PREFIX}SAVE_EXPENSE_FAILED"
    const val DELETE_EXPENSE_FAILED = "${PREFIX}DELETE_EXPENSE_FAILED"
    const val UPDATE_GROUP_FAILED = "${PREFIX}UPDATE_GROUP_FAILED"
    const val LEAVE_GROUP_FAILED = "${PREFIX}LEAVE_GROUP_FAILED"
    const val DELETE_GROUP_FAILED = "${PREFIX}DELETE_GROUP_FAILED"
    const val SAME_PAYER_RECEIVER = "${PREFIX}SAME_PAYER_RECEIVER"
    const val SAVE_SETTLEMENT_FAILED = "${PREFIX}SAVE_SETTLEMENT_FAILED"
    const val ACTION_FAILED = "${PREFIX}ACTION_FAILED"
    const val GOOGLE_SIGN_IN_FAILED = "${PREFIX}GOOGLE_SIGN_IN_FAILED"
    const val NO_GOOGLE_ACCOUNT_ON_DEVICE = "${PREFIX}NO_GOOGLE_ACCOUNT_ON_DEVICE"
    const val OFFLINE_JOIN_NOT_SUPPORTED = "${PREFIX}OFFLINE_JOIN_NOT_SUPPORTED"
    const val NOT_SIGNED_IN = "${PREFIX}NOT_SIGNED_IN"

    fun withArg(code: String, arg: String): String = "$code|$arg"
}

data class AppAuthStrings(
    val authWelcomeTitle: String,
    val authWelcomeSubtitle: String,
    val authCloudSyncBadge: String,
    val authSignInGoogleBtn: String,
    val authSigningInLabel: String,
    val authPrivacyHint: String,
    val signOutDesc: String,
    val signOutDialogTitle: String,
    val signOutDialogMessage: String,
    val signOutConfirmBtn: String,
    val adminUsersBadgeDesc: String,
    val adminUsersSheetTitle: String,
    val adminTotalUsersLabel: String,
    val adminActiveTodayLabel: String,
    val adminRegisteredUsersTitle: String,
    val adminJoinedPrefix: String,
    val adminLastActivePrefix: String,
    val adminEmptyUsersMsg: String,
    val adminSearchHint: String,
    val adminSearchClearDesc: String,
    val adminRefreshDesc: String,
    val adminLoadMoreBtn: String,
    val adminShowingRange: (Int, Long) -> String,
    val adminNoSearchResultsMsg: String,
    val errGoogleSignInFailed: String,
    val errNoGoogleAccountOnDevice: String,
    val errOfflineJoinNotSupported: String,
    val errNotSignedIn: String,
    val authOfflineTrialBtn: String,
    val authOrDivider: String,
    val offlineModeBannerTitle: String,
    val offlineModeBannerSubtitle: String,
    val offlineConnectGoogleBtn: String,
    val offlineExitTitle: String,
    val offlineExitMessage: String,
    val offlineExitConfirmBtn: String,
    val offlineDefaultName: String
)

data class AppErrorStrings(
    val errLoadUser: String,
    val errLoadGroups: String,
    val errSaveFailed: String,
    val errInvalidGroupCode: String,
    val errGroupNotFoundPrefix: String,
    val errJoinGroupFailed: String,
    val errEmptyPassword: String,
    val errWrongPassword: String,
    val errGenerateCode: String,
    val errEmptyGroupName: String,
    val errCreateGroupFailed: String,
    val errCodeUsed: String,
    val errGroupDeletedOrNotFound: String,
    val errLoadGroup: String,
    val errEmptyFriendName: String,
    val errAddMemberFailed: String,
    val errEmptyExpenseDesc: String,
    val errInvalidAmount: String,
    val errEmptyParticipants: String,
    val errSaveExpenseFailed: String,
    val errDeleteExpenseFailed: String,
    val errUpdateGroupFailed: String,
    val errLeaveGroupFailed: String,
    val errDeleteGroupFailed: String,
    val errSamePayerReceiver: String,
    val errSaveSettlementFailed: String,
    val errActionFailed: String
)

data class AppStrings(
    val language: AppLanguage,
    // Language Picker
    val chooseLanguageTitle: String,
    val languageMenuLabel: String,
    // Setup Profile
    val setupTitle: String,
    val setupSubtitle: String,
    val setupNameLabel: String,
    val setupNameHint: String,
    val setupNameEmptyError: String,
    val pickAvatarError: String,
    val pickAvatarDesc: String,
    val confirmOk: String,
    // Home Screen
    val avatarUpdatedMsg: String,
    val editNameTitle: String,
    val displayNameLabel: String,
    val saveBtn: String,
    val cancelBtn: String,
    val editNameDesc: String,
    val changeAvatarDesc: String,
    val copyUserIdDesc: String,
    val joinGroupTitle: String,
    val joinGroupHint: String,
    val joinGroupBtn: String,
    val yourGroupsTitle: String,
    val emptyGroupsTitle: String,
    val emptyGroupsSubtitle: String,
    val createGroupCta: String,
    val enterGroupPasswordTitle: String,
    val groupPasswordInputLabel: String,
    val enterGroupBtn: String,
    val hidePasswordDesc: String,
    val showPasswordDesc: String,
    val hasPasswordDesc: String,
    val openGroupDesc: String,
    val enterGroupDesc: String,
    val gameButtonDesc: String,
    val gameHubTitle: String,
    val gameHubSubtitle: String,
    val gameHubReadyBadge: String,
    // Cloud Auth & Admin Analytics
    val auth: AppAuthStrings,
    // Create Group Screen
    val backDesc: String,
    val createGroupTitle: String,
    val createGroupSubtitle: String,
    val groupNameLabel: String,
    val groupNameHint: String,
    val groupIdLabel: String,
    val rerollIdBtn: String,
    val groupIdHelperText: String,
    val groupPasswordOptionalLabel: String,
    val groupPasswordOptionalHint: String,
    val groupCurrencyLabel: String,
    val groupProfilePhotoLabel: String,
    val chooseGroupPhotoBtn: String,
    val changeGroupPhotoBtn: String,
    val removeGroupPhotoBtn: String,
    val groupProfilePhotoDesc: String,
    val createGroupSubmit: String,
    val waitForGroupIdError: String,
    // Group Main Screen
    val loadingGroup: String,
    val backToHomeBtn: String,
    val copyGroupCodeDesc: String,
    val copyGroupPasswordDesc: String,
    val noGroupPasswordBadge: String,
    val groupMenuDesc: String,
    val addFriendMenu: String,
    val groupDetailsMenu: String,
    val deleteGroupMenu: String,
    val leaveGroupMenu: String,
    val addMemberShort: String,
    val youLabel: String,
    val billTotalTab: String,
    val summaryTab: String,
    val expensesAddedTitle: String,
    val emptyExpensesTitle: String,
    val emptyExpensesSubtitle: String,
    val addExpenseCta: String,
    val currentSummaryTitle: String,
    val totalAmountLabel: String,
    val totalPeopleLabel: String,
    val splitAmountPerPersonLabel: String,
    val perPersonUnit: String,
    val yourCurrentDueLabel: String,
    val dueStatusToPay: String,
    val dueStatusToReceive: String,
    val dueStatusSettled: String,
    val totalSplitPerPersonLabel: String,
    val yourCurrentValueLabel: String,
    val statusYouWillReceive: String,
    val statusYouHaveToPay: String,
    val statusDebtFree: String,
    val copySummaryDesc: String,
    val copiedSummaryMsg: String,
    val addedExpenseMsg: String,
    val deletedExpenseMsg: String,
    val savedGroupMsg: String,
    val settlementApprovedMsg: String,
    val settlementSentMsg: String,
    val settlementApprovedAndRecalcMsg: String,
    val settlementRejectedMsg: String,
    val newDebtReliefTitle: String,
    val viewRequestsBtn: String,
    val creditorsTitle: String,
    val debtorsTitle: String,
    val debtFreeTitle: String,
    val roleCreditor: String,
    val roleDebtor: String,
    val roleDebtFree: String,
    val payBtn: String,
    val suggestedTransfersTitle: String,
    val transferToDesc: String,
    val viewExpenseDetailDesc: String,
    val receiptThumbDesc: String,
    val deleteGroupDialogTitle: String,
    val leaveGroupDialogTitle: String,
    val deleteGroupBtn: String,
    val leaveGroupBtn: String,
    // Add Expense Screen
    val billDetailsSectionTitle: String,
    val whoPaidAndSplitSectionTitle: String,
    val editActionLabel: String,
    val selectFriendBtn: String,
    val paymentDescriptionLabel: String,
    val paymentDescriptionHint: String,
    val amountLabel: String,
    val paidByLabel: String,
    val participantsCardLabel: String,
    val participantsLabel: String,
    val attachReceiptLabel: String,
    val takePhotoBtn: String,
    val galleryBtn: String,
    val removePhotoBtn: String,
    val skipReceiptHint: String,
    val confirmBtn: String,
    val readReceiptError: String,
    val cameraReceiptError: String,
    val noPayerFoundError: String,
    val selectedReceiptTitle: String,
    // Select Members Screen
    val selectMembersTitle: String,
    val closeBtn: String,
    val participatingMembersLabel: String,
    val selectAllBtn: String,
    val deselectAllBtn: String,
    val selectMembersInfo: String,
    val payerBadge: String,
    val selectedDesc: String,
    val notSelectedDesc: String,
    // Dialogs & Sheets
    val expenseDetailPaidBy: String,
    val expenseDetailParticipantsTitle: String,
    val expenseDetailReceiptTitle: String,
    val viewFullImageBtn: String,
    val closeBtnShort: String,
    val deleteExpenseBtn: String,
    val deleteExpenseConfirmTitle: String,
    val roleOwnerFull: String,
    val roleMemberFull: String,
    val roleOwnerShort: String,
    val statTotalPaid: String,
    val statTotalShare: String,
    val statNetReceive: String,
    val statNetPay: String,
    val statNetSettled: String,
    val allMembersTitle: String,
    val removeMemberDesc: String,
    val addMemberDialogTitle: String,
    val addMemberDialogSubtitle: String,
    val memberNameLabel: String,
    val memberNameHint: String,
    val addBtn: String,
    val groupDetailsTitle: String,
    val groupHasPasswordText: String,
    val groupOpenText: String,
    val saveEditsBtn: String,
    val paySettlementTitle: String,
    val debtReleaseTitle: String,
    val amountToBePaidLabel: String,
    val enterAmountHint: String,
    val totalDebtPrefix: String,
    val attachTransferSlipOptionalLabel: String,
    val tapToAttachPhotoTitle: String,
    val supportedImageFormatsHint: String,
    val remarksOptionalLabel: String,
    val remarksHint: String,
    val submitDebtReleaseRequestBtn: String,
    val transferRouteLabel: String,
    val changeRouteBtn: String,
    val remainderAdjustedTag: String,
    val needTwoMembersMsg: String,
    val fromMemberLabel: String,
    val toMemberLabel: String,
    val settlementAmountLabel: String,
    val settlementNoteLabel: String,
    val settlementNoteHint: String,
    val takeSlipBtn: String,
    val pickSlipBtn: String,
    val readSlipError: String,
    val cameraSlipError: String,
    val selectFromAndToError: String,
    val sendSettlementRequestBtn: String,
    val settleImmediatelyBtn: String,
    val noPendingRequestsMsg: String,
    val rejectBtn: String,
    val approveSettlementBtn: String,
    val waitingRecipientApproval: (String) -> String,
    val transferSlipTitlePrefix: String,
    val receiptFallbackText: String,
    val closeReceiptDesc: String,
    // Common
    val justNowText: String,
    val todayText: String,
    val yesterdayText: String,
    // Error messages
    val errors: AppErrorStrings
) {
    val authWelcomeTitle: String get() = auth.authWelcomeTitle
    val authWelcomeSubtitle: String get() = auth.authWelcomeSubtitle
    val authCloudSyncBadge: String get() = auth.authCloudSyncBadge
    val authSignInGoogleBtn: String get() = auth.authSignInGoogleBtn
    val authSigningInLabel: String get() = auth.authSigningInLabel
    val authPrivacyHint: String get() = auth.authPrivacyHint
    val signOutDesc: String get() = auth.signOutDesc
    val signOutDialogTitle: String get() = auth.signOutDialogTitle
    val signOutDialogMessage: String get() = auth.signOutDialogMessage
    val signOutConfirmBtn: String get() = auth.signOutConfirmBtn
    val adminUsersBadgeDesc: String get() = auth.adminUsersBadgeDesc
    val adminUsersSheetTitle: String get() = auth.adminUsersSheetTitle
    val adminTotalUsersLabel: String get() = auth.adminTotalUsersLabel
    val adminActiveTodayLabel: String get() = auth.adminActiveTodayLabel
    val adminRegisteredUsersTitle: String get() = auth.adminRegisteredUsersTitle
    val adminJoinedPrefix: String get() = auth.adminJoinedPrefix
    val adminLastActivePrefix: String get() = auth.adminLastActivePrefix
    val adminEmptyUsersMsg: String get() = auth.adminEmptyUsersMsg
    val adminSearchHint: String get() = auth.adminSearchHint
    val adminSearchClearDesc: String get() = auth.adminSearchClearDesc
    val adminRefreshDesc: String get() = auth.adminRefreshDesc
    val adminLoadMoreBtn: String get() = auth.adminLoadMoreBtn
    val adminShowingRange: (Int, Long) -> String get() = auth.adminShowingRange
    val adminNoSearchResultsMsg: String get() = auth.adminNoSearchResultsMsg
    val errGoogleSignInFailed: String get() = auth.errGoogleSignInFailed
    val errNoGoogleAccountOnDevice: String get() = auth.errNoGoogleAccountOnDevice
    val errOfflineJoinNotSupported: String get() = auth.errOfflineJoinNotSupported
    val errNotSignedIn: String get() = auth.errNotSignedIn
    val authOfflineTrialBtn: String get() = auth.authOfflineTrialBtn
    val authOrDivider: String get() = auth.authOrDivider
    val offlineModeBannerTitle: String get() = auth.offlineModeBannerTitle
    val offlineModeBannerSubtitle: String get() = auth.offlineModeBannerSubtitle
    val offlineConnectGoogleBtn: String get() = auth.offlineConnectGoogleBtn
    val offlineExitTitle: String get() = auth.offlineExitTitle
    val offlineExitMessage: String get() = auth.offlineExitMessage
    val offlineExitConfirmBtn: String get() = auth.offlineExitConfirmBtn
    val offlineDefaultName: String get() = auth.offlineDefaultName

    val errLoadUser: String get() = errors.errLoadUser
    val errLoadGroups: String get() = errors.errLoadGroups
    val errSaveFailed: String get() = errors.errSaveFailed
    val errInvalidGroupCode: String get() = errors.errInvalidGroupCode
    val errGroupNotFoundPrefix: String get() = errors.errGroupNotFoundPrefix
    val errJoinGroupFailed: String get() = errors.errJoinGroupFailed
    val errEmptyPassword: String get() = errors.errEmptyPassword
    val errWrongPassword: String get() = errors.errWrongPassword
    val errGenerateCode: String get() = errors.errGenerateCode
    val errEmptyGroupName: String get() = errors.errEmptyGroupName
    val errCreateGroupFailed: String get() = errors.errCreateGroupFailed
    val errCodeUsed: String get() = errors.errCodeUsed
    val errGroupDeletedOrNotFound: String get() = errors.errGroupDeletedOrNotFound
    val errLoadGroup: String get() = errors.errLoadGroup
    val errEmptyFriendName: String get() = errors.errEmptyFriendName
    val errAddMemberFailed: String get() = errors.errAddMemberFailed
    val errEmptyExpenseDesc: String get() = errors.errEmptyExpenseDesc
    val errInvalidAmount: String get() = errors.errInvalidAmount
    val errEmptyParticipants: String get() = errors.errEmptyParticipants
    val errSaveExpenseFailed: String get() = errors.errSaveExpenseFailed
    val errDeleteExpenseFailed: String get() = errors.errDeleteExpenseFailed
    val errUpdateGroupFailed: String get() = errors.errUpdateGroupFailed
    val errLeaveGroupFailed: String get() = errors.errLeaveGroupFailed
    val errDeleteGroupFailed: String get() = errors.errDeleteGroupFailed
    val errSamePayerReceiver: String get() = errors.errSamePayerReceiver
    val errSaveSettlementFailed: String get() = errors.errSaveSettlementFailed
    val errActionFailed: String get() = errors.errActionFailed
    fun membersCount(count: Int): String = when (language) {
        AppLanguage.TH -> "$count สมาชิก"
        AppLanguage.LO -> "$count ສະມາຊິກ"
        AppLanguage.EN -> "$count Members"
    }

    fun peopleCount(count: Int): String = when (language) {
        AppLanguage.TH -> "$count คน"
        AppLanguage.LO -> "$count ຄົນ"
        AppLanguage.EN -> "$count People"
    }

    fun groupsCount(count: Int): String = when (language) {
        AppLanguage.TH -> "$count กลุ่ม"
        AppLanguage.LO -> "$count ກຸ່ມ"
        AppLanguage.EN -> "$count Groups"
    }

    fun itemsCount(count: Int): String = when (language) {
        AppLanguage.TH -> "$count รายการ"
        AppLanguage.LO -> "$count ລາຍການ"
        AppLanguage.EN -> "$count Items"
    }

    fun manageMembersMenu(count: Int): String = when (language) {
        AppLanguage.TH -> "จัดการสมาชิก ($count)"
        AppLanguage.LO -> "ຈັດການສະມາຊິກ ($count)"
        AppLanguage.EN -> "Manage Members ($count)"
    }

    fun copiedGroupId(code: String): String = when (language) {
        AppLanguage.TH -> "คัดลอก Group ID: $code แล้ว"
        AppLanguage.LO -> "ຄັດລອກ Group ID: $code ແລ້ວ"
        AppLanguage.EN -> "Copied Group ID: $code"
    }

    fun copiedGroupPassword(password: String): String = when (language) {
        AppLanguage.TH -> "คัดลอกรหัสผ่าน: $password แล้ว"
        AppLanguage.LO -> "ຄັດລອກລະຫັດຜ່ານ: $password ແລ້ວ"
        AppLanguage.EN -> "Copied password: $password"
    }

    fun copiedUserId(id: String): String = when (language) {
        AppLanguage.TH -> "คัดลอก User ID แล้ว: $id"
        AppLanguage.LO -> "ຄັດລອກ User ID ແລ້ວ: $id"
        AppLanguage.EN -> "Copied User ID: $id"
    }

    fun addedFriendMsg(name: String): String = when (language) {
        AppLanguage.TH -> "เพิ่ม \"$name\" เข้ากลุ่มแล้ว"
        AppLanguage.LO -> "ເພີ່ມ \"$name\" ເຂົ້າກຸ່ມແລ້ວ"
        AppLanguage.EN -> "Added \"$name\" to the group"
    }

    fun lastUpdated(timeText: String): String = when (language) {
        AppLanguage.TH -> "อัปเดตล่าสุด $timeText"
        AppLanguage.LO -> "ອັບເດດຫຼ້າສຸດ $timeText"
        AppLanguage.EN -> "Last updated $timeText"
    }

    fun someoneRequestedSettlement(amountText: String): String = when (language) {
        AppLanguage.TH -> "มีคนขอปลดหนี้ $amountText"
        AppLanguage.LO -> "ມີຄົນຂໍປົດໜີ້ $amountText"
        AppLanguage.EN -> "Debt relief requested: $amountText"
    }

    fun splitAmongWithPayer(count: Int, payerName: String): String = when (language) {
        AppLanguage.TH -> "หาร $count คน ($payerName จ่าย)"
        AppLanguage.LO -> "ຫານ $count ຄົນ ($payerName ຈ່າຍ)"
        AppLanguage.EN -> "Split $count people ($payerName paid)"
    }

    fun eachAmount(amountText: String): String = when (language) {
        AppLanguage.TH -> "คนละ $amountText"
        AppLanguage.LO -> "ຄົນລະ $amountText"
        AppLanguage.EN -> "$amountText / person"
    }

    fun expenseDetailParticipantsCount(count: Int): String = when (language) {
        AppLanguage.TH -> "$expenseDetailParticipantsTitle ($count)"
        AppLanguage.LO -> "$expenseDetailParticipantsTitle ($count)"
        AppLanguage.EN -> "$expenseDetailParticipantsTitle ($count)"
    }

    fun deleteExpenseConfirmText(desc: String, amountText: String): String = when (language) {
        AppLanguage.TH -> "ต้องการลบรายการ \"$desc\" ($amountText) ใช่หรือไม่? ยอดรวมและส่วนแบ่งของทุกคนจะถูกคำนวณใหม่ทันที"
        AppLanguage.LO -> "ຕ້ອງການລຶບລາຍການ \"$desc\" ($amountText) ແທ້ບໍ່? ຍອດລວມ ແລະ ສ່ວນແບ່ງຂອງທຸກຄົນຈະຖືກຄຳນວນໃໝ່ທັນທີ"
        AppLanguage.EN -> "Delete expense \"$desc\" ($amountText)? Group totals and balances will be recalculated immediately."
    }

    fun deleteGroupConfirmText(name: String): String = when (language) {
        AppLanguage.TH -> "คุณเป็นผู้สร้างกลุ่ม การลบกลุ่มจะลบข้อมูลค่าใช้จ่ายทั้งหมดของ \"$name\" อย่างถาวร"
        AppLanguage.LO -> "ທ່ານເປັນຜູ້ສ້າງກຸ່ມ ການລຶບກຸ່ມຈະລຶບຂໍ້ມູນຄ່າໃຊ້ຈ່າຍທັງໝົດຂອງ \"$name\" ຢ່າງຖາວອນ"
        AppLanguage.EN -> "As group owner, deleting \"$name\" will permanently remove all expenses and data."
    }

    fun leaveGroupConfirmText(name: String): String = when (language) {
        AppLanguage.TH -> "คุณต้องการออกจากกลุ่ม \"$name\" ใช่หรือไม่?"
        AppLanguage.LO -> "ທ່ານຕ້ອງການອອກຈາກກຸ່ມ \"$name\" ແທ້ບໍ່?"
        AppLanguage.EN -> "Are you sure you want to leave \"$name\"?"
    }

    fun joinPasswordPrompt(name: String, code: String): String = when (language) {
        AppLanguage.TH -> "กลุ่ม \"$name\" ($code) ต้องใช้รหัสผ่านในการเข้าร่วม"
        AppLanguage.LO -> "ກຸ່ມ \"$name\" ($code) ຕ້ອງໃຊ້ລະຫັດຜ່ານໃນການເຂົ້າຮ່ວມ"
        AppLanguage.EN -> "Group \"$name\" ($code) requires a password to join."
    }

    fun formatRelativeTime(tsMillis: Long): String {
        if (tsMillis <= 0L) return justNowText
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = tsMillis }
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(tsMillis))
        val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return "$todayText $timeText"

        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        if (isYesterday) return "$yesterdayText $timeText"

        val locale = when (language) {
            AppLanguage.TH -> Locale("th", "TH")
            AppLanguage.LO -> Locale("lo", "LA")
            AppLanguage.EN -> Locale.ENGLISH
        }
        return SimpleDateFormat("dd MMM HH:mm", locale).format(Date(tsMillis))
    }

    fun formatFullTimestamp(tsMillis: Long): String {
        if (tsMillis <= 0L) return justNowText
        val locale = when (language) {
            AppLanguage.TH -> Locale("th", "TH")
            AppLanguage.LO -> Locale("lo", "LA")
            AppLanguage.EN -> Locale.ENGLISH
        }
        return SimpleDateFormat("dd MMM yyyy • HH:mm", locale).format(Date(tsMillis))
    }

    fun buildSummaryShareText(
        groupName: String,
        groupCode: String,
        totalSpent: Double,
        currency: CurrencyOption,
        transfers: List<SettlementTransfer>,
        currentUserId: String
    ): String = buildString {
        val totalText = formatMoney(totalSpent, currency, language)
        when (language) {
            AppLanguage.TH -> {
                appendLine("สรุปยอดกลุ่ม: $groupName (ID: $groupCode)")
                appendLine("ยอดใช้จ่ายรวม: $totalText")
                if (transfers.isEmpty()) {
                    appendLine("สถานะ: ยอดสมดุลกันแล้ว ไม่ต้องโอนเพิ่ม")
                } else {
                    appendLine("รายการโอนเคลียร์ยอด:")
                }
            }
            AppLanguage.LO -> {
                appendLine("ສະຫຼຸບຍອດກຸ່ມ: $groupName (ID: $groupCode)")
                appendLine("ຍອດໃຊ້ຈ່າຍລວມ: $totalText")
                if (transfers.isEmpty()) {
                    appendLine("ສະຖານະ: ຍອດດຸ່ນດ່ຽງແລ້ວ ບໍ່ຕ້ອງໂອນເພີ່ມ")
                } else {
                    appendLine("ລາຍການໂອນເຄຼຍຍອດ:")
                }
            }
            AppLanguage.EN -> {
                appendLine("Group Summary: $groupName (ID: $groupCode)")
                appendLine("Total Spent: $totalText")
                if (transfers.isEmpty()) {
                    appendLine("Status: All settled up!")
                } else {
                    appendLine("Suggested Transfers:")
                }
            }
        }
        transfers.forEach { t ->
            val fromName = if (t.from.userId == currentUserId) "$youLabel (${t.from.displayName})" else t.from.displayName
            val toName = if (t.to.userId == currentUserId) "$youLabel (${t.to.displayName})" else t.to.displayName
            appendLine("- $fromName -> $toName : ${formatMoney(t.amount, currency, language)}")
        }
    }.trim()

    fun translateMessage(raw: String): String {
        if (!raw.startsWith(AppErrorCodes.PREFIX)) return raw
        val parts = raw.split("|", limit = 2)
        val code = parts[0]
        val arg = parts.getOrElse(1) { "" }
        return when (code) {
            AppErrorCodes.LOAD_USER_FAILED -> errLoadUser
            AppErrorCodes.LOAD_GROUPS_FAILED -> errLoadGroups
            AppErrorCodes.EMPTY_NAME -> setupNameEmptyError
            AppErrorCodes.SAVE_FAILED -> errSaveFailed
            AppErrorCodes.INVALID_GROUP_CODE -> errInvalidGroupCode
            AppErrorCodes.GROUP_NOT_FOUND -> "$errGroupNotFoundPrefix $arg".trim()
            AppErrorCodes.JOIN_GROUP_FAILED -> errJoinGroupFailed
            AppErrorCodes.EMPTY_PASSWORD -> errEmptyPassword
            AppErrorCodes.WRONG_PASSWORD -> errWrongPassword
            AppErrorCodes.GENERATE_CODE_FAILED -> errGenerateCode
            AppErrorCodes.EMPTY_GROUP_NAME -> errEmptyGroupName
            AppErrorCodes.CREATE_GROUP_FAILED -> errCreateGroupFailed
            AppErrorCodes.CODE_ALREADY_USED -> errCodeUsed
            AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND -> errGroupDeletedOrNotFound
            AppErrorCodes.LOAD_GROUP_FAILED -> errLoadGroup
            AppErrorCodes.EMPTY_FRIEND_NAME -> errEmptyFriendName
            AppErrorCodes.ADD_MEMBER_FAILED -> errAddMemberFailed
            AppErrorCodes.EMPTY_EXPENSE_DESC -> errEmptyExpenseDesc
            AppErrorCodes.INVALID_AMOUNT -> errInvalidAmount
            AppErrorCodes.EMPTY_PARTICIPANTS -> errEmptyParticipants
            AppErrorCodes.SAVE_EXPENSE_FAILED -> errSaveExpenseFailed
            AppErrorCodes.DELETE_EXPENSE_FAILED -> errDeleteExpenseFailed
            AppErrorCodes.UPDATE_GROUP_FAILED -> errUpdateGroupFailed
            AppErrorCodes.LEAVE_GROUP_FAILED -> errLeaveGroupFailed
            AppErrorCodes.DELETE_GROUP_FAILED -> errDeleteGroupFailed
            AppErrorCodes.SAME_PAYER_RECEIVER -> errSamePayerReceiver
            AppErrorCodes.SAVE_SETTLEMENT_FAILED -> errSaveSettlementFailed
            AppErrorCodes.ACTION_FAILED -> errActionFailed
            AppErrorCodes.GOOGLE_SIGN_IN_FAILED -> errGoogleSignInFailed
            AppErrorCodes.NO_GOOGLE_ACCOUNT_ON_DEVICE -> errNoGoogleAccountOnDevice
            AppErrorCodes.OFFLINE_JOIN_NOT_SUPPORTED -> errOfflineJoinNotSupported
            AppErrorCodes.NOT_SIGNED_IN -> errNotSignedIn
            else -> raw
        }
    }
}

val ThaiStrings = AppStrings(
    language = AppLanguage.TH,
    chooseLanguageTitle = "เลือกภาษา",
    languageMenuLabel = "ภาษา: ไทย",
    setupTitle = "ตั้งชื่อของคุณ",
    setupSubtitle = "กรุณาใส่ชื่อที่ต้องการใช้ในแอป",
    setupNameLabel = "ชื่อที่ใช้แสดงในแอป",
    setupNameHint = "ชื่อของคุณ เช่น Mass, ต้น, น้ำ",
    setupNameEmptyError = "กรุณาใส่ชื่อของคุณก่อนดำเนินการต่อ",
    pickAvatarError = "ไม่สามารถอ่านไฟล์รูปภาพได้ กรุณาลองเลือกรูปอื่น",
    pickAvatarDesc = "เลือกรูปโปรไฟล์",
    confirmOk = "ตกลง",
    avatarUpdatedMsg = "อัปเดตรูปโปรไฟล์เรียบร้อยแล้ว",
    editNameTitle = "แก้ไขชื่อผู้ใช้",
    displayNameLabel = "ชื่อที่แสดงในแอป",
    saveBtn = "บันทึก",
    cancelBtn = "ยกเลิก",
    editNameDesc = "แก้ไขชื่อผู้ใช้",
    changeAvatarDesc = "เปลี่ยนรูปโปรไฟล์",
    copyUserIdDesc = "คัดลอก User ID",
    joinGroupTitle = "เข้าร่วมกลุ่มด้วยรหัส",
    joinGroupHint = "กรอก Group ID 6 หลัก",
    joinGroupBtn = "เข้าร่วม",
    yourGroupsTitle = "กลุ่มของคุณ",
    emptyGroupsTitle = "ยังไม่มีกลุ่มหารค่าใช้จ่าย",
    emptyGroupsSubtitle = "กด \"สร้างกลุ่มหารเงิน\" ด้านล่างเพื่อเริ่มต้นสร้างกลุ่มแรกของคุณได้เลย",
    createGroupCta = "สร้างกลุ่มหารเงิน",
    enterGroupPasswordTitle = "กรอกรหัสผ่านเข้ากลุ่ม",
    groupPasswordInputLabel = "รหัสผ่านกลุ่ม",
    enterGroupBtn = "เข้ากลุ่ม",
    hidePasswordDesc = "ซ่อนรหัสผ่าน",
    showPasswordDesc = "แสดงรหัสผ่าน",
    hasPasswordDesc = "มีรหัสผ่าน",
    openGroupDesc = "ไม่มีรหัสผ่าน",
    enterGroupDesc = "เข้าสู่กลุ่ม",
    gameButtonDesc = "เกม I GO",
    gameHubTitle = "โซนเกม I GO",
    gameHubSubtitle = "ปุ่มและพื้นที่เกมพร้อมใช้งานแล้ว สามารถเชื่อมต่อมินิเกมเข้ากับปุ่มนี้ได้ทันที",
    gameHubReadyBadge = "พร้อมใส่เกม",
    auth = AppAuthStrings(
        authWelcomeTitle = "ยินดีต้อนรับสู่ I GO",
        authWelcomeSubtitle = "เข้าสู่ระบบด้วย Google เพื่อสร้างกลุ่มและซิงค์ยอดหารค่าใช้จ่ายกับเพื่อนแบบเรียลไทม์ทุกเครื่อง",
        authCloudSyncBadge = "Cloud Real-Time Sync",
        authSignInGoogleBtn = "เข้าสู่ระบบด้วย Google",
        authSigningInLabel = "กำลังเข้าสู่ระบบ...",
        authPrivacyHint = "ข้อมูลกลุ่มและประวัติบิลจะถูกสำรองบนคลาวด์อย่างปลอดภัยตามบัญชีของคุณ",
        signOutDesc = "ออกจากระบบ",
        signOutDialogTitle = "ออกจากระบบ?",
        signOutDialogMessage = "คุณต้องการออกจากบัญชี Google นี้ใช่หรือไม่ ข้อมูลกลุ่มทั้งหมดยังคงถูกเก็บไว้บนคลาวด์",
        signOutConfirmBtn = "ออกจากระบบ",
        adminUsersBadgeDesc = "ดูจำนวนผู้ใช้งานทั้งหมด",
        adminUsersSheetTitle = "สถิติผู้ใช้งาน I GO",
        adminTotalUsersLabel = "ผู้ใช้งานทั้งหมด",
        adminActiveTodayLabel = "ใช้งานใน 24 ชม.",
        adminRegisteredUsersTitle = "รายชื่อผู้ใช้งานที่ลงทะเบียน",
        adminJoinedPrefix = "เริ่มใช้:",
        adminLastActivePrefix = "ล่าสุด:",
        adminEmptyUsersMsg = "ยังไม่มีข้อมูลผู้ใช้งาน",
        adminSearchHint = "ค้นหาชื่อ หรือรหัส IGO-...",
        adminSearchClearDesc = "ล้างคำค้นหา",
        adminRefreshDesc = "รีเฟรชข้อมูล",
        adminLoadMoreBtn = "โหลดเพิ่ม",
        adminShowingRange = { shown, total -> "แสดง $shown จากทั้งหมด ${com.example.data.model.formatCount(total)} คน" },
        adminNoSearchResultsMsg = "ไม่พบผู้ใช้ที่ตรงกับคำค้นหา",
        errGoogleSignInFailed = "ไม่สามารถเข้าสู่ระบบด้วย Google ได้ กรุณาลองใหม่อีกครั้ง",
        errNoGoogleAccountOnDevice = "ไม่พบบัญชี Google/Gmail ในเครื่องนี้ (หากใช้ตัวจำลองบนเว็บ จะยังไม่มีบัญชีผูกไว้ — บนมือถือจริงที่มี Gmail ระบบจะเด้งให้เลือกอีเมลอัตโนมัติ หรือเพิ่มบัญชี Google ในตั้งค่าเครื่องก่อน)",
        errOfflineJoinNotSupported = "โหมดออฟไลน์ไม่สามารถเข้าร่วมกลุ่มออนไลน์ของเพื่อนได้ กรุณาผูกบัญชี Google เพื่อเชื่อมต่อออนไลน์",
        errNotSignedIn = "กรุณาเข้าสู่ระบบด้วย Google ก่อนใช้งาน",
        authOfflineTrialBtn = "ทดลองใช้งานแบบออฟไลน์",
        authOrDivider = "หรือ",
        offlineModeBannerTitle = "โหมดทดลองใช้ (ออฟไลน์)",
        offlineModeBannerSubtitle = "สร้างกลุ่ม เพิ่มเพื่อน หารบิล และเล่นเกมได้ในเครื่องนี้ • ผูก Google เพื่อซิงก์ออนไลน์",
        offlineConnectGoogleBtn = "ผูก Google",
        offlineExitTitle = "ออกจากโหมดทดลองใช้?",
        offlineExitMessage = "คุณจะกลับไปยังหน้าเข้าสู่ระบบ ข้อมูลทดลองที่สร้างไว้ในเครื่องนี้จะยังอยู่",
        offlineExitConfirmBtn = "กลับหน้าหลัก",
        offlineDefaultName = "ผู้ทดลองใช้"
    ),
    backDesc = "ย้อนกลับ",
    createGroupTitle = "สร้างกลุ่มใหม่",
    createGroupSubtitle = "สร้างกลุ่มเพื่อจัดการค่าใช้จ่ายร่วมกับเพื่อน",
    groupNameLabel = "ชื่อกลุ่ม",
    groupNameHint = "เช่น สายกินคนละทาง, ทริปเชียงใหม่",
    groupIdLabel = "Group ID",
    rerollIdBtn = "สุ่มใหม่",
    groupIdHelperText = "รหัสนี้ถูกตรวจสอบแล้วว่าไม่ซ้ำกับกลุ่มอื่น สามารถแชร์ให้เพื่อนใช้เข้าร่วมกลุ่มได้",
    groupPasswordOptionalLabel = "รหัสผ่านกลุ่ม (ไม่บังคับ)",
    groupPasswordOptionalHint = "เว้นว่างได้หากไม่ต้องการตั้งรหัสผ่าน",
    groupCurrencyLabel = "สกุลเงินของกลุ่ม",
    groupProfilePhotoLabel = "รูปโปรไฟล์กลุ่ม (ไม่บังคับ)",
    chooseGroupPhotoBtn = "เลือกรูปกลุ่ม",
    changeGroupPhotoBtn = "เปลี่ยนรูปกลุ่ม",
    removeGroupPhotoBtn = "ลบรูป",
    groupProfilePhotoDesc = "รูปโปรไฟล์กลุ่ม",
    createGroupSubmit = "สร้างกลุ่ม",
    waitForGroupIdError = "กำลังสร้าง Group ID กรุณารอสักครู่",
    loadingGroup = "กำลังโหลดกลุ่ม...",
    backToHomeBtn = "กลับหน้าหลัก",
    copyGroupCodeDesc = "คัดลอกรหัสกลุ่ม",
    copyGroupPasswordDesc = "คัดลอกรหัสผ่านกลุ่ม",
    noGroupPasswordBadge = "ไม่มีรหัส",
    groupMenuDesc = "เมนูจัดการกลุ่ม",
    addFriendMenu = "เพิ่มเพื่อนเข้ากลุ่ม",
    groupDetailsMenu = "รายละเอียดกลุ่มและรหัสเข้ากลุ่ม",
    deleteGroupMenu = "ลบกลุ่มนี้",
    leaveGroupMenu = "ออกจากกลุ่ม",
    addMemberShort = "เพิ่ม",
    youLabel = "คุณ",
    billTotalTab = "บิลทั้งหมด",
    summaryTab = "สรุปยอด",
    expensesAddedTitle = "รายการค่าใช้จ่าย",
    emptyExpensesTitle = "ยังไม่มีรายการค่าใช้จ่าย",
    emptyExpensesSubtitle = "กดปุ่ม \"+ เพิ่มค่าใช้จ่าย\" ด้านล่างเพื่อบันทึกรายการแรกของกลุ่มได้เลย",
    addExpenseCta = "เพิ่มค่าใช้จ่าย",
    currentSummaryTitle = "สรุปยอดปัจจุบัน",
    totalAmountLabel = "ยอดรวมทั้งหมด",
    totalPeopleLabel = "จำนวนสมาชิก",
    splitAmountPerPersonLabel = "หารเฉลี่ยต่อคน",
    perPersonUnit = "ส่วนที่ร่วมหาร",
    yourCurrentDueLabel = "ยอดที่เราต้องจ่ายปัจจุบัน",
    dueStatusToPay = "ต้องจ่ายเพิ่ม",
    dueStatusToReceive = "รอรับเงินคืน",
    dueStatusSettled = "เคลียร์ครบแล้ว",
    totalSplitPerPersonLabel = "ยอดหารของคุณ",
    yourCurrentValueLabel = "ยอดสุทธิของคุณ",
    statusYouWillReceive = "คุณจะได้รับคืน",
    statusYouHaveToPay = "คุณต้องจ่ายเพิ่ม",
    statusDebtFree = "เคลียร์ครบแล้ว",
    copySummaryDesc = "คัดลอกสรุปยอด",
    copiedSummaryMsg = "คัดลอกสรุปยอดเพื่อส่งให้เพื่อนแล้ว",
    addedExpenseMsg = "เพิ่มรายการค่าใช้จ่ายเรียบร้อยแล้ว",
    deletedExpenseMsg = "ลบรายการและคำนวณยอดใหม่แล้ว",
    savedGroupMsg = "บันทึกข้อมูลกลุ่มเรียบร้อยแล้ว",
    settlementApprovedMsg = "บันทึกการปลดหนี้เรียบร้อยแล้ว",
    settlementSentMsg = "ส่งคำขอปลดหนี้แล้ว รอการอนุมัติ",
    settlementApprovedAndRecalcMsg = "อนุมัติปลดหนี้และคำนวณยอดใหม่แล้ว",
    settlementRejectedMsg = "ปฏิเสธคำขอปลดหนี้แล้ว",
    newDebtReliefTitle = "คำขอปลดหนี้ใหม่",
    viewRequestsBtn = "ดูคำขอ",
    creditorsTitle = "เจ้าหนี้ (รอรับเงินคืน)",
    debtorsTitle = "ลูกหนี้ (ต้องจ่ายคืน)",
    debtFreeTitle = "ปลดหนี้แล้ว (ไม่มียอดค้าง)",
    roleCreditor = "เจ้าหนี้",
    roleDebtor = "ลูกหนี้",
    roleDebtFree = "ไม่มียอดค้าง",
    payBtn = "จ่าย",
    suggestedTransfersTitle = "แนะนำการโอนเคลียร์ยอด",
    transferToDesc = "โอนให้",
    viewExpenseDetailDesc = "ดูรายละเอียดค่าใช้จ่าย",
    receiptThumbDesc = "รูปใบเสร็จ",
    deleteGroupDialogTitle = "ลบกลุ่มนี้?",
    leaveGroupDialogTitle = "ออกจากกลุ่ม?",
    deleteGroupBtn = "ลบกลุ่ม",
    leaveGroupBtn = "ออกจากกลุ่ม",
    billDetailsSectionTitle = "รายละเอียดบิล",
    whoPaidAndSplitSectionTitle = "ผู้จ่าย & การหารบิล",
    editActionLabel = "แก้ไข",
    selectFriendBtn = "เลือกเพื่อน",
    paymentDescriptionLabel = "รายละเอียดค่าใช้จ่าย",
    paymentDescriptionHint = "เช่น ค่าน้ำแข็ง, ค่าอาหาร, ค่าน้ำดื่ม",
    amountLabel = "จำนวนเงิน",
    paidByLabel = "ผู้จ่ายเงิน",
    participantsCardLabel = "ผู้ร่วมรับผิดชอบค่าใช้จ่าย",
    participantsLabel = "ผู้ร่วมหาร",
    attachReceiptLabel = "แนบรูปใบเสร็จ / สลิปโอนเงิน",
    takePhotoBtn = "ถ่ายรูป",
    galleryBtn = "แกลเลอรี",
    removePhotoBtn = "นำภาพออก",
    skipReceiptHint = "สามารถข้ามการแนบรูปใบเสร็จได้ หรือแนบเพื่อให้สมาชิกตรวจสอบย้อนหลัง",
    confirmBtn = "ยืนยัน",
    readReceiptError = "ไม่สามารถอ่านไฟล์รูปใบเสร็จได้ กรุณาลองใหม่",
    cameraReceiptError = "ไม่สามารถบันทึกรูปใบเสร็จจากกล้องได้",
    noPayerFoundError = "ไม่พบข้อมูลผู้จ่ายเงิน",
    selectedReceiptTitle = "ภาพใบเสร็จที่เลือก",
    selectMembersTitle = "เลือกสมาชิก",
    closeBtn = "ปิด",
    participatingMembersLabel = "สมาชิกที่ร่วมหาร",
    selectAllBtn = "เลือกทั้งหมด",
    deselectAllBtn = "ยกเลิกทั้งหมด",
    selectMembersInfo = "เลือกสมาชิกที่ร่วมรับผิดชอบค่าใช้จ่ายนี้ (ผู้จ่ายเงินอาจไม่จำเป็นต้องร่วมหารด้วย)",
    payerBadge = "ผู้จ่าย",
    selectedDesc = "เลือกแล้ว",
    notSelectedDesc = "ไม่ได้เลือก",
    expenseDetailPaidBy = "ผู้จ่ายเงิน",
    expenseDetailParticipantsTitle = "ผู้ร่วมรับผิดชอบ",
    expenseDetailReceiptTitle = "รูปใบเสร็จ / หลักฐานการโอน",
    viewFullImageBtn = "ดูภาพขนาดใหญ่",
    closeBtnShort = "ปิด",
    deleteExpenseBtn = "ลบรายการ",
    deleteExpenseConfirmTitle = "ยืนยันการลบรายการ",
    roleOwnerFull = "ผู้สร้างกลุ่ม",
    roleMemberFull = "สมาชิก",
    roleOwnerShort = "ผู้สร้าง",
    statTotalPaid = "จ่ายไปแล้ว",
    statTotalShare = "ส่วนแบ่งที่ต้องหาร",
    statNetReceive = "ยอดคงเหลือสุทธิ (ต้องได้รับคืน)",
    statNetPay = "ยอดคงเหลือสุทธิ (ต้องจ่ายเพิ่ม)",
    statNetSettled = "ยอดคงเหลือสุทธิ (เคลียร์ครบแล้ว)",
    allMembersTitle = "สมาชิกทั้งหมด",
    removeMemberDesc = "ลบสมาชิก",
    addMemberDialogTitle = "เพิ่มสมาชิกเข้ากลุ่ม",
    addMemberDialogSubtitle = "เพิ่มชื่อเพื่อนร่วมทริปหรือร่วมหารค่าใช้จ่ายในกลุ่มนี้",
    memberNameLabel = "ชื่อสมาชิก",
    memberNameHint = "เช่น Mass, Ying, Dong",
    addBtn = "เพิ่ม",
    groupDetailsTitle = "รายละเอียดกลุ่ม",
    groupHasPasswordText = "กลุ่มนี้ตั้งรหัสผ่านไว้",
    groupOpenText = "กลุ่มเปิด (ไม่มีรหัสผ่าน)",
    saveEditsBtn = "บันทึกการแก้ไข",
    paySettlementTitle = "ชำระเงิน / ส่งคำขอปลดหนี้",
    debtReleaseTitle = "คำขอปลดหนี้",
    amountToBePaidLabel = "จำนวนเงินที่ต้องชำระ",
    enterAmountHint = "ระบุจำนวนเงิน",
    totalDebtPrefix = "ยอดหนี้ทั้งหมด",
    attachTransferSlipOptionalLabel = "แนบสลิปการโอนเงิน (ไม่บังคับ)",
    tapToAttachPhotoTitle = "แตะเพื่อแนบรูปภาพ",
    supportedImageFormatsHint = "รองรับไฟล์ JPG, PNG ขนาดไม่เกิน 5MB",
    remarksOptionalLabel = "หมายเหตุ (ไม่บังคับ)",
    remarksHint = "เช่น โอนผ่านธนาคารเมื่อ 5 พ.ค. 2026 เวลา 12:00 น.",
    submitDebtReleaseRequestBtn = "ส่งคำขอปลดหนี้",
    transferRouteLabel = "การโอนชำระ",
    changeRouteBtn = "เปลี่ยน",
    remainderAdjustedTag = "ปัดเศษ",
    needTwoMembersMsg = "ต้องมีสมาชิกอย่างน้อย 2 คนในกลุ่มจึงจะทำรายการโอนเคลียร์ยอดได้",
    fromMemberLabel = "ผู้โอนจ่าย (จาก)",
    toMemberLabel = "ผู้รับเงิน (ถึง)",
    settlementAmountLabel = "จำนวนเงินที่ชำระ",
    settlementNoteLabel = "หมายเหตุ / เลขอ้างอิง (ไม่บังคับ)",
    settlementNoteHint = "เช่น โอนผ่านธนาคารแล้ว",
    takeSlipBtn = "ถ่ายสลิป",
    pickSlipBtn = "แนบสลิป",
    readSlipError = "ไม่สามารถอ่านไฟล์รูปสลิปได้",
    cameraSlipError = "ไม่สามารถบันทึกรูปสลิปจากกล้องได้",
    selectFromAndToError = "กรุณาเลือกผู้โอนและผู้รับให้ครบ",
    sendSettlementRequestBtn = "ส่งคำขอปลดหนี้",
    settleImmediatelyBtn = "ปลดหนี้ทันที",
    noPendingRequestsMsg = "ไม่มีคำขอปลดหนี้ที่รอตรวจสอบแล้ว",
    rejectBtn = "ปฏิเสธ",
    approveSettlementBtn = "อนุมัติปลดหนี้",
    waitingRecipientApproval = { "รอ $it ยืนยันรับเงิน" },
    transferSlipTitlePrefix = "สลิปปลดหนี้",
    receiptFallbackText = "ใบเสร็จ",
    closeReceiptDesc = "ปิดรูปใบเสร็จ",
    justNowText = "เมื่อสักครู่",
    todayText = "วันนี้",
    yesterdayText = "เมื่อวานนี้",
    errors = AppErrorStrings(
        errLoadUser = "ไม่สามารถโหลดข้อมูลผู้ใช้ได้",
        errLoadGroups = "ไม่สามารถโหลดรายการกลุ่มได้",
        errSaveFailed = "บันทึกข้อมูลไม่สำเร็จ",
        errInvalidGroupCode = "กรุณากรอกรหัสกลุ่มให้ครบ 6 หลัก (ตัวอักษรภาษาอังกฤษหรือตัวเลข)",
        errGroupNotFoundPrefix = "ไม่พบกลุ่มรหัส",
        errJoinGroupFailed = "เข้าร่วมกลุ่มไม่สำเร็จ",
        errEmptyPassword = "กรุณากรอกรหัสผ่านกลุ่ม",
        errWrongPassword = "รหัสผ่านกลุ่มไม่ถูกต้อง",
        errGenerateCode = "สร้างรหัสกลุ่มไม่สำเร็จ",
        errEmptyGroupName = "กรุณากรอกชื่อกลุ่มก่อนสร้างกลุ่ม",
        errCreateGroupFailed = "สร้างกลุ่มไม่สำเร็จ",
        errCodeUsed = "รหัสกลุ่มนี้ถูกใช้งานแล้ว กรุณากดสุ่มใหม่",
        errGroupDeletedOrNotFound = "ไม่พบข้อมูลกลุ่มนี้ หรือกลุ่มถูกลบแล้ว",
        errLoadGroup = "ไม่สามารถโหลดข้อมูลกลุ่มได้",
        errEmptyFriendName = "กรุณากรอกชื่อเพื่อน",
        errAddMemberFailed = "เพิ่มสมาชิกไม่สำเร็จ",
        errEmptyExpenseDesc = "กรุณากรอกรายละเอียดค่าใช้จ่าย",
        errInvalidAmount = "กรุณากรอกจำนวนเงินที่ถูกต้องและมากกว่า 0",
        errEmptyParticipants = "กรุณาเลือกสมาชิกที่ร่วมรับผิดชอบอย่างน้อย 1 คน",
        errSaveExpenseFailed = "บันทึกรายการไม่สำเร็จ",
        errDeleteExpenseFailed = "ลบรายการไม่สำเร็จ",
        errUpdateGroupFailed = "แก้ไขกลุ่มไม่สำเร็จ",
        errLeaveGroupFailed = "ออกจากกลุ่มไม่สำเร็จ",
        errDeleteGroupFailed = "ลบกลุ่มไม่สำเร็จ",
        errSamePayerReceiver = "ผู้โอนและผู้รับต้องเป็นคนละคนกัน",
        errSaveSettlementFailed = "บันทึกคำขอปลดหนี้ไม่สำเร็จ",
        errActionFailed = "ดำเนินการไม่สำเร็จ"
    )
)

val LaoStrings = AppStrings(
    language = AppLanguage.LO,
    chooseLanguageTitle = "ເລືອກພາສາ",
    languageMenuLabel = "ພາສາ: ລາວ",
    setupTitle = "ຕັ້ງຊື່ຂອງທ່ານ",
    setupSubtitle = "ກະລຸນາໃສ່ຊື່ທີ່ຕ້ອງການໃຊ້ໃນແອັບ",
    setupNameLabel = "ຊື່ທີ່ສະແດງໃນແອັບ",
    setupNameHint = "ຊື່ຂອງທ່ານ ເຊັ່ນ Mass, ຕົ້ນ, ນ້ຳ",
    setupNameEmptyError = "ກະລຸນາໃສ່ຊື່ຂອງທ່ານກ່ອນດຳເນີນການຕໍ່",
    pickAvatarError = "ບໍ່ສາມາດອ່ານໄຟລ໌ຮູບພາບໄດ້ ກະລຸນາລອງຮູບອື່ນ",
    pickAvatarDesc = "ເລືອກຮູບໂປຣໄຟລ໌",
    confirmOk = "ຕົກລົງ",
    avatarUpdatedMsg = "ອັບເດດຮູບໂປຣໄຟລ໌ສຳເລັດແລ້ວ",
    editNameTitle = "ແກ້ໄຂຊື່ຜູ້ໃຊ້",
    displayNameLabel = "ຊື່ທີ່ສະແດງໃນແອັບ",
    saveBtn = "ບັນທຶກ",
    cancelBtn = "ຍົກເລີກ",
    editNameDesc = "ແກ້ໄຂຊື່ຜູ້ໃຊ້",
    changeAvatarDesc = "ປ່ຽນຮູບໂປຣໄຟລ໌",
    copyUserIdDesc = "ຄັດລອກ User ID",
    joinGroupTitle = "ເຂົ້າຮ່ວມກຸ່ມດ້ວຍລະຫັດ",
    joinGroupHint = "ໃສ່ Group ID 6 ຕົວ",
    joinGroupBtn = "ເຂົ້າຮ່ວມ",
    yourGroupsTitle = "ກຸ່ມຂອງທ່ານ",
    emptyGroupsTitle = "ຍັງບໍ່ມີກຸ່ມຫານຄ່າໃຊ້ຈ່າຍ",
    emptyGroupsSubtitle = "ກົດ \"ສ້າງກຸ່ມຫານເງິນ\" ດ້ານລຸ່ມເພື່ອເລີ່ມຕົ້ນສ້າງກຸ່ມທຳອິດຂອງທ່ານ",
    createGroupCta = "ສ້າງກຸ່ມຫານເງິນ",
    enterGroupPasswordTitle = "ໃສ່ລະຫັດຜ່ານເຂົ້າກຸ່ມ",
    groupPasswordInputLabel = "ລະຫັດຜ່ານກຸ່ມ",
    enterGroupBtn = "ເຂົ້າກຸ່ມ",
    hidePasswordDesc = "ເຊື່ອງລະຫັດຜ່ານ",
    showPasswordDesc = "ສະແດງລະຫັດຜ່ານ",
    hasPasswordDesc = "ມີລະຫັດຜ່ານ",
    openGroupDesc = "ບໍ່ມີລະຫັດຜ່ານ",
    enterGroupDesc = "ເຂົ້າສູ່ກຸ່ມ",
    gameButtonDesc = "ເກມ I GO",
    gameHubTitle = "ໂຊນເກມ I GO",
    gameHubSubtitle = "ປຸ່ມ ແລະ ພື້ນທີ່ເກມພ້ອມໃຊ້ງານແລ້ວ ສາມາດເຊື່ອມຕໍ່ມິນິເກມເຂົ້າກັບປຸ່ມນີ້ໄດ້ທັນທີ",
    gameHubReadyBadge = "ພ້ອມໃສ່ເກມ",
    auth = AppAuthStrings(
        authWelcomeTitle = "ຍິນດີຕ້ອນຮັບສູ່ I GO",
        authWelcomeSubtitle = "ເຂົ້າສູ່ລະບົບດ້ວຍ Google ເພື່ອສ້າງກຸ່ມ ແລະ ຊິ້ງຍອດຫານຄ່າໃຊ້ຈ່າຍກັບໝູ່ແບບ Real-time ທຸກເຄື່ອງ",
        authCloudSyncBadge = "Cloud Real-Time Sync",
        authSignInGoogleBtn = "ເຂົ້າສູ່ລະບົບດ້ວຍ Google",
        authSigningInLabel = "ກຳລັງເຂົ້າສູ່ລະບົບ...",
        authPrivacyHint = "ຂໍ້ມູນກຸ່ມ ແລະ ປະຫວັດບິນຈະຖືກສຳຮອງໄວ້ເທິງ Cloud ຢ່າງປອດໄພຕາມບັນຊີຂອງທ່ານ",
        signOutDesc = "ອອກຈາກລະບົບ",
        signOutDialogTitle = "ອອກຈາກລະບົບ?",
        signOutDialogMessage = "ທ່ານຕ້ອງການອອກຈາກບັນຊີ Google ນີ້ແທ້ບໍ່? ຂໍ້ມູນກຸ່ມທັງໝົດຍັງຖືກເກັບໄວ້ເທິງ Cloud",
        signOutConfirmBtn = "ອອກຈາກລະບົບ",
        adminUsersBadgeDesc = "ເບິ່ງຈຳນວນຜູ້ໃຊ້ທັງໝົດ",
        adminUsersSheetTitle = "ສະຖິຕິຜູ້ໃຊ້ງານ I GO",
        adminTotalUsersLabel = "ຜູ້ໃຊ້ທັງໝົດ",
        adminActiveTodayLabel = "ໃຊ້ງານໃນ 24 ຊມ.",
        adminRegisteredUsersTitle = "ລາຍຊື່ຜູ້ໃຊ້ທີ່ລົງທະບຽນ",
        adminJoinedPrefix = "ເລີ່ມໃຊ້:",
        adminLastActivePrefix = "ຫຼ້າສຸດ:",
        adminEmptyUsersMsg = "ຍັງບໍ່ມີຂໍ້ມູນຜູ້ໃຊ້ງານ",
        adminSearchHint = "ຄົ້ນຫາຊື່ ຫຼື ລະຫັດ IGO-...",
        adminSearchClearDesc = "ລຶບຄຳຄົ້ນຫາ",
        adminRefreshDesc = "ໂຫຼດຂໍ້ມູນໃໝ່",
        adminLoadMoreBtn = "ໂຫຼດເພີ່ມ",
        adminShowingRange = { shown, total -> "ສະແດງ $shown ຈາກທັງໝົດ ${com.example.data.model.formatCount(total)} ຄົນ" },
        adminNoSearchResultsMsg = "ບໍ່ພົບຜູ້ໃຊ້ທີ່ຕົງກັບຄຳຄົ້ນຫາ",
        errGoogleSignInFailed = "ບໍ່ສາມາດເຂົ້າສູ່ລະບົບດ້ວຍ Google ໄດ້ ກະລຸນາລອງໃໝ່",
        errNoGoogleAccountOnDevice = "ບໍ່ພົບບັນຊີ Google/Gmail ໃນເຄື່ອງນີ້ (ໃນໂຕຈຳລອງເທິງເວັບຍັງບໍ່ມີບັນຊີຜູກໄວ້ — ໃນມືຖືຈິງທີ່ມີ Gmail ລະບົບຈະເດັ້ງໃຫ້ເລືອກອີເມວອັດຕະໂນມັດ ຫຼື ເພີ່ມບັນຊີ Google ໃນຕັ້ງຄ່າເຄື່ອງກ່ອນ)",
        errOfflineJoinNotSupported = "ໂໝດອອບໄລນ໌ບໍ່ສາມາດເຂົ້າຮ່ວມກຸ່ມອອນໄລນ໌ຂອງໝູ່ໄດ້ ກະລຸນາຜູກບັນຊີ Google ເພື່ອເຊື່ອມຕໍ່ອອນໄລນ໌",
        errNotSignedIn = "ກະລຸນາເຂົ້າສູ່ລະບົບດ້ວຍ Google ກ່ອນໃຊ້ງານ",
        authOfflineTrialBtn = "ທົດລອງໃຊ້ງານແບບອອບໄລນ໌",
        authOrDivider = "ຫຼື",
        offlineModeBannerTitle = "ໂໝດທົດລອງໃຊ້ (ອອບໄລນ໌)",
        offlineModeBannerSubtitle = "ສ້າງກຸ່ມ ເພີ່ມໝູ່ ຫານບິນ ແລະ ຫຼິ້ນເກມໄດ້ໃນເຄື່ອງນີ້ • ຜູກ Google ເພື່ອຊິງກ໌ອອນໄລນ໌",
        offlineConnectGoogleBtn = "ຜູກ Google",
        offlineExitTitle = "ອອກຈາກໂໝດທົດລອງໃຊ້?",
        offlineExitMessage = "ທ່ານຈະກັບໄປໜ້າເຂົ້າສູ່ລະບົບ ຂໍ້ມູນທົດລອງທີ່ສ້າງໄວ້ໃນເຄື່ອງນີ້ຈະຍັງຢູ່",
        offlineExitConfirmBtn = "ກັບໜ້າຫຼັກ",
        offlineDefaultName = "ຜູ້ທົດລອງໃຊ້"
    ),
    backDesc = "ກັບຄືນ",
    createGroupTitle = "ສ້າງກຸ່ມໃໝ່",
    createGroupSubtitle = "ສ້າງກຸ່ມເພື່ອຈັດການຄ່າໃຊ້ຈ່າຍຮ່ວມກັບໝູ່",
    groupNameLabel = "ຊື່ກຸ່ມ",
    groupNameHint = "ເຊັ່ນ ກິນເຂົ້າຮ່ວມກັນ, ທຣິບຫຼວງພະບາງ",
    groupIdLabel = "Group ID",
    rerollIdBtn = "ສຸ່ມໃໝ່",
    groupIdHelperText = "ລະຫັດນີ້ກວດສອບແລ້ວວ່າບໍ່ຊ້ຳກັບກຸ່ມອື່ນ ສາມາດແຊຣ໌ໃຫ້ໝູ່ເຂົ້າຮ່ວມໄດ້",
    groupPasswordOptionalLabel = "ລະຫັດຜ່ານກຸ່ມ (ບໍ່ບັງຄັບ)",
    groupPasswordOptionalHint = "ປະວ່າງໄວ້ໄດ້ຖ້າບໍ່ຕ້ອງການຕັ້ງລະຫັດຜ່ານ",
    groupCurrencyLabel = "ສະກຸນເງິນຂອງກຸ່ມ",
    groupProfilePhotoLabel = "ຮູບໂປຣໄຟລ໌ກຸ່ມ (ບໍ່ບັງຄັບ)",
    chooseGroupPhotoBtn = "ເລືອກຮູບກຸ່ມ",
    changeGroupPhotoBtn = "ປ່ຽນຮູບກຸ່ມ",
    removeGroupPhotoBtn = "ລຶບຮູບ",
    groupProfilePhotoDesc = "ຮູບໂປຣໄຟລ໌ກຸ່ມ",
    createGroupSubmit = "ສ້າງກຸ່ມ",
    waitForGroupIdError = "ກຳລັງສ້າງ Group ID ກະລຸນາລໍຖ້າ",
    loadingGroup = "ກຳລັງໂຫຼດຂໍ້ມູນກຸ່ມ...",
    backToHomeBtn = "ກັບໜ້າຫຼັກ",
    copyGroupCodeDesc = "ຄັດລອກລະຫັດກຸ່ມ",
    copyGroupPasswordDesc = "ຄັດລອກລະຫັດຜ່ານກຸ່ມ",
    noGroupPasswordBadge = "ບໍ່ມີລະຫັດ",
    groupMenuDesc = "ເມນູຈັດການກຸ່ມ",
    addFriendMenu = "ເພີ່ມໝູ່ເຂົ້າກຸ່ມ",
    groupDetailsMenu = "ລາຍລະອຽດກຸ່ມ ແລະ ລະຫັດເຂົ້າກຸ່ມ",
    deleteGroupMenu = "ລຶບກຸ່ມນີ້",
    leaveGroupMenu = "ອອກຈາກກຸ່ມ",
    addMemberShort = "ເພີ່ມ",
    youLabel = "ທ່ານ",
    billTotalTab = "ບິນທັງໝົດ",
    summaryTab = "ສະຫຼຸບຍອດ",
    expensesAddedTitle = "ລາຍການຄ່າໃຊ້ຈ່າຍ",
    emptyExpensesTitle = "ຍັງບໍ່ມີລາຍການຄ່າໃຊ້ຈ່າຍ",
    emptyExpensesSubtitle = "ກົດປຸ່ມ \"+ ເພີ່ມຄ່າໃຊ້ຈ່າຍ\" ດ້ານລຸ່ມເພື່ອບັນທຶກລາຍການທຳອິດ",
    addExpenseCta = "ເພີ່ມຄ່າໃຊ້ຈ່າຍ",
    currentSummaryTitle = "ສະຫຼຸບຍອດປັດຈຸບັນ",
    totalAmountLabel = "ຍອດລວມທັງໝົດ",
    totalPeopleLabel = "ຈຳນວນຄົນ",
    splitAmountPerPersonLabel = "ຫານຕໍ່ຄົນ",
    perPersonUnit = "ສ່ວນທີ່ຮ່ວມຫານ",
    yourCurrentDueLabel = "ຍອດທີ່ເຮົາຕ້ອງຈ່າຍປັດຈຸບັນ",
    dueStatusToPay = "ຕ້ອງຈ່າຍເພີ່ມ",
    dueStatusToReceive = "ລໍຖ້າຮັບເງິນຄືນ",
    dueStatusSettled = "ເຄຼຍຄົບແລ້ວ",
    totalSplitPerPersonLabel = "ຍອດຫານຂອງທ່ານ",
    yourCurrentValueLabel = "ຍອດສຸດທິຂອງທ່ານ",
    statusYouWillReceive = "ທ່ານຈະໄດ້ຮັບຄືນ",
    statusYouHaveToPay = "ທ່ານຕ້ອງຈ່າຍເພີ່ມ",
    statusDebtFree = "ບໍ່ມີໜີ້ຄ້າງ",
    copySummaryDesc = "ຄັດລອກສະຫຼຸບຍອດ",
    copiedSummaryMsg = "ຄັດລອກສະຫຼຸບຍອດສົ່ງໃຫ້ໝູ່ແລ້ວ",
    addedExpenseMsg = "ເພີ່ມລາຍການຄ່າໃຊ້ຈ່າຍສຳເລັດແລ້ວ",
    deletedExpenseMsg = "ລຶບລາຍການ ແລະ ຄຳນວນຍອດໃໝ່ແລ້ວ",
    savedGroupMsg = "ບັນທຶກຂໍ້ມູນກຸ່ມສຳເລັດແລ້ວ",
    settlementApprovedMsg = "ບັນທຶກການປົດໜີ້ສຳເລັດແລ້ວ",
    settlementSentMsg = "ສົ່ງຄຳຂໍປົດໜີ້ແລ້ວ ລໍຖ້າອະນຸມັດ",
    settlementApprovedAndRecalcMsg = "ອະນຸມັດປົດໜີ້ ແລະ ຄຳນວນຍອດໃໝ່ແລ້ວ",
    settlementRejectedMsg = "ປະຕິເສດຄຳຂໍປົດໜີ້ແລ້ວ",
    newDebtReliefTitle = "ຄຳຂໍປົດໜີ້ໃໝ່",
    viewRequestsBtn = "ເບິ່ງຄຳຂໍ",
    creditorsTitle = "ເຈົ້າໜີ້ (ລໍຖ້າຮັບເງິນ)",
    debtorsTitle = "ລູກໜີ້ (ຕ້ອງຈ່າຍຄືນ)",
    debtFreeTitle = "ປົດໜີ້ແລ້ວ (ບໍ່ມີຍອດຄ້າງ)",
    roleCreditor = "ເຈົ້າໜີ້",
    roleDebtor = "ລູກໜີ້",
    roleDebtFree = "ບໍ່ມີໜີ້ຄ້າງ",
    payBtn = "ຈ່າຍ",
    suggestedTransfersTitle = "ແນະນຳການໂອນເຄຼຍຍອດ",
    transferToDesc = "ໂອນໃຫ້",
    viewExpenseDetailDesc = "ເບິ່ງລາຍລະອຽດ",
    receiptThumbDesc = "ຮູບໃບບິນ",
    deleteGroupDialogTitle = "ລຶບກຸ່ມນີ້?",
    leaveGroupDialogTitle = "ອອກຈາກກຸ່ມ?",
    deleteGroupBtn = "ລຶບກຸ່ມ",
    leaveGroupBtn = "ອອກຈາກກຸ່ມ",
    billDetailsSectionTitle = "ລາຍລະອຽດບິນ",
    whoPaidAndSplitSectionTitle = "ຜູ້ຈ່າຍ & ການຫານບິນ",
    editActionLabel = "ແກ້ໄຂ",
    selectFriendBtn = "ເລືອກໝູ່",
    paymentDescriptionLabel = "ລາຍລະອຽດຄ່າໃຊ້ຈ່າຍ",
    paymentDescriptionHint = "ເຊັ່ນ ຄ່ານ້ຳກ້ອນ, ຄ່າອາຫານ, ຄ່ານ້ຳດື່ມ",
    amountLabel = "ຈຳນວນເງິນ",
    paidByLabel = "ຜູ້ຈ່າຍເງິນ",
    participantsCardLabel = "ຜູ້ຮ່ວມຮັບຜິດຊອບຄ່າໃຊ້ຈ່າຍ",
    participantsLabel = "ຜູ້ຮ່ວມຫານ",
    attachReceiptLabel = "ແນບຮູບໃບບິນ / ສະລິບໂອນເງິນ",
    takePhotoBtn = "ຖ່າຍຮູບ",
    galleryBtn = "ຄັງຮູບ",
    removePhotoBtn = "ເອົາຮູບອອກ",
    skipReceiptHint = "ສາມາດຂ້າມການແນບຮູບໃບບິນໄດ້ ຫຼື ແນບເພື່ອໃຫ້ສະມາຊິກກວດສອບຍ້ອນຫຼັງ",
    confirmBtn = "ຢືນຢັນ",
    readReceiptError = "ບໍ່ສາມາດອ່ານໄຟລ໌ຮູບໃບບິນໄດ້ ກະລຸນາລອງໃໝ່",
    cameraReceiptError = "ບໍ່ສາມາດບັນທຶກຮູບໃບບິນຈາກກ້ອງໄດ້",
    noPayerFoundError = "ບໍ່ພົບຂໍ້ມູນຜູ້ຈ່າຍເງິນ",
    selectedReceiptTitle = "ຮູບໃບບິນທີ່ເລືອກ",
    selectMembersTitle = "ເລືອກສະມາຊິກ",
    closeBtn = "ປິດ",
    participatingMembersLabel = "ສະມາຊິກທີ່ຮ່ວມຫານ",
    selectAllBtn = "ເລືອກທັງໝົດ",
    deselectAllBtn = "ຍົກເລີກທັງໝົດ",
    selectMembersInfo = "ເລືອກສະມາຊິກທີ່ຮ່ວມຮັບຜິດຊອບຄ່າໃຊ້ຈ່າຍນີ້ (ຜູ້ຈ່າຍເງິນອາດບໍ່ຈຳເປັນຕ້ອງຮ່ວມຫານນຳ)",
    payerBadge = "ຜູ້ຈ່າຍ",
    selectedDesc = "ເລືອກແລ້ວ",
    notSelectedDesc = "ບໍ່ໄດ້ເລືອກ",
    expenseDetailPaidBy = "ຜູ້ຈ່າຍເງິນ",
    expenseDetailParticipantsTitle = "ຜູ້ຮ່ວມຮັບຜິດຊອບ",
    expenseDetailReceiptTitle = "ຮູບໃບບິນ / ຫຼັກຖານການໂອນ",
    viewFullImageBtn = "ເບິ່ງຮູບຂະໜາດໃຫຍ່",
    closeBtnShort = "ປິດ",
    deleteExpenseBtn = "ລຶບລາຍການ",
    deleteExpenseConfirmTitle = "ຢືນຢັນການລຶບລາຍການ",
    roleOwnerFull = "ຜູ້ສ້າງກຸ່ມ",
    roleMemberFull = "ສະມາຊິກ",
    roleOwnerShort = "ຜູ້ສ້າງ",
    statTotalPaid = "ຈ່າຍໄປແລ້ວ",
    statTotalShare = "ສ່ວນແບ່ງທີ່ຕ້ອງຫານ",
    statNetReceive = "ຍອດຄົງເຫຼືອສຸດທິ (ຕ້ອງໄດ້ຮັບຄືນ)",
    statNetPay = "ຍອດຄົງເຫຼືອສຸດທິ (ຕ້ອງຈ່າຍເພີ່ມ)",
    statNetSettled = "ຍອດຄົງເຫຼືອສຸດທິ (ເຄຼຍຄົບແລ້ວ)",
    allMembersTitle = "ສະມາຊິກທັງໝົດ",
    removeMemberDesc = "ລຶບສະມາຊິກ",
    addMemberDialogTitle = "ເພີ່ມສະມາຊິກເຂົ້າກຸ່ມ",
    addMemberDialogSubtitle = "ເພີ່ມຊື່ໝູ່ຮ່ວມທຣິບ ຫຼື ຮ່ວມຫານຄ່າໃຊ້ຈ່າຍໃນກຸ່ມນີ້",
    memberNameLabel = "ຊື່ສະມາຊິກ",
    memberNameHint = "ເຊັ່ນ Mass, Ying, Dong",
    addBtn = "ເພີ່ມ",
    groupDetailsTitle = "ລາຍລະອຽດກຸ່ມ",
    groupHasPasswordText = "ກຸ່ມນີ້ຕັ້ງລະຫັດຜ່ານໄວ້",
    groupOpenText = "ກຸ່ມເປີດ (ບໍ່ມີລະຫັດຜ່ານ)",
    saveEditsBtn = "ບັນທຶກການແກ້ໄຂ",
    paySettlementTitle = "ຊຳລະເງິນ / ສົ່ງຄຳຂໍປົດໜີ້",
    debtReleaseTitle = "ຄຳຂໍປົດໜີ້",
    amountToBePaidLabel = "ຈຳນວນເງິນທີ່ຕ້ອງຊຳລະ",
    enterAmountHint = "ໃສ່ຈຳນວນເງິນ",
    totalDebtPrefix = "ຍອດໜີ້ທັງໝົດ",
    attachTransferSlipOptionalLabel = "ແນບສະລິບໂອນເງິນ (ບໍ່ບັງຄັບ)",
    tapToAttachPhotoTitle = "ແຕະເພື່ອແນບຮູບພາບ",
    supportedImageFormatsHint = "ຮອງຮັບໄຟລ໌ JPG, PNG ຂະໜາດບໍ່ເກີນ 5MB",
    remarksOptionalLabel = "ໝາຍເຫດ (ບໍ່ບັງຄັບ)",
    remarksHint = "ເຊັ່ນ ໂອນຜ່ານທະນາຄານ BCEL ເວລາ 12:00 ໂມງ",
    submitDebtReleaseRequestBtn = "ສົ່ງຄຳຂໍປົດໜີ້",
    transferRouteLabel = "ການໂອນຊຳລະ",
    changeRouteBtn = "ປ່ຽນ",
    remainderAdjustedTag = "ປັດເສດ",
    needTwoMembersMsg = "ຕ້ອງມີສະມາຊິກຢ່າງໜ້ອຍ 2 ຄົນໃນກຸ່ມຈຶ່ງຈະເຮັດລາຍການໂອນໄດ້",
    fromMemberLabel = "ຜູ້ໂອນຈ່າຍ (ຈາກ)",
    toMemberLabel = "ຜູ້ຮັບເງິນ (ຫາ)",
    settlementAmountLabel = "ຈຳນວນເງິນທີ່ຊຳລະ",
    settlementNoteLabel = "ໝາຍເຫດ / ເລກອ້າງອີງ (ບໍ່ບັງຄັບ)",
    settlementNoteHint = "ເຊັ່ນ ໂອນຜ່ານທະນາຄານແລ້ວ",
    takeSlipBtn = "ຖ່າຍສະລິບ",
    pickSlipBtn = "ແນບສະລິບ",
    readSlipError = "ບໍ່ສາມາດອ່ານໄຟລ໌ຮູບສະລິບໄດ້",
    cameraSlipError = "ບໍ່ສາມາດບັນທຶກຮູບສະລິບຈາກກ້ອງໄດ້",
    selectFromAndToError = "ກະລຸນາເລືອກຜູ້ໂອນ ແລະ ຜູ້ຮັບໃຫ້ຄົບ",
    sendSettlementRequestBtn = "ສົ່ງຄຳຂໍປົດໜີ້",
    settleImmediatelyBtn = "ປົດໜີ້ທັນທີ",
    noPendingRequestsMsg = "ບໍ່ມີຄຳຂໍປົດໜີ້ທີ່ລໍຖ້າກວດສອບແລ້ວ",
    rejectBtn = "ປະຕິເສດ",
    approveSettlementBtn = "ອະນຸມັດປົດໜີ້",
    waitingRecipientApproval = { "ລໍຖ້າ $it ຢືນຢັນຮັບເງິນ" },
    transferSlipTitlePrefix = "ສະລິບປົດໜີ້",
    receiptFallbackText = "ໃບບິນ",
    closeReceiptDesc = "ປິດຮູບໃບບິນ",
    justNowText = "ເມື່ອກີ້ນີ້",
    todayText = "ມື້ນີ້",
    yesterdayText = "ມື້ວານ",
    errors = AppErrorStrings(
        errLoadUser = "ບໍ່ສາມາດໂຫຼດຂໍ້ມູນຜູ້ໃຊ້ໄດ້",
        errLoadGroups = "ບໍ່ສາມາດໂຫຼດລາຍການກຸ່ມໄດ້",
        errSaveFailed = "ບັນທຶກຂໍ້ມູນບໍ່ສຳເລັດ",
        errInvalidGroupCode = "ກະລຸນາໃສ່ລະຫັດກຸ່ມໃຫ້ຄົບ 6 ຕົວ (ຕົວອັກສອນພາສາອັງກິດ ຫຼື ຕົວເລກ)",
        errGroupNotFoundPrefix = "ບໍ່ພົບກຸ່ມລະຫັດ",
        errJoinGroupFailed = "ເຂົ້າຮ່ວມກຸ່ມບໍ່ສຳເລັດ",
        errEmptyPassword = "ກະລຸນາໃສ່ລະຫັດຜ່ານກຸ່ມ",
        errWrongPassword = "ລະຫັດຜ່ານກຸ່ມບໍ່ຖືກຕ້ອງ",
        errGenerateCode = "ສ້າງລະຫັດກຸ່ມບໍ່ສຳເລັດ",
        errEmptyGroupName = "ກະລຸນາໃສ່ຊື່ກຸ່ມກ່ອນສ້າງກຸ່ມ",
        errCreateGroupFailed = "ສ້າງກຸ່ມບໍ່ສຳເລັດ",
        errCodeUsed = "ລະຫັດກຸ່ມນີ້ຖືກໃຊ້ແລ້ວ ກະລຸນາກົດສຸ່ມໃໝ່",
        errGroupDeletedOrNotFound = "ບໍ່ພົບຂໍ້ມູນກຸ່ມນີ້ ຫຼື ກຸ່ມຖືກລຶບແລ້ວ",
        errLoadGroup = "ບໍ່ສາມາດໂຫຼດຂໍ້ມູນກຸ່ມໄດ້",
        errEmptyFriendName = "ກະລຸນາໃສ່ຊື່ໝູ່",
        errAddMemberFailed = "ເພີ່ມສະມາຊິກບໍ່ສຳເລັດ",
        errEmptyExpenseDesc = "ກະລຸນາໃສ່ລາຍລະອຽດຄ່າໃຊ້ຈ່າຍ",
        errInvalidAmount = "ກະລຸນາໃສ່ຈຳນວນເງິນທີ່ຖືກຕ້ອງ ແລະ ຫຼາຍກວ່າ 0",
        errEmptyParticipants = "ກະລຸນາເລືອກສະມາຊິກທີ່ຮ່ວມຮັບຜິດຊອບຢ່າງໜ້ອຍ 1 ຄົນ",
        errSaveExpenseFailed = "ບັນທຶກລາຍການບໍ່ສຳເລັດ",
        errDeleteExpenseFailed = "ລຶບລາຍການບໍ່ສຳເລັດ",
        errUpdateGroupFailed = "ແກ້ໄຂກຸ່ມບໍ່ສຳເລັດ",
        errLeaveGroupFailed = "ອອກຈາກກຸ່ມບໍ່ສຳເລັດ",
        errDeleteGroupFailed = "ລຶບກຸ່ມບໍ່ສຳເລັດ",
        errSamePayerReceiver = "ຜູ້ໂອນ ແລະ ຜູ້ຮັບຕ້ອງເປັນຄົນລະຄົນກັນ",
        errSaveSettlementFailed = "ບັນທຶກຄຳຂໍປົດໜີ້ບໍ່ສຳເລັດ",
        errActionFailed = "ດຳເນີນການບໍ່ສຳເລັດ"
    )
)

val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    chooseLanguageTitle = "Choose Language",
    languageMenuLabel = "Language: English",
    setupTitle = "Set Your Name",
    setupSubtitle = "Enter the display name you want to use in the app",
    setupNameLabel = "Display Name",
    setupNameHint = "Your name e.g. Moss, Ying, Dong",
    setupNameEmptyError = "Please enter your name before continuing",
    pickAvatarError = "Could not read image file. Please try another photo.",
    pickAvatarDesc = "Choose profile photo",
    confirmOk = "Confirm",
    avatarUpdatedMsg = "Profile photo updated",
    editNameTitle = "Edit Display Name",
    displayNameLabel = "Display Name",
    saveBtn = "Save",
    cancelBtn = "Cancel",
    editNameDesc = "Edit display name",
    changeAvatarDesc = "Change profile photo",
    copyUserIdDesc = "Copy User ID",
    joinGroupTitle = "Join Group by Code",
    joinGroupHint = "Enter 6-character Group ID",
    joinGroupBtn = "Join",
    yourGroupsTitle = "Your Groups",
    emptyGroupsTitle = "No Expense Groups Yet",
    emptyGroupsSubtitle = "Tap \"Create Group\" below to start splitting bills with friends",
    createGroupCta = "Create Group",
    enterGroupPasswordTitle = "Enter Group Password",
    groupPasswordInputLabel = "Group Password",
    enterGroupBtn = "Enter Group",
    hidePasswordDesc = "Hide password",
    showPasswordDesc = "Show password",
    hasPasswordDesc = "Password protected",
    openGroupDesc = "Open group",
    enterGroupDesc = "Open group",
    gameButtonDesc = "I GO Games",
    gameHubTitle = "I GO Game Zone",
    gameHubSubtitle = "Your game slot is ready. Connect any mini-game directly to this button.",
    gameHubReadyBadge = "Game Slot Ready",
    auth = AppAuthStrings(
        authWelcomeTitle = "Welcome to I GO",
        authWelcomeSubtitle = "Sign in with Google to create groups and sync shared expenses with friends in real time across devices.",
        authCloudSyncBadge = "Cloud Real-Time Sync",
        authSignInGoogleBtn = "Sign in with Google",
        authSigningInLabel = "Signing in...",
        authPrivacyHint = "Your groups and bill history are securely backed up to the cloud under your account.",
        signOutDesc = "Sign out",
        signOutDialogTitle = "Sign out?",
        signOutDialogMessage = "Are you sure you want to sign out? All your groups stay safely saved in the cloud.",
        signOutConfirmBtn = "Sign out",
        adminUsersBadgeDesc = "View total users",
        adminUsersSheetTitle = "I GO User Analytics",
        adminTotalUsersLabel = "Total Users",
        adminActiveTodayLabel = "Active (24h)",
        adminRegisteredUsersTitle = "Registered Users",
        adminJoinedPrefix = "Joined:",
        adminLastActivePrefix = "Last active:",
        adminEmptyUsersMsg = "No registered users yet",
        adminSearchHint = "Search name or IGO-ID...",
        adminSearchClearDesc = "Clear search",
        adminRefreshDesc = "Refresh",
        adminLoadMoreBtn = "Load More",
        adminShowingRange = { shown, total -> "Showing $shown of ${com.example.data.model.formatCount(total)}" },
        adminNoSearchResultsMsg = "No matching users found",
        errGoogleSignInFailed = "Google sign-in failed. Please try again.",
        errNoGoogleAccountOnDevice = "No Google account found on this device. Add a Google account in device Settings (web preview emulators start without one; real phones with Gmail show the account picker automatically).",
        errOfflineJoinNotSupported = "Offline mode cannot join friends' online groups. Please sign in with Google to connect online.",
        errNotSignedIn = "Please sign in with Google to continue.",
        authOfflineTrialBtn = "Try Offline Mode",
        authOrDivider = "OR",
        offlineModeBannerTitle = "Offline Trial Mode",
        offlineModeBannerSubtitle = "Create groups, add friends, split bills & play games locally • Link Google to sync online",
        offlineConnectGoogleBtn = "Link Google",
        offlineExitTitle = "Exit Offline Trial?",
        offlineExitMessage = "You will return to the sign-in screen. Your local trial data stays saved on this device.",
        offlineExitConfirmBtn = "Back to Sign In",
        offlineDefaultName = "Trial User"
    ),
    backDesc = "Back",
    createGroupTitle = "Create New Group",
    createGroupSubtitle = "Set up a shared group to track and split expenses",
    groupNameLabel = "Group Name",
    groupNameHint = "e.g. Dining & Travel Group",
    groupIdLabel = "Group ID",
    rerollIdBtn = "Reroll",
    groupIdHelperText = "This unique code is verified and ready to share with friends",
    groupPasswordOptionalLabel = "Group Password (Optional)",
    groupPasswordOptionalHint = "Leave blank for no password",
    groupCurrencyLabel = "Group Currency",
    groupProfilePhotoLabel = "Group Profile Photo (Optional)",
    chooseGroupPhotoBtn = "Choose Group Photo",
    changeGroupPhotoBtn = "Change Photo",
    removeGroupPhotoBtn = "Remove",
    groupProfilePhotoDesc = "Group profile photo",
    createGroupSubmit = "Create Group",
    waitForGroupIdError = "Generating Group ID, please wait",
    loadingGroup = "Loading group...",
    backToHomeBtn = "Back to Home",
    copyGroupCodeDesc = "Copy Group ID",
    copyGroupPasswordDesc = "Copy Group Password",
    noGroupPasswordBadge = "No pass",
    groupMenuDesc = "Group Menu",
    addFriendMenu = "Add Friend to Group",
    groupDetailsMenu = "Group Details & Code",
    deleteGroupMenu = "Delete Group",
    leaveGroupMenu = "Leave Group",
    addMemberShort = "Add",
    youLabel = "You",
    billTotalTab = "Bill Total",
    summaryTab = "Summary",
    expensesAddedTitle = "Expenses Added",
    emptyExpensesTitle = "No Expenses Added Yet",
    emptyExpensesSubtitle = "Tap \"+ Add Expense\" below to record your first group expense",
    addExpenseCta = "Add Expense",
    currentSummaryTitle = "Current Summary",
    totalAmountLabel = "Total Amount",
    totalPeopleLabel = "Total People",
    splitAmountPerPersonLabel = "Split Amount\n(per person)",
    perPersonUnit = "Your bill share",
    yourCurrentDueLabel = "Your Current Due",
    dueStatusToPay = "You have to pay",
    dueStatusToReceive = "To receive",
    dueStatusSettled = "All settled",
    totalSplitPerPersonLabel = "Your Total Split",
    yourCurrentValueLabel = "Your current value",
    statusYouWillReceive = "You will receive",
    statusYouHaveToPay = "You have to pay",
    statusDebtFree = "Debt-free",
    copySummaryDesc = "Copy summary",
    copiedSummaryMsg = "Copied summary to clipboard",
    addedExpenseMsg = "Expense added successfully",
    deletedExpenseMsg = "Expense deleted and balances updated",
    savedGroupMsg = "Group details saved",
    settlementApprovedMsg = "Settlement recorded successfully",
    settlementSentMsg = "Debt-relief request sent for review",
    settlementApprovedAndRecalcMsg = "Settlement approved and balances updated",
    settlementRejectedMsg = "Debt-relief request declined",
    newDebtReliefTitle = "New Debt-Relief Request",
    viewRequestsBtn = "View",
    creditorsTitle = "Creditors (You receive)",
    debtorsTitle = "Debtors (You pay)",
    debtFreeTitle = "Debt-Free (No pending balance)",
    roleCreditor = "Creditor",
    roleDebtor = "Debtor",
    roleDebtFree = "Debt-free",
    payBtn = "Pay",
    suggestedTransfersTitle = "Suggested Transfers",
    transferToDesc = "Pays to",
    viewExpenseDetailDesc = "View expense detail",
    receiptThumbDesc = "Receipt thumbnail",
    deleteGroupDialogTitle = "Delete this group?",
    leaveGroupDialogTitle = "Leave this group?",
    deleteGroupBtn = "Delete",
    leaveGroupBtn = "Leave",
    billDetailsSectionTitle = "Bill Details",
    whoPaidAndSplitSectionTitle = "Payer & Split",
    editActionLabel = "Edit",
    selectFriendBtn = "Select Friend",
    paymentDescriptionLabel = "Payment Description",
    paymentDescriptionHint = "e.g. Paid for ice, Dinner, Drinks",
    amountLabel = "Amount",
    paidByLabel = "Paid By",
    participantsCardLabel = "Split Between",
    participantsLabel = "Participants",
    attachReceiptLabel = "Attach Receipt / Payment Voucher",
    takePhotoBtn = "Camera",
    galleryBtn = "Gallery",
    removePhotoBtn = "Remove Photo",
    skipReceiptHint = "Optional: attach a receipt or transfer slip for verification",
    confirmBtn = "Confirm",
    readReceiptError = "Could not read receipt photo. Please try another.",
    cameraReceiptError = "Could not capture receipt photo from camera.",
    noPayerFoundError = "Selected payer not found",
    selectedReceiptTitle = "Attached Receipt",
    selectMembersTitle = "Select Members",
    closeBtn = "Close",
    participatingMembersLabel = "Participating Members",
    selectAllBtn = "Select All",
    deselectAllBtn = "Deselect All",
    selectMembersInfo = "Choose members sharing this expense (the payer does not have to be included)",
    payerBadge = "Payer",
    selectedDesc = "Selected",
    notSelectedDesc = "Not selected",
    expenseDetailPaidBy = "Paid By",
    expenseDetailParticipantsTitle = "Participants",
    expenseDetailReceiptTitle = "Receipt / Transfer Slip",
    viewFullImageBtn = "View Full Size",
    closeBtnShort = "Close",
    deleteExpenseBtn = "Delete",
    deleteExpenseConfirmTitle = "Confirm Delete Expense",
    roleOwnerFull = "Group Owner",
    roleMemberFull = "Member",
    roleOwnerShort = "Owner",
    statTotalPaid = "Total Paid",
    statTotalShare = "Total Share",
    statNetReceive = "Net Balance (To receive)",
    statNetPay = "Net Balance (To pay)",
    statNetSettled = "Net Balance (Settled)",
    allMembersTitle = "All Members",
    removeMemberDesc = "Remove member",
    addMemberDialogTitle = "Add Member to Group",
    addMemberDialogSubtitle = "Add a friend's name to include them in expense splitting",
    memberNameLabel = "Member Name",
    memberNameHint = "e.g. Moss, Ying, Dong",
    addBtn = "Add",
    groupDetailsTitle = "Group Details",
    groupHasPasswordText = "Password protected group",
    groupOpenText = "Open group (No password)",
    saveEditsBtn = "Save Changes",
    paySettlementTitle = "Pay / Send Debt-Relief Request",
    debtReleaseTitle = "Debt Release Request",
    amountToBePaidLabel = "Amount to be Paid",
    enterAmountHint = "Enter Amount",
    totalDebtPrefix = "Total Debt",
    attachTransferSlipOptionalLabel = "Attach Transfer Slip (Optional)",
    tapToAttachPhotoTitle = "Tap to attach photo",
    supportedImageFormatsHint = "Supports JPG, PNG up to 5MB",
    remarksOptionalLabel = "Remarks (Optional)",
    remarksHint = "e.g., Transfer via BCEL on May 5, 2026 at 12:00 PM.",
    submitDebtReleaseRequestBtn = "Submit Debt Release Request",
    transferRouteLabel = "Transfer Route",
    changeRouteBtn = "Change",
    remainderAdjustedTag = "Rounded",
    needTwoMembersMsg = "At least 2 members are required to record a settlement",
    fromMemberLabel = "From (Payer)",
    toMemberLabel = "To (Receiver)",
    settlementAmountLabel = "Payment Amount",
    settlementNoteLabel = "Note / Reference (Optional)",
    settlementNoteHint = "e.g. Bank transfer completed",
    takeSlipBtn = "Take Slip",
    pickSlipBtn = "Attach Slip",
    readSlipError = "Could not read transfer slip photo",
    cameraSlipError = "Could not capture transfer slip from camera",
    selectFromAndToError = "Please select both payer and receiver",
    sendSettlementRequestBtn = "Send Request",
    settleImmediatelyBtn = "Settle Now",
    noPendingRequestsMsg = "No pending debt-relief requests",
    rejectBtn = "Decline",
    approveSettlementBtn = "Approve",
    waitingRecipientApproval = { "Waiting for $it to confirm receipt" },
    transferSlipTitlePrefix = "Transfer Slip",
    receiptFallbackText = "Receipt",
    closeReceiptDesc = "Close receipt",
    justNowText = "Just now",
    todayText = "Today",
    yesterdayText = "Yesterday",
    errors = AppErrorStrings(
        errLoadUser = "Could not load user profile",
        errLoadGroups = "Could not load groups",
        errSaveFailed = "Failed to save changes",
        errInvalidGroupCode = "Please enter a valid 6-character Group ID (letters or numbers)",
        errGroupNotFoundPrefix = "Group not found:",
        errJoinGroupFailed = "Failed to join group",
        errEmptyPassword = "Please enter the group password",
        errWrongPassword = "Incorrect group password",
        errGenerateCode = "Failed to generate Group ID",
        errEmptyGroupName = "Please enter a group name",
        errCreateGroupFailed = "Failed to create group",
        errCodeUsed = "Group ID already in use, please reroll",
        errGroupDeletedOrNotFound = "Group not found or has been deleted",
        errLoadGroup = "Could not load group details",
        errEmptyFriendName = "Please enter a friend's name",
        errAddMemberFailed = "Failed to add member",
        errEmptyExpenseDesc = "Please enter a payment description",
        errInvalidAmount = "Please enter a valid amount greater than 0",
        errEmptyParticipants = "Please select at least 1 participant",
        errSaveExpenseFailed = "Failed to save expense",
        errDeleteExpenseFailed = "Failed to delete expense",
        errUpdateGroupFailed = "Failed to update group",
        errLeaveGroupFailed = "Failed to leave group",
        errDeleteGroupFailed = "Failed to delete group",
        errSamePayerReceiver = "Payer and receiver must be different members",
        errSaveSettlementFailed = "Failed to record settlement",
        errActionFailed = "Operation failed"
    )
)

fun stringsForLanguage(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.TH -> ThaiStrings
    AppLanguage.LO -> LaoStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { ThaiStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.TH }
