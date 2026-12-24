package commanderpepper.helpmechoose

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import commanderpepper.helpmechoose.ui.detail.HMCDetailUI
import commanderpepper.helpmechoose.ui.home.HMCHomeUI
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import commanderpepper.helpmechoose.ui.navigation.HomeRoute
import commanderpepper.helpmechoose.ui.navigation.NewListRoute
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import commanderpepper.helpmechoose.ui.newlist.HMCNewListUI
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // The top bar is dark teal, so the status bar icons stay light in both themes
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            val navController = rememberNavController()

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(text = stringResource(id = R.string.app_name)) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colorResource(id = R.color.colorPrimary),
                            titleContentColor = androidx.compose.ui.graphics.Color.White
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
    }
}
