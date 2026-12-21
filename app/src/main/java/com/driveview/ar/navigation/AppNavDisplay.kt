package com.driveview.ar.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.driveview.ar.feature.ar.ArScreen
import com.driveview.ar.feature.auth.LoginScreen
import com.driveview.ar.feature.cardetail.CarDetailScreen
import com.driveview.ar.feature.listings.ListingsScreen
import com.driveview.ar.feature.recognition.RecognitionScreen
import com.driveview.ar.feature.search.SearchScreen

@Composable
fun AppNavDisplay() {
    val backStack = rememberNavBackStack(Login)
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
                entry<Login> {
                    LoginScreen(onSignIn = { backStack.replaceAll(Search) })
                }
                entry<Search> {
                    SearchScreen(
                        onShowCars = { backStack.openTab(Listings) },
                        onScan = { backStack.openTab(Recognition) }
                    )
                }
                entry<Listings> {
                    ListingsScreen(onOpenCar = { backStack.open(CarDetail(it)) })
                }
                entry<CarDetail> { route ->
                    CarDetailScreen(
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

internal fun MutableList<NavKey>.replaceAll(route: NavKey) {
    add(route)
    while (size > 1) removeAt(0)
}

internal fun MutableList<NavKey>.openTab(route: NavKey) {
    while (size > 1) removeAt(lastIndex)
    if (route != first()) add(route)
}
