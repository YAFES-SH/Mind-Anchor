package com.example.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.Prefs
import com.example.data.RecallRepository
import com.example.security.PinStore
import com.example.ui.components.FloatingNavTab
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.theme.LocalAnimatedVisibilityScope
import com.example.ui.theme.LocalSharedTransitionScope
import com.example.ui.theme.Motion
import com.example.ui.theme.ThemeMode

private object Routes {
    const val HOME = "home"
    const val REVISE = "revise"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val DECK_DETAIL = "deck/{deckId}?source={source}&colorKey={colorKey}"
    const val CARD_EDIT = "deck/{deckId}/card?cardId={cardId}"
    const val STUDY = "study/{deckId}?cram={cram}&cardId={cardId}"

    fun deckDetail(deckId: Long, source: String = "home", colorKey: String = "mint"): String {
        val safeSource = Uri.encode(source.ifBlank { "home" })
        val safeColor = Uri.encode(colorKey.ifBlank { "mint" })
        return "deck/$deckId?source=$safeSource&colorKey=$safeColor"
    }
    fun cardEdit(deckId: Long, cardId: Long = -1L) = "deck/$deckId/card?cardId=$cardId"
    fun study(deckId: Long, cram: Boolean, cardId: Long = -1L) = "study/$deckId?cram=$cram&cardId=$cardId"
}

