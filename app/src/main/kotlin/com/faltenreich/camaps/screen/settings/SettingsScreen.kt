package com.faltenreich.camaps.screen.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.ui.Dimensions
import com.faltenreich.camaps.core.ui.Label

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted -> viewModel.onNotificationPermissionResult(isGranted) },
    )

    // The user may have changed permissions in the system settings in the meantime
    LifecycleResumeEffect(Unit) {
        viewModel.refreshStatus()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
        ) {
            Label(text = stringResource(R.string.settings_lock_screen))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_live_update)) },
                supportingContent = { Text(stringResource(R.string.settings_live_update_description)) },
                trailingContent = {
                    Switch(
                        checked = state.isLiveUpdateEnabled,
                        onCheckedChange = { isChecked ->
                            viewModel.setLiveUpdateEnabled(isChecked)
                            val needsPermission = isChecked &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !state.liveUpdateStatus.hasNotificationPermission
                            if (needsPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                },
            )
            if (state.isLiveUpdateEnabled) {
                LiveUpdateStatus(
                    status = state.liveUpdateStatus,
                    onOpenNotificationSettings = { viewModel.openNotificationSettings(context) },
                    onOpenLiveUpdateSettings = { viewModel.openLiveUpdateSettings(context) },
                )
            }

            Label(text = stringResource(R.string.settings_widget))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_widget_range_color)) },
                supportingContent = { Text(stringResource(R.string.settings_widget_range_color_description)) },
                trailingContent = {
                    Switch(
                        checked = state.widgetSettings.isRangeColorEnabled,
                        onCheckedChange = { isChecked -> viewModel.setRangeColorEnabled(isChecked) },
                    )
                },
            )
            if (state.widgetSettings.isRangeColorEnabled) {
                RangeColorSettings(
                    settings = state.widgetSettings,
                    unit = state.glucoseUnit,
                    onTargetRangeChange = { targetRange -> viewModel.setTargetRange(targetRange) },
                    onColorChange = { range, color -> viewModel.setRangeColor(range, color) },
                )
            }
        }
    }
}

@Composable
private fun LiveUpdateStatus(
    status: SettingsState.LiveUpdateStatus,
    onOpenNotificationSettings: () -> Unit,
    onOpenLiveUpdateSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimensions.Padding.P_16, vertical = Dimensions.Padding.P_8),
        verticalArrangement = Arrangement.spacedBy(Dimensions.Padding.P_8),
    ) {
        val statusText = when {
            !status.hasNotificationPermission -> R.string.settings_live_update_status_no_permission
            !status.isSupported -> R.string.settings_live_update_status_unsupported
            status.canPostPromoted == false -> R.string.settings_live_update_status_disabled_by_user
            status.isPromoted == true -> R.string.settings_live_update_status_promoted
            status.isPromoted == false -> R.string.settings_live_update_status_not_promoted
            else -> R.string.settings_live_update_status_waiting
        }
        Text(
            text = stringResource(statusText),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
            !status.hasNotificationPermission -> OutlinedButton(onClick = onOpenNotificationSettings) {
                Text(stringResource(R.string.settings_open_system_settings))
            }
            status.canPostPromoted == false -> OutlinedButton(onClick = onOpenLiveUpdateSettings) {
                Text(stringResource(R.string.settings_open_system_settings))
            }
        }
    }
}
