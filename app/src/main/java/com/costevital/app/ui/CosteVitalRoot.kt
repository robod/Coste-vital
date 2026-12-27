package com.costevital.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.costevital.app.R
import com.costevital.app.ui.calculator.CalculatorScreen
import com.costevital.app.ui.onboarding.OnboardingScreen
import com.costevital.app.ui.history.HistoryScreen
import com.costevital.app.ui.paused.PausedScreen
import com.costevital.app.ui.settings.SettingsScreen

private object Routes {
    const val CALCULATOR = "calculator"
    const val PAUSED = "paused"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class BottomItem(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
)

private val bottomItems = listOf(
    BottomItem(Routes.CALCULATOR, R.string.nav_calculator, R.drawable.ic_tab_cost),
    BottomItem(Routes.PAUSED, R.string.nav_paused, R.drawable.ic_tab_savings),
    BottomItem(Routes.HISTORY, R.string.nav_history, R.drawable.ic_tab_history),
    BottomItem(Routes.SETTINGS, R.string.nav_settings, R.drawable.ic_tab_settings),
)

/** Raíz de la UI: barra inferior con Calculadora, En pausa, Historial y Ajustes. */
@Composable
fun CosteVitalRoot(viewModel: CosteVitalViewModel) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    if (!onboardingCompleted) {
        OnboardingScreen(viewModel = viewModel)
        return
    }
    val navController = rememberNavController()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination
                bottomItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy
                            ?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painter = painterResource(item.iconRes), contentDescription = null) },
                        label = { Text(text = stringResource(item.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CALCULATOR,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.CALCULATOR) {
                CalculatorScreen(
                    viewModel = viewModel,
                    onGoToSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.PAUSED) {
                PausedScreen(
                    viewModel = viewModel,
                    onGoToSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(viewModel = viewModel)
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