private val TopTabs = listOf(
    FloatingNavTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_decks"),
    FloatingNavTab(Routes.REVISE, "Revise", Icons.Rounded.FlashOn, Icons.Outlined.FlashOn, "nav_revise"),
    FloatingNavTab(Routes.STATS, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    FloatingNavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int {
    val from = TopTabs.indexOfFirst { it.route == initialState.destination.route }
    val to = TopTabs.indexOfFirst { it.route == targetState.destination.route }
    return if (from < 0 || to < 0) 0 else if (to > from) 1 else -1
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabEnter(): EnterTransition {
    val dir = tabDirection()
    return if (dir == 0) fadeIn(tween(220))
    else slideInHorizontally(Motion.slide) { dir * it / 8 } + fadeIn(tween(180))
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabExit(): ExitTransition {
    val dir = tabDirection()
    return if (dir == 0) fadeOut(tween(220), targetAlpha = 0.6f)
    else slideOutHorizontally(Motion.slide) { -dir * it / 8 } + fadeOut(tween(120))
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MindAnchorAppNav(
    repository: RecallRepository,
    prefs: Prefs,
    pinStore: PinStore,
    launchCycle: Int,
    onBeforeExternalActivity: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val sharedFactory = remember(repository) { RecallViewModelFactory(repository) }
    val decksViewModel: DecksViewModel = viewModel(
        key = "shared_decks_vm",
        factory = sharedFactory
    )
    val statsViewModel: StatsViewModel = viewModel(
        key = "shared_stats_vm",
        factory = sharedFactory
    )

    val activeTabRoute = remember(currentDestination) {
        TopTabs.firstOrNull { tab ->
            currentDestination?.hierarchy?.any { it.route == tab.route } == true
        }?.route
    }
    val showTopLevelNav = activeTabRoute != null
    val isSheetRoute = currentDestination?.route == Routes.CARD_EDIT || currentDestination?.route == Routes.STUDY

    val navigateTopTab = remember(navController) {
        { route: String ->
            val current = navController.currentDestination?.route
            if (current != route) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
    val navigateOpenDeck = remember(navController) {
        { deckId: Long, source: String, colorKey: String ->
            navController.navigate(Routes.deckDetail(deckId, source, colorKey))
        }
    }
    val navigateQuickStudy = remember(navController) {
        { deckId: Long, cram: Boolean -> navController.navigate(Routes.study(deckId, cram)) }
    }
    val navigateAllDue = remember(navController) {
        { navController.navigate(Routes.study(0L, false)) }
    }
    val navigateToSettings = remember(navigateTopTab) {
        { navigateTopTab(Routes.SETTINGS) }
    }
    val navigateToHome = remember(navigateTopTab) {
        { navigateTopTab(Routes.HOME) }
    }
    val navigatePopBack = remember(navController) {
        { navController.popBackStack(); Unit }
    }
    val toggleTheme = remember(prefs) {
        { mode: ThemeMode -> prefs.setThemeMode(mode.key) }
    }
    val dismissGuide = remember(prefs) {
        { prefs.setShowQuickGuide(false) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp
        val showRail = useRail && showTopLevelNav

        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showRail) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
        ) {
            if (showRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    TopTabs.forEach { tab ->
                        val selected = tab.route == activeTabRoute
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            enterTransition = { tabEnter() },
                            exitTransition = { tabExit() },
                            popEnterTransition = { tabEnter() },
                            popExitTransition = { tabExit() },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(Routes.HOME) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    TabPage {
                                        val homePrefs by prefs.state.collectAsStateWithLifecycle()
                                        DecksScreen(
                                            viewModel = decksViewModel,
                                            prefState = homePrefs,
                                            launchCycle = launchCycle,
                                            onOpenDeck = navigateOpenDeck,
                                            onQuickStudy = navigateQuickStudy,
                                            onStartAllDue = navigateAllDue,
                                            onOpenProfileSettings = navigateToSettings,
                                            onToggleTheme = toggleTheme,
                                            onDismissGuide = dismissGuide
                                        )
                                    }
                                }
                            }

                            composable(Routes.REVISE) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    TabPage {
                                        ReviseHubScreen(
                                            viewModel = decksViewModel,
                                            onStartAllDue = navigateAllDue,
                                            onStartDeckStudy = navigateQuickStudy,
                                            onOpenDeck = navigateOpenDeck,
                                            onGoHome = navigateToHome
                                        )
                                    }
                                }
                            }

                            composable(Routes.STATS) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    TabPage {
                                        StatsScreen(viewModel = statsViewModel)
                                    }
                                }
                            }

                            composable(Routes.SETTINGS) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    TabPage {
                                        SettingsScreen(
                                            prefs = prefs,
                                            pinStore = pinStore,
                                            repository = repository,
                                            onBeforeExternalActivity = onBeforeExternalActivity
                                        )
                                    }
                                }
                            }

                            composable(
                                route = Routes.DECK_DETAIL,
                                arguments = listOf(
                                    navArgument("deckId") { type = NavType.LongType },
                                    navArgument("source") {
                                        type = NavType.StringType
                                        defaultValue = "home"
                                    },
                                    navArgument("colorKey") {
                                        type = NavType.StringType
                                        defaultValue = "mint"
                                    }
                                ),
                                enterTransition = { fadeIn(tween(180)) },
                                exitTransition = { fadeOut(tween(120), targetAlpha = 0.65f) },
                                popEnterTransition = { EnterTransition.None },
                                popExitTransition = { fadeOut(tween(180)) }
                            ) { entry ->
                                val deckId = entry.arguments?.getLong("deckId") ?: return@composable
                                val source = Uri.decode(entry.arguments?.getString("source") ?: "home")
                                val colorKey = Uri.decode(entry.arguments?.getString("colorKey") ?: "mint")
                                val factory = remember(repository, deckId) {
                                    RecallViewModelFactory(repository = repository, deckId = deckId)
                                }
                                val vm: DeckDetailViewModel = viewModel(factory = factory)
                                val onStartStudy = remember(navController, deckId) {
                                    { cram: Boolean -> navController.navigate(Routes.study(deckId, cram)) }
                                }
                                val onAddCard = remember(navController, deckId) {
                                    { navController.navigate(Routes.cardEdit(deckId)) }
                                }
                                val onEditCard = remember(navController, deckId) {
                                    { cardId: Long -> navController.navigate(Routes.cardEdit(deckId, cardId)) }
                                }
                                val onPlayCard = remember(navController, deckId) {
                                    { cardId: Long -> navController.navigate(Routes.study(deckId, cram = true, cardId = cardId)) }
                                }
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        DeckDetailScreen(
                                            viewModel = vm,
                                            initialDeckId = deckId,
                                            initialColorKey = colorKey,
                                            sharedSource = source,
                                            onBack = navigatePopBack,
                                            onStartStudy = onStartStudy,
                                            onAddCard = onAddCard,
                                            onEditCard = onEditCard,
                                            onPlayCard = onPlayCard
                                        )
                                        if (isSheetRoute) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.14f))
                                            )
                                        }
                                    }
                                }
                            }

                            composable(
                                route = Routes.CARD_EDIT,
                                arguments = listOf(
                                    navArgument("deckId") { type = NavType.LongType },
                                    navArgument("cardId") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    }
                                ),
                                enterTransition = { slideInVertically(Motion.slide) { it } },
                                exitTransition = { fadeOut(tween(120)) },
                                popEnterTransition = { EnterTransition.None },
                                popExitTransition = { slideOutVertically(Motion.slide) { it } }
                            ) { entry ->
                                val deckId = entry.arguments?.getLong("deckId") ?: return@composable
                                val rawCardId = entry.arguments?.getLong("cardId") ?: -1L
                                val cardId = if (rawCardId > 0L) rawCardId else null
                                val factory = remember(repository, deckId, cardId) {
                                    RecallViewModelFactory(
                                        repository = repository,
                                        deckId = deckId,
                                        cardId = cardId
                                    )
                                }
                                val vm: CardEditViewModel = viewModel(factory = factory)
                                CardEditScreen(
                                    viewModel = vm,
                                    isExistingCard = cardId != null,
                                    onBeforeExternalActivity = onBeforeExternalActivity,
                                    onDone = navigatePopBack
                                )
                            }

                            composable(
                                route = Routes.STUDY,
                                arguments = listOf(
                                    navArgument("deckId") { type = NavType.LongType },
                                    navArgument("cram") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("cardId") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    }
                                ),
                                enterTransition = { slideInVertically(Motion.slide) { it } },
                                exitTransition = { fadeOut(tween(120)) },
                                popEnterTransition = { EnterTransition.None },
                                popExitTransition = { slideOutVertically(Motion.slide) { it } }
                            ) { entry ->
                                val deckId = entry.arguments?.getLong("deckId") ?: return@composable
                                val cram = entry.arguments?.getBoolean("cram") ?: false
                                val rawCardId = entry.arguments?.getLong("cardId") ?: -1L
                                val singleCardId = if (rawCardId > 0L) rawCardId else null
                                val factory = remember(repository, deckId, cram, singleCardId) {
                                    RecallViewModelFactory(
                                        repository = repository,
                                        deckId = deckId,
                                        cardId = singleCardId,
                                        cramMode = cram
                                    )
                                }
                                val vm: StudyViewModel = viewModel(factory = factory)
                                StudyScreen(
                                    viewModel = vm,
                                    onExit = navigatePopBack
                                )
                            }
                        }
                    }
                }
                if (!useRail && showTopLevelNav) {
                    FloatingPillNavBar(
                        tabs = TopTabs,
                        selectedRoute = activeTabRoute,
                        onSelectTab = navigateTopTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPage(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) { content() }
}
