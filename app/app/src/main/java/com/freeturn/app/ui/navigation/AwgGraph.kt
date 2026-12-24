package com.freeturn.app.ui.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.freeturn.app.ui.screens.awg.AwgScreen
import com.freeturn.app.viewmodel.server.ServerConfigViewModel

/** Вкладка "AmneziaWG" (прямой WG/AWG-туннель без TURN-релея). */
internal fun NavGraphBuilder.awgGraph(
    serverConfigViewModel: ServerConfigViewModel
) {
    navigation<AwgGraph>(startDestination = AwgHome) {
        composable<AwgHome> {
            AwgScreen(serverConfigViewModel = serverConfigViewModel)
        }
    }
}
