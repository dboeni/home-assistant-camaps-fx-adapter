package com.faltenreich.camaps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faltenreich.camaps.core.ui.Theme
import com.faltenreich.camaps.screen.dashboard.DashboardScreen
import com.faltenreich.camaps.screen.login.LoginScreen
import com.faltenreich.camaps.screen.settings.SettingsScreen

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {

    Theme {
        when (viewModel.state.collectAsStateWithLifecycle().value) {
            is MainState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is MainState.Unauthenticated -> LoginScreen(
                modifier = Modifier.fillMaxSize(),
            )

            is MainState.Authenticated -> {
                var showSettings by rememberSaveable { mutableStateOf(false) }
                BackHandler(enabled = showSettings) { showSettings = false }
                if (showSettings) {
                    SettingsScreen(
                        onBack = { showSettings = false },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    DashboardScreen(
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}