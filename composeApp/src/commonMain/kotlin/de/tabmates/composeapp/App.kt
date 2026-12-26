package de.tabmates.composeapp

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import de.tabmates.composeapp.connectivity.ConnectivityBannerRoot
import de.tabmates.composeapp.deeplink.DeepLinkHandler
import de.tabmates.composeapp.deeplink.navDeepLink
import de.tabmates.composeapp.deeplink.resolveDeepLink
import de.tabmates.composeapp.di.TabMatesKoinApp
import de.tabmates.composeapp.navigation.PlatformBackHandler
import de.tabmates.composeapp.navigation.rememberGroupTwoPaneSceneStrategy
import de.tabmates.composeapp.navigation.rememberScreenTopBarNavEntryDecorator
import de.tabmates.composeapp.promo.AppPromoBannerRoot
import de.tabmates.composeapp.promo.isAndroidBrowser
import de.tabmates.composeapp.session.ReauthRoot
import de.tabmates.composeapp.session.SessionExpiredBanner
import de.tabmates.composeapp.sync.CurrencySyncCoordinator
import de.tabmates.composeapp.sync.GroupSyncCoordinator
import de.tabmates.composeapp.sync.NotificationsSyncCoordinator
import de.tabmates.composeapp.update.AppUpdateGate
import de.tabmates.core.designsystem.theme.TabMatesTheme
import de.tabmates.core.domain.preferences.ThemeMode
import de.tabmates.core.presentation.navigation.FabAction
import de.tabmates.core.presentation.navigation.LocalTopBarActionsController
import de.tabmates.core.presentation.navigation.LoggedIn
import de.tabmates.core.presentation.navigation.ScreenWithFab
import de.tabmates.core.presentation.navigation.TopBarActionsController
import de.tabmates.core.presentation.navigation.TopLevelTab
import de.tabmates.core.presentation.util.ObserveAsEvents
import de.tabmates.features.authentication.presentation.emailverification.EmailVerificationRoot
import de.tabmates.features.authentication.presentation.forgotpassword.ForgotPasswordScreenRoot
import de.tabmates.features.authentication.presentation.navigation.EmailVerification
import de.tabmates.features.authentication.presentation.navigation.InAppEmailVerification
import de.tabmates.features.authentication.presentation.navigation.Reauth
import de.tabmates.features.authentication.presentation.navigation.ReauthForgotPassword
import de.tabmates.features.authentication.presentation.navigation.ResetPassword
import de.tabmates.features.authentication.presentation.navigation.Welcome
import de.tabmates.features.authentication.presentation.navigation.authGraph
import de.tabmates.features.authentication.presentation.navigation.authSerializersModule
import de.tabmates.features.notifications.domain.NotificationDeepLinkBus
import de.tabmates.features.tabgroup.presentation.navigation.Activity
import de.tabmates.features.tabgroup.presentation.navigation.AddEntry
import de.tabmates.features.tabgroup.presentation.navigation.CreateGroup
import de.tabmates.features.tabgroup.presentation.navigation.Group
import de.tabmates.features.tabgroup.presentation.navigation.GroupDetail
import de.tabmates.features.tabgroup.presentation.navigation.Home
import de.tabmates.features.tabgroup.presentation.navigation.JoinGroup
import de.tabmates.features.tabgroup.presentation.navigation.Settings
import de.tabmates.features.tabgroup.presentation.navigation.ObserveGroupRemovals
import de.tabmates.features.tabgroup.presentation.navigation.mainGraph
import de.tabmates.features.tabgroup.presentation.navigation.mainSerializersModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.modules.plus
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.KoinApplication
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel
import org.koin.plugin.module.dsl.koinConfiguration
import tabmatesapp.composeapp.generated.resources.Res
import tabmatesapp.composeapp.generated.resources.add_entry
import tabmatesapp.composeapp.generated.resources.create_group
import tabmatesapp.composeapp.generated.resources.ic_add

private val savedStateConfiguration = SavedStateConfiguration {
    serializersModule = authSerializersModule + mainSerializersModule
}

