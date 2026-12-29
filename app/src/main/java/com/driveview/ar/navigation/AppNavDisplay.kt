package com.driveview.ar.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.driveview.ar.feature.ar.ArScreen
import com.driveview.ar.feature.auth.presentation.AuthGateViewModel
import com.driveview.ar.feature.auth.presentation.LoginScreen
import com.driveview.ar.feature.cardetail.presentation.CarDetailScreen
import com.driveview.ar.feature.listings.presentation.ListingsScreen
import com.driveview.ar.feature.recognition.RecognitionScreen
import com.driveview.ar.feature.search.presentation.SearchScreen

/** Shows the login screen or the app, depending on whether there is a session. */
@Composable
fun DriveViewContent(viewModel: AuthGateViewModel = hiltViewModel()) {
    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    when (isSignedIn) {
        null -> Unit
        false -> Scaffold { LoginScreen(Modifier.padding(it).consumeWindowInsets(it).imePadding()) }
        true -> AppNavDisplay(onSignOut = viewModel::onSignOut)
    }
}

@Composable
private fun AppNavDisplay(onSignOut: () -> Unit) {
    val backStack = rememberNavBackStack(Search)
    val currentTab = Tab.entries.find { it.route == backStack.last() }

    Scaffold(
        bottomBar = {
            if (currentTab != null) AppBottomBar(currentTab) { backStack.openTab(it.route) }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<Search> {
                    SearchScreen(
                        onShowCars = { backStack.openTab(Listings) },
                        onScan = { backStack.openTab(Recognition) },
                        onSignOut = onSignOut
                    )
                }
                entry<Listings> {
                    ListingsScreen(
                        onOpenCar = { backStack.open(CarDetail(it)) },
                        onEditFilters = { backStack.openTab(Search) }
                    )
                }
                entry<CarDetail> { route ->
                    CarDetailScreen(
                        carId = route.id,
                        onBack = { backStack.close(route) },
                        onViewInAr = { backStack.open(ArPreview(route.id)) }
                    )
                }
                entry<ArPreview> { route ->
                    ArScreen(onBack = { backStack.close(route) })
                }
                entry<Recognition> {
                    RecognitionScreen()
                }
            }
        )
    }
}

internal fun MutableList<NavKey>.open(route: NavKey) {
    if (last() != route) add(route)
}

internal fun MutableList<NavKey>.close(route: NavKey) {
    if (size > 1 && last() == route) removeAt(lastIndex)
}

internal fun MutableList<NavKey>.openTab(route: NavKey) {
    while (size > 1) removeAt(lastIndex)
    if (route != first()) add(route)
}
