package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.window.core.layout.WindowSizeClass
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.app_name
import commanderpepper.helpmechoose.resources.back
import commanderpepper.helpmechoose.resources.close
import commanderpepper.helpmechoose.resources.copied
import commanderpepper.helpmechoose.resources.copy_list
import commanderpepper.helpmechoose.resources.edit_list
import commanderpepper.helpmechoose.resources.ic_arrow_back
import commanderpepper.helpmechoose.resources.ic_close
import commanderpepper.helpmechoose.resources.ic_copy
import commanderpepper.helpmechoose.resources.ic_edit
import commanderpepper.helpmechoose.resources.ic_settings
import commanderpepper.helpmechoose.resources.new_list
import commanderpepper.helpmechoose.resources.pick_a_list
import commanderpepper.helpmechoose.resources.save
import commanderpepper.helpmechoose.resources.settings
import commanderpepper.helpmechoose.ui.detail.HMCDetailUI
import commanderpepper.helpmechoose.ui.detail.HMCDetailUIState
import commanderpepper.helpmechoose.ui.detail.HMCDetailViewModel
import commanderpepper.helpmechoose.ui.edit.HMCEditListUI
import commanderpepper.helpmechoose.ui.edit.HMCEditListViewModel
import commanderpepper.helpmechoose.ui.home.HMCHomeUI
import commanderpepper.helpmechoose.ui.home.HMCHomeViewModel
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import commanderpepper.helpmechoose.ui.navigation.EditListRoute
import commanderpepper.helpmechoose.ui.navigation.HomeRoute
import commanderpepper.helpmechoose.ui.navigation.NewListRoute
import commanderpepper.helpmechoose.ui.navigation.SettingsRoute
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import commanderpepper.helpmechoose.ui.newlist.HMCNewListUI
import commanderpepper.helpmechoose.ui.newlist.HMCNewListViewModel
import commanderpepper.helpmechoose.ui.newlist.ListFormViewModel
import commanderpepper.helpmechoose.ui.settings.HMCSettingsUI
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI
import commanderpepper.helpmechoose.ui.theme.HMCTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

/** Test tags for the two-pane layout. */
object AppTags {
    const val HOME_PANE = "home-pane"
    const val PLACEHOLDER = "pick-a-list"
}

/** Width of Home's pane when it sits beside another screen. */
private val HomePaneWidth = 360.dp

/**
 * The top bar's navigation icon. Screens you move to get a back arrow; tasks you finish or abandon
 * (making a list, sorting one) get a close icon, as in Material's full-screen dialog pattern.
 */
private enum class NavigationIcon(val drawable: DrawableResource, val label: StringResource) {
    BACK(Res.drawable.ic_arrow_back, Res.string.back),
    CLOSE(Res.drawable.ic_close, Res.string.close)
}

/** The home screen is the top level, so it gets no icon. */
private fun navigationIconFor(destination: NavDestination): NavigationIcon? = when {
    destination.hasRoute<DetailRoute>() || destination.hasRoute<SettingsRoute>() -> NavigationIcon.BACK
    destination.hasRoute<NewListRoute>() || destination.hasRoute<EditListRoute>() ||
        destination.hasRoute<SortRoute>() -> NavigationIcon.CLOSE
    else -> null
}

/** The list open in Detail, Edit List or Sort, if any. */
private fun NavBackStackEntry.openListId(): String? = when {
    destination.hasRoute<DetailRoute>() -> toRoute<DetailRoute>().listId
    destination.hasRoute<EditListRoute>() -> toRoute<EditListRoute>().listId
    destination.hasRoute<SortRoute>() -> toRoute<SortRoute>().listId
    else -> null
}

/**
 * The whole app: theme, top bar and navigation between the six screens. Shared by Android and desktop.
 *
 * On a wide window (840dp and up: tablets, unfolded foldables, wide desktop windows) Home stays on
 * the left and the other screens open beside it. [twoPanes] forces one layout or the other, for
 * tests; null decides from the window's width.
 */
@Composable
fun App(twoPanes: Boolean? = null) {
    HMCTheme {
        AppContent(
            twoPanes = twoPanes ?: currentWindowAdaptiveInfoV2().windowSizeClass
                .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
        )
    }
}

/**
 * One back stack, the same shape in both layouts, so resizing the window or unfolding a foldable
 * only changes how it's shown. With two panes, Home has a pane of its own and the back stack is
 * shown beside it; where the back stack is at Home, that pane shows a placeholder instead.
 */