// Deep-link definitions — mirrors the upcoming Nav3 navDeepLink<T>(basePath) API.
// TODO: Replace import with `androidx.navigation3.navDeepLink` when available.
// Matched against the user-facing public host (BASE_URL_PUBLIC, e.g. https://app.tabmates.de),
// not the backend API host — the same URL an installed app (App Links) and the web client resolve.
private val deepLinks = listOf(
    navDeepLink<EmailVerification>(basePath = "${BuildKonfig.BASE_URL_PUBLIC}/verify", pathSuffixParam = "token"),
    navDeepLink<ResetPassword>(basePath = "${BuildKonfig.BASE_URL_PUBLIC}/reset-password", pathSuffixParam = "token"),
    navDeepLink<JoinGroup>(basePath = "${BuildKonfig.BASE_URL_PUBLIC}/join", pathSuffixParam = "token"),
    navDeepLink<GroupDetail>(basePath = "${BuildKonfig.BASE_URL_PUBLIC}/groups", pathSuffixParam = "groupId"),
)

@Composable
private fun rememberEntryDecorators(backStack: NavBackStack<NavKey>): List<NavEntryDecorator<NavKey>> =
    listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
        // Last = innermost: the top bar composes inside the saveable-state/ViewModel scopes.
        rememberScreenTopBarNavEntryDecorator(backStack),
    )

private const val NAV_TRANSITION_DURATION_MS = 300
private const val PREDICTIVE_POP_EXIT_TARGET_SCALE = 0.92f

// Real keyboards are hundreds of dp tall; anything below this is a rounding remainder.
private val KEYBOARD_OPEN_THRESHOLD = 48.dp

private val navTransition: ContentTransform
    get() =
        ContentTransform(
            fadeIn(tween(NAV_TRANSITION_DURATION_MS)),
            fadeOut(tween(NAV_TRANSITION_DURATION_MS)),
        )

// All sub-animations share one duration: the predictive gesture scrubs the whole
// ContentTransform through a SeekableTransitionState, and mismatched durations hitch on settle.
private val predictivePopTransition: ContentTransform
    get() =
        ContentTransform(
            targetContentEnter = fadeIn(tween(NAV_TRANSITION_DURATION_MS)),
            initialContentExit =
                scaleOut(
                    targetScale = PREDICTIVE_POP_EXIT_TARGET_SCALE,
                    animationSpec = tween(NAV_TRANSITION_DURATION_MS),
                ) + fadeOut(tween(NAV_TRANSITION_DURATION_MS)),
        )

