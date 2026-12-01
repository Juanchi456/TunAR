package com.example.tunar.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.tunar.R
import com.example.tunar.presentation.calibration.CalibrationRoute
import com.example.tunar.presentation.calibration.CalibrationViewModel
import com.example.tunar.presentation.chromatic.ChromaticRoute
import com.example.tunar.presentation.chromatic.ChromaticViewModel
import com.example.tunar.presentation.diagnostics.CrashReportDialog
import com.example.tunar.presentation.diagnostics.CrashReportViewModel
import com.example.tunar.presentation.profiles.ProfilesRoute
import com.example.tunar.presentation.profiles.ProfilesViewModel
import com.example.tunar.presentation.tuner.TunerRoute
import com.example.tunar.presentation.tuner.TunerViewModel

object Routes {
    const val CHROMATIC = "chromatic"
    const val PRO = "pro"
    const val CALIBRATION = "calibration"
    const val PROFILES = "profiles"
}

private enum class TopLevel(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    CHROMATIC(Routes.CHROMATIC, R.string.nav_chromatic, Icons.Filled.GraphicEq),
    PRO(Routes.PRO, R.string.nav_pro, Icons.Filled.Tune),
}

/** Raíz de la UI: barra inferior Cromático/Pro (RF03) y grafo de navegación. */
@Composable
fun TunARApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TopLevel.entries.any { it.route == currentRoute }) {
                NavigationBar {
                    TopLevel.entries.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CHROMATIC,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable(Routes.CHROMATIC) {
                ChromaticRoute(viewModel = hiltViewModel<ChromaticViewModel>())
            }
            composable(Routes.PRO) {
                TunerRoute(
                    viewModel = hiltViewModel<TunerViewModel>(),
                    onOpenCalibration = { navController.navigate(Routes.CALIBRATION) },
                    onOpenProfiles = { navController.navigate(Routes.PROFILES) },
                )
            }
            composable(Routes.PROFILES) {
                ProfilesRoute(
                    viewModel = hiltViewModel<ProfilesViewModel>(),
                    // Solo saca esta pantalla: un segundo toque no puede sacar también el Modo Pro.
                    onBack = { navController.popBackStack(Routes.PROFILES, inclusive = true) },
                )
            }
            composable(Routes.CALIBRATION) {
                CalibrationRoute(
                    viewModel = hiltViewModel<CalibrationViewModel>(),
                    onBack = { navController.popBackStack(Routes.CALIBRATION, inclusive = true) },
                )
            }
        }
    }

    CrashReportDialog(viewModel = hiltViewModel<CrashReportViewModel>())
}
