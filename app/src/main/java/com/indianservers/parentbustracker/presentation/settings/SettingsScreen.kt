package com.indianservers.parentbustracker.presentation.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.indianservers.parentbustracker.core.network.NetworkConstants
import com.indianservers.parentbustracker.core.ui.theme.ParentBusTrackerTheme

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationsEnabledChanged(granted)
    }

    LaunchedEffect(uiState.saveSucceeded) {
        if (uiState.saveSucceeded) {
            onSaved()
        }
    }

    SettingsContent(
        uiState = uiState,
        onApiBaseUrlChanged = viewModel::onApiBaseUrlChanged,
        onSelectedBusIdChanged = viewModel::onSelectedBusIdChanged,
        onSelectedStopIdChanged = viewModel::onSelectedStopIdChanged,
        onAlertsEnabledChanged = viewModel::onAlertsEnabledChanged,
        onNotificationsEnabledChanged = { enabled ->
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onNotificationsEnabledChanged(enabled)
            }
        },
        onSave = viewModel::save,
        onReset = viewModel::resetToDefault,
    )
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onApiBaseUrlChanged: (String) -> Unit,
    onSelectedBusIdChanged: (String) -> Unit,
    onSelectedStopIdChanged: (String) -> Unit,
    onAlertsEnabledChanged: (Boolean) -> Unit,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "App Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = uiState.apiBaseUrl,
                    onValueChange = onApiBaseUrlChanged,
                    label = { Text("API Base URL") },
                    placeholder = { Text(NetworkConstants.DEFAULT_API_BASE_URL) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        keyboardType = KeyboardType.Uri,
                    ),
                )

                Text(
                    text = "Alerts & Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                SettingSwitchRow(
                    title = "In-app safety alerts",
                    description = "Show stale, offline, disconnected, and route alerts in the app.",
                    checked = uiState.alertsEnabled,
                    onCheckedChange = onAlertsEnabledChanged,
                )

                SettingSwitchRow(
                    title = "Local notifications",
                    description = "Optional alerts while this app session receives bus updates.",
                    checked = uiState.notificationsEnabled,
                    enabled = uiState.alertsEnabled,
                    onCheckedChange = onNotificationsEnabledChanged,
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = uiState.selectedBusId,
                    onValueChange = onSelectedBusIdChanged,
                    label = { Text("Selected Bus ID / Bus Code") },
                    placeholder = { Text("BUS-001") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                    ),
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = uiState.selectedStopId,
                    onValueChange = onSelectedStopIdChanged,
                    label = { Text("Parent Selected Stop ID") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                    ),
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.validationMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    uiState.confirmationMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onSave,
                    ) {
                        Text("Save")
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onReset,
                    ) {
                        Text("Reset to Default")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = description, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    ParentBusTrackerTheme {
        SettingsContent(
            uiState = SettingsUiState(
                apiBaseUrl = NetworkConstants.DEFAULT_API_BASE_URL,
                selectedBusId = "",
                validationMessage = "Selected Bus ID is required.",
            ),
            onApiBaseUrlChanged = {},
            onSelectedBusIdChanged = {},
            onSelectedStopIdChanged = {},
            onAlertsEnabledChanged = {},
            onNotificationsEnabledChanged = {},
            onSave = {},
            onReset = {},
        )
    }
}