/**
 * @param signedInContent composed only while a session is active, for platform hooks that make no
 *   sense before that — e.g. Android asking for the notification permission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(signedInContent: @Composable () -> Unit = {}) {
    KoinApplication(
        configuration = koinConfiguration<TabMatesKoinApp>(),
    ) {
        val mainViewModel = koinViewModel<MainViewModel>()
        val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
        val darkTheme =
            when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
        // Re-apply status/navigation bar appearance on every theme change so the bars follow
        // the in-app `ThemeMode` override (Light/Dark/System) instead of the OS dark-mode flag.
        ApplySystemBars(darkTheme = darkTheme)
        TabMatesTheme(darkTheme = darkTheme) {
            if (!rememberResourcesPrimed()) return@TabMatesTheme

            // Checks for app updates on launch: native Play in-app update on eligible Android
            // devices, store-redirect dialog everywhere else.
            AppUpdateGate()

            val sessionState by mainViewModel.sessionState.collectAsStateWithLifecycle()

            if (sessionState == SessionShellState.Active) signedInContent()

            // Start sync coordinators off the main thread, post-first-frame.
            // Keeps KSafe construction + repository graph off the startup critical path.
            val koin = getKoin()
            LaunchedEffect(Unit) {
                withContext(Dispatchers.Default) {
                    koin.get<GroupSyncCoordinator>()
                    koin.get<CurrencySyncCoordinator>()
                    koin.get<NotificationsSyncCoordinator>()
                }
            }

            // Forward deep links from clicked notifications to the deep-link handler.
            LaunchedEffect(Unit) {
                koin.get<NotificationDeepLinkBus>().deepLinks.collect { uri ->
                    DeepLinkHandler.onDeepLink(uri)
                }
            }

            // An expired session still counts: its data is on the device, so the app opens on it
            // rather than throwing the user back to the welcome screen.
            val startDestination = if (sessionState.hasLocalSession) Home else Welcome
            val backStack = rememberNavBackStack(configuration = savedStateConfiguration, startDestination)
            val currentKey = backStack.lastOrNull()

            // Bridge the browser Back button to the Nav3 back stack (web only; no-op on other
            // targets). Enabled only when there is something to pop — at the root, Back keeps
            // the user in the app instead of unloading it.
            PlatformBackHandler(
                enabled = backStack.size > 1,
                onBack = { backStack.removeLastOrNull() },
            )

            // Navigate to Welcome when the account is really gone (signed out, deleted). An
            // *expired* session deliberately does not land here: the shell branch below keys off
            // `currentKey is LoggedIn`, so staying put is what keeps the app usable on local data
            // behind the re-auth banner.
            ObserveAsEvents(mainViewModel.sessionState) {
                if (!it.hasLocalSession && currentKey is LoggedIn) {
                    backStack.clear()
                    backStack.add(Welcome)
                }
            }

            DisposableEffect(Unit) {
                DeepLinkHandler.listener = listener@{ uri ->
                    val resolvedKey = resolveDeepLink(uri, deepLinks) ?: return@listener
                    val hasLocalSession = mainViewModel.sessionState.value.hasLocalSession
                    // A guest confirming their upgrade link is signed in the whole time and must
                    // come back to the app, not to a Welcome screen they never left, so the
                    // confirmation runs on the logged-in twin route the shell can render.
                    val navKey =
                        if (resolvedKey is EmailVerification && hasLocalSession) {
                            InAppEmailVerification(resolvedKey.token)
                        } else {
                            resolvedKey
                        }
                    if (navKey is LoggedIn && !hasLocalSession) {
                        mainViewModel.setPendingPostAuthNavKey(navKey)
                        backStack.clear()
                        backStack.add(Welcome)
                    } else {
                        backStack.clear()
                        // What sits *under* the deep-linked screen is where closing it returns to.
                        // It follows the key's own graph, which is the only one whose entries the
                        // surrounding NavDisplay knows how to build.
                        backStack.add(if (navKey is LoggedIn) Home else Welcome)
                        backStack.add(navKey)
                    }
                }
                onDispose {
                    DeepLinkHandler.listener = null
                }
            }

            val topLevelTabs = remember { listOf(Home, Activity, Group, Settings) }
            val snackbarHostState = remember { SnackbarHostState() }
            val appScope = rememberCoroutineScope()
            // Above both adaptive layouts on purpose: each builds its own mainGraph, and observing
            // per layout would announce the same removal twice.
            ObserveGroupRemovals(backStack = backStack, snackbarHostState = snackbarHostState)
            val isAndroidBrowser = remember { isAndroidBrowser() }
            val hasOpaqueSystemNavigationBar = remember { hasOpaqueSystemNavigationBar() }

            if (currentKey is LoggedIn) {
                val topBarActions = remember { TopBarActionsController() }
                // Hide the navigation bar while typing: the keyboard already owns the bottom of
                // the screen, and stacking the bar on top of it would eat another ~88dp from the
                // screen the user is filling in. A threshold, not > 0: the browser can report the
                // sub-pixel gap between its integer innerHeight and the canvas as a 1px keyboard.
                val density = LocalDensity.current
                val isKeyboardOpen =
                    WindowInsets.ime.getBottom(density) > with(density) { KEYBOARD_OPEN_THRESHOLD.roundToPx() }
                val navigationSuiteType =
                    if (isKeyboardOpen) {
                        NavigationSuiteType.None
                    } else {
                        NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
                    }
                NavigationSuiteScaffold(
                    // Lifts the whole shell above the keyboard. Applied here, at the node flush
                    // with the window, so the padding equals the keyboard height exactly; further
                    // in it would sit above the navigation bar and over-pad by that bar's height.
                    modifier = Modifier.imePadding(),
                    navigationSuiteType = navigationSuiteType,
                    navigationSuiteColors =
                        if (hasOpaqueSystemNavigationBar) {
                            NavigationSuiteDefaults.colors(
                                shortNavigationBarContainerColor = MaterialTheme.colorScheme.background,
                            )
                        } else {
                            NavigationSuiteDefaults.colors()
                        },
                    navigationItems = {
                        // The tab the stack is currently under, not just the top key: on wide
                        // windows the Groups tab keeps a GroupDetail entry stacked on it to fill
                        // the detail pane, and the rail must stay lit through that.
                        val activeTab = backStack.lastOrNull { it is TopLevelTab }
                        topLevelTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationSuiteItem(
                                selected = selected,
                                onClick = {
                                    // Drop the whole current tab section, not just the tab key —
                                    // otherwise its detail entries outlive it and resurface
                                    // full-screen when backing out of the new tab.
                                    val tabIndex = backStack.indexOfLast { it is TopLevelTab }
                                    if (tabIndex >= 0) {
                                        while (backStack.size > tabIndex) backStack.removeLastOrNull()
                                    }
                                    backStack.add(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label.asString(),
                                    )
                                },
                                label = { Text(tab.label.asString()) },
                            )
                        }
                    },
                    primaryActionContent = {
                        val fabScreen = currentKey as? ScreenWithFab
                        if (fabScreen != null) {
                            FloatingActionButton(
                                modifier = Modifier.padding(start = 16.dp),
                                onClick = {
                                    when (val action = fabScreen.fabAction) {
                                        FabAction.CreateGroup -> backStack.add(CreateGroup)
                                        is FabAction.AddEntry -> backStack.add(AddEntry(action.groupId))
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.ic_add),
                                    contentDescription = when (fabScreen.fabAction) {
                                        FabAction.CreateGroup -> stringResource(Res.string.create_group)
                                        is FabAction.AddEntry -> stringResource(Res.string.add_entry)
                                    },
                                )
                            }
                        } else if (navigationSuiteType != NavigationSuiteType.NavigationBar) {
                            // Reserve the FAB's footprint so the navigation rail/drawer items don't
                            // jump vertically when the FAB is shown/hidden across tabs.
                            Spacer(modifier = Modifier.padding(start = 16.dp).size(56.dp))
                        }
                    },
                ) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { paddingValues ->
                        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                            if (sessionState == SessionShellState.Stale) {
                                SessionExpiredBanner(
                                    onSignInClick = { backStack.add(Reauth) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                ConnectivityBannerRoot(modifier = Modifier.fillMaxWidth())
                            }
                            // Web-only, and never while the session is stale: the re-auth banner
                            // above is the one thing the user has to act on, so nothing else gets
                            // to ask for a tap at the same time.
                            if (isAndroidBrowser && sessionState != SessionShellState.Stale) {
                                AppPromoBannerRoot(modifier = Modifier.fillMaxWidth())
                            }
                            CompositionLocalProvider(LocalTopBarActionsController provides topBarActions) {
                                NavDisplay(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    backStack = backStack,
                                    onBack = { backStack.removeLastOrNull() },
                                    entryDecorators = rememberEntryDecorators(backStack),
                                    sceneStrategies = listOf(rememberGroupTwoPaneSceneStrategy()),
                                    transitionSpec = { navTransition },
                                    popTransitionSpec = { navTransition },
                                    predictivePopTransitionSpec = { _ -> predictivePopTransition },
                                    entryProvider = entryProvider {
                                        mainGraph(
                                            backStack = backStack,
                                            snackbarHostState = snackbarHostState,
                                            appScope = appScope,
                                        )
                                        // Registered here rather than in `authGraph`: these routes
                                        // are reached *from* the logged-in shell, which is served
                                        // by this entry provider.
                                        entry<Reauth> {
                                            ReauthRoot(
                                                backStack = backStack,
                                                snackbarHostState = snackbarHostState,
                                            )
                                        }
                                        entry<ReauthForgotPassword> {
                                            ForgotPasswordScreenRoot()
                                        }
                                        entry<InAppEmailVerification> {
                                            EmailVerificationRoot(
                                                token = it.token,
                                                backStack = backStack,
                                                // The session outlives the link, so leaving the
                                                // screen just uncovers the app underneath it.
                                                onExitClick = { backStack.removeLastOrNull() },
                                                // A confirmed guest upgrade started on Settings and
                                                // is only visible there — the banner and the
                                                // profile card's prompt are gone. Popping would
                                                // land on Home, which the deep link seeded
                                                // underneath.
                                                onContinueClick = {
                                                    backStack.clear()
                                                    backStack.add(Settings)
                                                },
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    // safeDrawing covers the keyboard as well as the system bars, so the auth
                    // screens keep their content above whichever is showing.
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) {
                    NavDisplay(
                        modifier = Modifier.fillMaxSize().padding(it),
                        backStack = backStack,
                        entryDecorators = rememberEntryDecorators(backStack),
                        transitionSpec = { navTransition },
                        popTransitionSpec = { navTransition },
                        predictivePopTransitionSpec = { _ -> predictivePopTransition },
                        onBack = { backStack.removeLastOrNull() },
                        entryProvider = entryProvider {
                            authGraph(
                                backStack = backStack,
                                onGuestClick = {
                                    backStack.clear()
                                    backStack.add(Home)
                                    mainViewModel.consumePendingPostAuthNavKey()?.let(backStack::add)
                                },
                                onLoginSuccess = {
                                    backStack.clear()
                                    backStack.add(Home)
                                    mainViewModel.consumePendingPostAuthNavKey()?.let(backStack::add)
                                },
                                snackbarHostState = snackbarHostState,
                            )
                        }
                    )
                }
            }
        }
    }
}
