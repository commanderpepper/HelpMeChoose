package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.app_name
import commanderpepper.helpmechoose.resources.back
import commanderpepper.helpmechoose.resources.close
import commanderpepper.helpmechoose.resources.ic_arrow_back
import commanderpepper.helpmechoose.resources.ic_close
import commanderpepper.helpmechoose.resources.new_list
import commanderpepper.helpmechoose.resources.save
import commanderpepper.helpmechoose.ui.detail.HMCDetailUI
import commanderpepper.helpmechoose.ui.home.HMCHomeUI
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import commanderpepper.helpmechoose.ui.navigation.HomeRoute
import commanderpepper.helpmechoose.ui.navigation.NewListRoute
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import commanderpepper.helpmechoose.ui.newlist.HMCNewListUI
import commanderpepper.helpmechoose.ui.newlist.HMCNewListViewModel
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI
import commanderpepper.helpmechoose.ui.theme.HMCTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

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
    destination.hasRoute<DetailRoute>() -> NavigationIcon.BACK
    destination.hasRoute<NewListRoute>() || destination.hasRoute<SortRoute>() -> NavigationIcon.CLOSE
    else -> null
}

/** The whole app: theme, top bar and navigation between the four screens. Shared by Android and desktop. */
@Composable
fun App() {
    HMCTheme {
        AppContent()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppContent() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val isNewList = backStackEntry?.destination?.hasRoute<NewListRoute>() == true
                    Text(text = stringResource(if (isNewList) Res.string.new_list else Res.string.app_name))
                },
                actions = {
                    val entry = backStackEntry ?: return@TopAppBar
                    if (entry.destination.hasRoute<NewListRoute>()) {
                        // Same ViewModel as the New List screen: both are scoped to its back stack entry
                        val newList = koinViewModel<HMCNewListViewModel>(viewModelStoreOwner = entry)
                        val state by newList.state.collectAsStateWithLifecycle()
                        TextButton(onClick = newList::save, enabled = state.canSave) {
                            Text(text = stringResource(Res.string.save))
                        }
                    }
                },
                navigationIcon = {
                    val entry = backStackEntry ?: return@TopAppBar
                    val icon = navigationIconFor(entry.destination) ?: return@TopAppBar
                    // Ignores taps while the screen is animating away, so a double tap can't go back twice
                    IconButton(onClick = dropUnlessResumed(lifecycleOwner = entry) { navController.navigateUp() }) {
                        Icon(
                            painter = painterResource(icon.drawable),
                            contentDescription = stringResource(icon.label)
                        )
                    }
                }
            )
        },
        // safeDrawing includes the keyboard, so content and bottom buttons move above it
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        NavHost(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            navController = navController,
            startDestination = HomeRoute
        ) {
            composable<HomeRoute> {
                HMCHomeUI(
                    onHMCClick = { listId ->
                        navController.navigate(DetailRoute(listId))
                    },
                    onAddClick = {
                        navController.navigate(NewListRoute)
                    },
                    onSortClick = { listId, resume ->
                        navController.navigate(SortRoute(listId, resume))
                    }
                )
            }
            composable<NewListRoute> {
                HMCNewListUI(onListCreated = { listId ->
                    // Start sorting the new list in place of New List, so closing Sort goes home
                    navController.navigate(SortRoute(listId)) {
                        popUpTo<NewListRoute> { inclusive = true }
                    }
                })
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
}