@Composable
private fun AppContent(twoPanes: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Confirms copying a list, in whichever pane holds the back stack
    val snackbarHostState = remember { SnackbarHostState() }

    if (twoPanes) {
        Row(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.width(HomePaneWidth).fillMaxHeight().testTag(AppTags.HOME_PANE),
                topBar = {
                    PaneTopBar(
                        entry = null,
                        navController = navController,
                        sides = WindowInsetsSides.Start,
                        settingsOpen = backStackEntry?.destination?.hasRoute<SettingsRoute>() == true
                    )
                },
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top)
            ) { innerPadding ->
                // Shares Home's ViewModel with the back stack's Home entry, which is always at its bottom
                val homeEntry = backStackEntry?.let { navController.homeEntry() }
                if (homeEntry != null) {
                    Home(
                        modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                        navController = navController,
                        viewModel = koinViewModel(viewModelStoreOwner = homeEntry),
                        selectedListId = backStackEntry?.openListId()
                    )
                }
            }
            VerticalDivider()
            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                topBar = {
                    PaneTopBar(
                        entry = backStackEntry,
                        navController = navController,
                        sides = WindowInsetsSides.End,
                        // Home is right beside it, so Detail needs no back arrow
                        showBack = false,
                        showAppName = false,
                        snackbarHostState = snackbarHostState
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.windowInsetsPadding(BottomInsets)) },
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Top)
            ) { innerPadding ->
                AppNavHost(
                    modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                    navController = navController,
                    twoPanes = true
                )
            }
        }
    } else {
        Scaffold(
            topBar = {
                PaneTopBar(
                    entry = backStackEntry,
                    navController = navController,
                    sides = WindowInsetsSides.Horizontal,
                    snackbarHostState = snackbarHostState
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.windowInsetsPadding(BottomInsets)) },
            // The bottom (gesture bar and keyboard) is left to each screen, so lists can scroll behind the bar
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        ) { innerPadding ->
            AppNavHost(
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                navController = navController,
                twoPanes = false
            )
        }
    }
}

/** The Home entry at the bottom of the back stack, once the graph is set up. */
private fun NavHostController.homeEntry(): NavBackStackEntry? =
    runCatching { getBackStackEntry<HomeRoute>() }.getOrNull()

/**
 * A top bar for the screen in [entry]: its title, its back or close icon, and its actions: Save on New List and
 * Edit List, copy and the pencil on Detail. With no entry it's just the app's name, for Home's own pane. [sides] limits the window insets it pads
 * for to the edges of the window it touches.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaneTopBar(
    entry: NavBackStackEntry?,
    navController: NavHostController,
    sides: WindowInsetsSides,
    showBack: Boolean = true,
    showAppName: Boolean = true,
    snackbarHostState: SnackbarHostState? = null,
    settingsOpen: Boolean = false
) {
    TopAppBar(
        windowInsets = TopAppBarDefaults.windowInsets.only(sides + WindowInsetsSides.Top),
        title = {
            val destination = entry?.destination
            when {
                destination?.hasRoute<NewListRoute>() == true -> Text(text = stringResource(Res.string.new_list))
                destination?.hasRoute<EditListRoute>() == true -> Text(text = stringResource(Res.string.edit_list))
                destination?.hasRoute<SettingsRoute>() == true -> Text(text = stringResource(Res.string.settings))
                showAppName -> Text(text = stringResource(Res.string.app_name))
            }
        },
        actions = {
            // Home's bar, in its own pane (no entry) or on its own: the gear. Not on the placeholder beside it.
            val isHome = entry == null || (showAppName && entry.destination.hasRoute<HomeRoute>())
            if (isHome) {
                SettingsButton(navController = navController, selected = settingsOpen)
                return@TopAppBar
            }
            val destination = entry.destination
            when {
                // Same ViewModel as the form below: both are scoped to its back stack entry
                destination.hasRoute<NewListRoute>() ->
                    SaveButton(koinViewModel<HMCNewListViewModel>(viewModelStoreOwner = entry))
                destination.hasRoute<EditListRoute>() ->
                    SaveButton(koinViewModel<HMCEditListViewModel>(viewModelStoreOwner = entry))
                destination.hasRoute<DetailRoute>() -> {
                    val listId = entry.toRoute<DetailRoute>().listId
                    if (snackbarHostState != null) CopyListButton(entry, snackbarHostState)
                    IconButton(onClick = dropUnlessResumed(lifecycleOwner = entry) {
                        navController.navigate(EditListRoute(listId))
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_edit),
                            contentDescription = stringResource(Res.string.edit_list)
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (entry == null) return@TopAppBar
            val icon = navigationIconFor(entry.destination) ?: return@TopAppBar
            if (icon == NavigationIcon.BACK && !showBack) return@TopAppBar
            // Ignores taps while the screen is animating away, so a double tap can't go back twice
            IconButton(onClick = dropUnlessResumed(lifecycleOwner = entry) { navController.navigateUp() }) {
                Icon(
                    painter = painterResource(icon.drawable),
                    contentDescription = stringResource(icon.label)
                )
            }
        }
    )
}

/**
 * The gear on Home's top bar, opening Settings. [selected] shows it as on while Settings is open
 * beside Home on a wide window, like the open list's card. Settings replaces whatever was open
 * beside Home, and opening it again while it's open does nothing.
 */
