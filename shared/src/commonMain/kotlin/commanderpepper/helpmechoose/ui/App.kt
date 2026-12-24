package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.app_name
import commanderpepper.helpmechoose.ui.detail.HMCDetailUI
import commanderpepper.helpmechoose.ui.home.HMCHomeUI
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import commanderpepper.helpmechoose.ui.navigation.HomeRoute
import commanderpepper.helpmechoose.ui.navigation.NewListRoute
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import commanderpepper.helpmechoose.ui.newlist.HMCNewListUI
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI
import org.jetbrains.compose.resources.stringResource

/** The app's teal brand colour, used for the top bar. */
val HMCPrimaryColor = Color(0xFF008577)

/** The whole app: top bar and navigation between the four screens. Shared by Android and desktop. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val navController = rememberNavController()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(Res.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = HMCPrimaryColor,
                    titleContentColor = Color.White
                )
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
                    onSortClick = { listId ->
                        navController.navigate(SortRoute(listId))
                    }
                )
            }
            composable<NewListRoute> {
                HMCNewListUI(onListCreated = { navController.navigateUp() })
            }
            composable<DetailRoute> {
                HMCDetailUI(onSortClick = { listId ->
                    navController.navigate(SortRoute(listId))
                })
            }
            composable<SortRoute> {
                HMCSortListUI(doneSorting = {
                    navController.navigateUp()
                })
            }
        }
    }
}
