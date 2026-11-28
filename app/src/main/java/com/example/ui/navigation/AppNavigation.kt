package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.auth.GoogleAuthHelper
import com.example.data.auth.GoogleAuthHelper.findActivity
import com.example.data.auth.GoogleSignInOutcome
import com.example.data.repository.AppBillRepository
import com.example.data.repository.OfflineTrialRepository
import com.example.data.repository.ShareBillRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.components.UiState
import com.example.ui.game.GameHubScreen
import com.example.ui.group.CreateGroupScreen
import com.example.ui.group.GroupMainScreen
import com.example.ui.group.GroupViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.profile.SetupProfileScreen
import com.example.ui.theme.ShareBillTheme
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_CREATE_GROUP = "create_group"
    const val ROUTE_GROUP_DETAIL = "group/{groupCode}"
    const val ROUTE_GAME_HUB = "game_hub"

    fun groupDetailRoute(groupCode: String): String = "group/$groupCode"
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val appRepo = remember(context) { ShareBillRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    val appLanguage by appRepo.observeAppLanguage().collectAsStateWithLifecycle(initialValue = AppLanguage.TH)
    val offlineTrialActive by appRepo.observeOfflineTrialActive().collectAsStateWithLifecycle(initialValue = false)
    val authUser: FirebaseUser? by appRepo.observeAuthUser().collectAsStateWithLifecycle(initialValue = appRepo.currentAuthUser())

    var isCheckingAutoSignIn by remember { mutableStateOf(authUser == null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activity) {
        if (authUser == null && activity != null) {
            isCheckingAutoSignIn = true
            GoogleAuthHelper.attemptAutoSignIn(activity)
            isCheckingAutoSignIn = false
        } else {
            isCheckingAutoSignIn = false
        }
    }

    LaunchedEffect(authUser) {
        if (authUser != null && offlineTrialActive) {
            appRepo.setOfflineTrialActive(false)
        }
    }

    ShareBillTheme(appLanguage = appLanguage) {
        val currentUser = authUser
        val strings = LocalAppStrings.current
        val triggerGoogleSignIn = {
            if (activity != null && !isSigningIn) {
                scope.launch {
                    isSigningIn = true
                    authError = null
                    when (val outcome = GoogleAuthHelper.signInWithGoogle(activity)) {
                        is GoogleSignInOutcome.Success -> {
                            appRepo.setOfflineTrialActive(false)
                        }
                        is GoogleSignInOutcome.Cancelled -> {
                            // User cancelled cleanly; no error banner needed
                        }
                        is GoogleSignInOutcome.Failure -> {
                            authError = outcome.errorCodeOrMessage
                            appRepo.setOfflineTrialActive(false)
                        }
                    }
                    isSigningIn = false
                }
            }
        }

        when {
            isCheckingAutoSignIn && currentUser == null && !offlineTrialActive -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            currentUser != null -> {
                val uid = currentUser.uid
                key(uid) {
                    MainAppContent(
                        uid = uid,
                        isOfflineTrial = false,
                        suggestedName = currentUser.displayName.orEmpty(),
                        appLanguage = appLanguage,
                        onSelectLanguage = { lang ->
                            scope.launch { appRepo.setAppLanguage(lang) }
                        },
                        onConnectGoogleClick = {},
                        onSignOut = {
                            scope.launch {
                                GoogleAuthHelper.signOut(context.applicationContext)
                            }
                        }
                    )
                }
            }

            offlineTrialActive -> {
                key(OfflineTrialRepository.OFFLINE_USER_ID) {
                    MainAppContent(
                        uid = OfflineTrialRepository.OFFLINE_USER_ID,
                        isOfflineTrial = true,
                        suggestedName = strings.offlineDefaultName,
                        appLanguage = appLanguage,
                        onSelectLanguage = { lang ->
                            scope.launch { appRepo.setAppLanguage(lang) }
                        },
                        onConnectGoogleClick = triggerGoogleSignIn,
                        onSignOut = {
                            scope.launch {
                                appRepo.setOfflineTrialActive(false)
                            }
                        }
                    )
                }
            }

            else -> {
                AuthScreen(
                    isSigningIn = isSigningIn,
                    errorMessage = authError,
                    currentLanguage = appLanguage,
                    onSelectLanguage = { lang ->
                        scope.launch { appRepo.setAppLanguage(lang) }
                    },
                    onGoogleSignInClick = triggerGoogleSignIn,
                    onOfflineTrialClick = {
                        authError = null
                        scope.launch {
                            appRepo.setOfflineTrialActive(true)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainAppContent(
    uid: String,
    isOfflineTrial: Boolean,
    suggestedName: String,
    appLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onConnectGoogleClick: () -> Unit,
    onSignOut: () -> Unit
) {
    val homeViewModel: HomeViewModel = viewModel(
        key = "home_${uid}_$isOfflineTrial",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo: AppBillRepository = if (isOfflineTrial) {
                    OfflineTrialRepository.getInstance(app)
                } else {
                    ShareBillRepository(app)
                }
                HomeViewModel(repo, uid)
            }
        }
    )

    val profileState by homeViewModel.profileState.collectAsStateWithLifecycle()
    val groupsState by homeViewModel.groupsState.collectAsStateWithLifecycle()
    val adminPanelState by homeViewModel.adminPanelState.collectAsStateWithLifecycle()
    val joinState by homeViewModel.joinState.collectAsStateWithLifecycle()
    val isSavingProfile by homeViewModel.isSavingProfile.collectAsStateWithLifecycle()
    val profileError by homeViewModel.profileError.collectAsStateWithLifecycle()
    val generatedCode by homeViewModel.generatedGroupCode.collectAsStateWithLifecycle()
    val isGeneratingCode by homeViewModel.isGeneratingCode.collectAsStateWithLifecycle()
    val isCreatingGroup by homeViewModel.isCreatingGroup.collectAsStateWithLifecycle()
    val createGroupError by homeViewModel.createGroupError.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.translateMessage(pState.message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile.displayName.isBlank()) {
                SetupProfileScreen(
                    suggestedName = suggestedName,
                    isSaving = isSavingProfile,
                    errorMessage = profileError,
                    currentLanguage = appLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onClearError = { homeViewModel.clearProfileError() },
                    onConfirmProfile = { name, avatarData ->
                        homeViewModel.saveProfile(
                            displayName = name,
                            avatarData = avatarData,
                            updateAvatar = avatarData != null
                        )
                    }
                )
            } else {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_HOME
                ) {
                    composable(AppRoutes.ROUTE_HOME) {
                        HomeScreen(
                            profile = profile,
                            groupsState = groupsState,
                            joinState = joinState,
                            isSavingProfile = isSavingProfile,
                            currentLanguage = appLanguage,
                            isAdmin = homeViewModel.isAdmin,
                            isOfflineTrial = isOfflineTrial,
                            adminPanelState = adminPanelState,
                            onOpenAdminSheet = { homeViewModel.openAdminUsersSheet() },
                            onRefreshAdminPanel = { homeViewModel.refreshAdminPanel() },
                            onAdminSearchQueryChange = { homeViewModel.updateAdminSearchQuery(it) },
                            onLoadMoreAdminUsers = { homeViewModel.loadMoreAdminUsers() },
                            onSelectLanguage = onSelectLanguage,
                            onUpdateName = { newName ->
                                homeViewModel.saveProfile(
                                    displayName = newName,
                                    avatarData = null,
                                    updateAvatar = false
                                )
                            },
                            onUpdateAvatar = { newAvatar ->
                                homeViewModel.updateAvatarOnly(profile, newAvatar)
                            },
                            onJoinByCode = { code ->
                                homeViewModel.lookupAndJoinGroup(code, profile)
                            },
                            onSubmitPassword = { group, password ->
                                homeViewModel.submitGroupPassword(group, password, profile)
                            },
                            onClearJoinState = { homeViewModel.clearJoinState() },
                            onOpenGroup = { groupCode ->
                                navController.navigate(AppRoutes.groupDetailRoute(groupCode)) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToCreateGroup = {
                                navController.navigate(AppRoutes.ROUTE_CREATE_GROUP) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenGame = {
                                navController.navigate(AppRoutes.ROUTE_GAME_HUB) {
                                    launchSingleTop = true
                                }
                            },
                            onConnectGoogleClick = onConnectGoogleClick,
                            onSignOut = onSignOut
                        )
                    }

                    composable(AppRoutes.ROUTE_CREATE_GROUP) {
                        CreateGroupScreen(
                            generatedCode = generatedCode,
                            isGeneratingCode = isGeneratingCode,
                            isCreating = isCreatingGroup,
                            errorMessage = createGroupError,
                            onEnsureCodeGenerated = { homeViewModel.prepareNewGroupCode(forceReroll = false) },
                            onRerollCode = { homeViewModel.prepareNewGroupCode(forceReroll = true) },
                            onClearError = { homeViewModel.clearCreateGroupError() },
                            onBackClick = { navController.popBackStack() },
                            onCreateGroup = { name, code, password, currency, avatarData ->
                                homeViewModel.createGroup(
                                    name = name,
                                    groupCode = code,
                                    password = password,
                                    currency = currency,
                                    avatarData = avatarData,
                                    profile = profile,
                                    onCreated = { createdCode ->
                                        navController.navigate(AppRoutes.groupDetailRoute(createdCode)) {
                                            popUpTo(AppRoutes.ROUTE_HOME) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        )
                    }

                    composable(
                        route = AppRoutes.ROUTE_GROUP_DETAIL,
                        arguments = listOf(navArgument("groupCode") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val groupCode = backStackEntry.arguments?.getString("groupCode").orEmpty()
                        val groupViewModel: GroupViewModel = viewModel(
                            key = "${uid}_${isOfflineTrial}_$groupCode",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val repo: AppBillRepository = if (isOfflineTrial) {
                                        OfflineTrialRepository.getInstance(app)
                                    } else {
                                        ShareBillRepository(app)
                                    }
                                    GroupViewModel(repo, groupCode, uid)
                                }
                            }
                        )
                        val groupUiState by groupViewModel.uiState.collectAsStateWithLifecycle()
                        val isMutating by groupViewModel.isMutating.collectAsStateWithLifecycle()
                        val actionError by groupViewModel.actionError.collectAsStateWithLifecycle()

                        GroupMainScreen(
                            uiState = groupUiState,
                            currentUserId = uid,
                            isOfflineTrial = isOfflineTrial,
                            currentLanguage = appLanguage,
                            onSelectLanguage = onSelectLanguage,
                            isMutating = isMutating,
                            actionError = actionError,
                            onClearError = { groupViewModel.clearError() },
                            onAddFriendMember = { friendName, onDone ->
                                groupViewModel.addFriendMember(friendName, onDone)
                            },
                            onRemoveMember = { memberUid -> groupViewModel.removeMember(memberUid) },
                            onAddExpense = { desc, amt, payer, participants, receipt, onDone ->
                                groupViewModel.addExpense(desc, amt, payer, participants, receipt, onDone)
                            },
                            onDeleteExpense = { expenseId, onDone ->
                                groupViewModel.deleteExpense(expenseId, onDone)
                            },
                            onUpdateGroup = { name, currency, avatarData, onDone ->
                                groupViewModel.updateGroupDetails(name, currency, avatarData, onDone)
                            },
                            onLeaveGroup = { onDone ->
                                groupViewModel.leaveGroup {
                                    onDone()
                                    navController.popBackStack(AppRoutes.ROUTE_HOME, inclusive = false)
                                }
                            },
                            onDeleteGroup = { onDone ->
                                groupViewModel.deleteGroup {
                                    onDone()
                                    navController.popBackStack(AppRoutes.ROUTE_HOME, inclusive = false)
                                }
                            },
                            onSubmitSettlement = { from, to, amt, receipt, note, autoApprove, onDone ->
                                groupViewModel.submitSettlement(from, to, amt, receipt, note, autoApprove, onDone)
                            },
                            onRespondToSettlement = { reqId, approve, onDone ->
                                groupViewModel.respondToSettlement(reqId, approve, onDone)
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.ROUTE_GAME_HUB) {
                        GameHubScreen(
                            initialLanguage = appLanguage,
                            onLanguageChanged = onSelectLanguage,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