@Composable
private fun SettingsButton(navController: NavHostController, selected: Boolean) {
    IconToggleButton(
        checked = selected,
        onCheckedChange = {
            navController.navigate(SettingsRoute) {
                popUpTo<HomeRoute>()
                launchSingleTop = true
            }
        },
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Icon(painter = painterResource(Res.drawable.ic_settings), contentDescription = stringResource(Res.string.settings))
    }
}

/**
 * Copies the list in Detail to the clipboard as plain text (see [HMCDetailListUI.exportText]),
 * confirming it with a snackbar unless the system confirms copies itself.
 */
@Composable
private fun CopyListButton(entry: NavBackStackEntry, snackbarHostState: SnackbarHostState) {
    // Same ViewModel as the Detail screen below: both are scoped to its back stack entry
    val detail = koinViewModel<HMCDetailViewModel>(viewModelStoreOwner = entry)
    val state by detail.hmcDetailUIState.collectAsStateWithLifecycle()
    val text = (state as? HMCDetailUIState.Success)?.hmcDetailList?.exportText ?: return
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.copied)
    IconButton(onClick = {
        scope.launch {
            clipboard.setClipEntry(plainTextClipEntry(text))
            if (!systemConfirmsCopies) snackbarHostState.showSnackbar(copied)
        }
    }) {
        Icon(painter = painterResource(Res.drawable.ic_copy), contentDescription = stringResource(Res.string.copy_list))
    }
}

/** Save for New List and Edit List, on while the form can be saved. */
@Composable
private fun SaveButton(form: ListFormViewModel) {
    val state by form.state.collectAsStateWithLifecycle()
    TextButton(onClick = form::save, enabled = state.canSave) {
        Text(text = stringResource(Res.string.save))
    }
}

/** The back stack's screens. With [twoPanes], Home is in a pane of its own, so its place here shows a placeholder. */
@Composable
private fun AppNavHost(modifier: Modifier, navController: NavHostController, twoPanes: Boolean) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = HomeRoute
    ) {
        composable<HomeRoute> {
            if (twoPanes) Placeholder() else Home(navController = navController)
        }
        composable<NewListRoute> {
            HMCNewListUI(onListCreated = { listId ->
                // Start sorting the new list in place of New List, so closing Sort goes home
                navController.navigate(SortRoute(listId)) {
                    popUpTo<NewListRoute> { inclusive = true }
                }
            })
        }
        composable<EditListRoute> {
            HMCEditListUI(
                onSaved = { listId ->
                    // Back to the list's Detail: the one it was opened from, or one in its place
                    val fromDetail = navController.previousBackStackEntry?.destination?.hasRoute<DetailRoute>() == true
                    if (fromDetail) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(DetailRoute(listId)) {
                            popUpTo<EditListRoute> { inclusive = true }
                        }
                    }
                },
                onMissing = { navController.popBackStack() }
            )
        }
        composable<SettingsRoute> {
            HMCSettingsUI()
        }
        composable<DetailRoute> { entry ->
            HMCDetailUI(reveal = entry.toRoute<DetailRoute>().reveal, onSortClick = { listId, resume ->
                navController.navigate(SortRoute(listId, resume))
            })
        }
        composable<SortRoute> { entry ->
            val listId = entry.toRoute<SortRoute>().listId
            HMCSortListUI(doneSorting = {
                // Show the results in place of Sort. If Sort was opened from this list's Detail,
                // replace that too, so Back goes home rather than to a second copy of it.
                val fromDetail = navController.previousBackStackEntry?.destination?.hasRoute<DetailRoute>() == true
                navController.navigate(DetailRoute(listId, reveal = true)) {
                    if (fromDetail) popUpTo<DetailRoute> { inclusive = true } else popUpTo<SortRoute> { inclusive = true }
                }
            })
        }
    }
}

/**
 * Home, opening each screen on top of Home itself. With two panes, Home stays visible, so opening
 * one list after another replaces the screen beside it rather than piling them up behind it.
 */
@Composable
private fun Home(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    viewModel: HMCHomeViewModel = koinViewModel(),
    selectedListId: String? = null
) {
    fun open(route: Any) = navController.navigate(route) { popUpTo<HomeRoute>() }
    HMCHomeUI(
        modifier = modifier,
        hmcHomeViewModel = viewModel,
        selectedListId = selectedListId,
        onHMCClick = { listId -> open(DetailRoute(listId)) },
        onAddClick = { open(NewListRoute) },
        onEditClick = { listId -> open(EditListRoute(listId)) },
        onSortClick = { listId, resume -> open(SortRoute(listId, resume)) }
    )
}

/** The second pane while nothing is open beside Home. */
@Composable
private fun Placeholder() {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp).testTag(AppTags.PLACEHOLDER), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.pick_a_list),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
