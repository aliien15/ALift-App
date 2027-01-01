package com.me.aliftapp.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.me.aliftapp.data.local.preferences.Theme
import com.me.aliftapp.data.local.preferences.WeightUnit
import com.me.aliftapp.ui.components.ConfirmationDialog
import com.me.aliftapp.ui.components.OverflowMenu
import com.me.aliftapp.ui.components.OverflowMenuItem

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onNavigateBack: () -> Unit) {
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    var showResetConfirmation by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .statusBarsPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                modifier = Modifier.align(Alignment.CenterStart).size(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onNavigateBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to the previous menu",
                )
            }

            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier =
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSection(title = "Workout") {
                DropdownSettingRow(
                    label = "Weight Unit",
                    description = "${settings.weightUnit.name} used for tracking lifts",
                    imageVector = Icons.Default.FitnessCenter,
                    options = WeightUnit.entries,
                    selected = settings.weightUnit,
                    optionLabel = WeightUnit::name,
                    onOptionSelected = viewModel::setWeightUnit,
                )

                SettingsDivider()

                SettingRow(
                    label = "Rest Timer",
                    description = "Default countdown between sets",
                    imageVector = Icons.Default.Timer,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StepperButton(
                            label = "-15s",
                            enabled = settings.restTimerSeconds > 0,
                            onClick = {
                                viewModel.setRestTimer(
                                    (settings.restTimerSeconds - 15).coerceAtLeast(0)
                                )
                            },
                        )

                        Text(
                            text = "${settings.restTimerSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 38.dp),
                        )

                        StepperButton(
                            label = "+15s",
                            enabled = settings.restTimerSeconds < 600,
                            onClick = {
                                viewModel.setRestTimer(
                                    (settings.restTimerSeconds + 15).coerceAtMost(600)
                                )
                            },
                        )
                    }
                }

                SettingsDivider()

                SwitchSettingRow(
                    label = "Auto-Start Rest Timer",
                    description = "Automatically start countdown after completing a set",
                    imageVector = Icons.Default.PlayArrow,
                    isChecked = settings.autoStartRestTimer,
                    onCheckedChange = viewModel::setAutoStartRestTimer,
                )

                SettingsDivider()

                SwitchSettingRow(
                    label = "Vibrate on Rest Completion",
                    description = "Haptic vibration when the countdown reaches zero",
                    imageVector = Icons.Default.Vibration,
                    isChecked = settings.vibrateOnceRestIsOver,
                    onCheckedChange = viewModel::setVibrateOnceRestIsOver,
                )
            }

            SettingsSection(title = "Display & System") {
                DropdownSettingRow(
                    label = "Theme",
                    description = "Set the application appearance",
                    imageVector = Icons.Default.DarkMode,
                    options = Theme.entries,
                    selected = settings.theme,
                    optionLabel = Theme::displayName,
                    onOptionSelected = viewModel::setTheme,
                )

                SettingsDivider()

                SwitchSettingRow(
                    label = "Keep Screen Awake",
                    description = "Prevent device sleeping during active workouts",
                    imageVector = Icons.Default.LightMode,
                    isChecked = settings.keepScreenAwake,
                    onCheckedChange = viewModel::setKeepScreenAwake,
                )

                SettingsDivider()

                SwitchSettingRow(
                    label = "Week Starts on Monday",
                    description = "First day of the week for logs and stats",
                    imageVector = Icons.Default.CalendarMonth,
                    isChecked = settings.weekStartOnMonday,
                    onCheckedChange = viewModel::setWeekStartOnMonday,
                )
            }

            SettingsSection(
                title = "Data & Settings",
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
            ) {
                SettingRow(
                    label = "Reset All Settings",
                    description = "Restore all preferences to factory default",
                    imageVector = Icons.Default.RestartAlt,
                    modifier = Modifier.clickable { showResetConfirmation = true },
                    iconTint = MaterialTheme.colorScheme.error,
                    iconContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                    iconBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    if (showResetConfirmation) {
        ConfirmationDialog(
            title = "Reset all settings?",
            description = "All preferences will be restored to their factory defaults.",
            confirmText = "Reset",
            onConfirm = {
                viewModel.resetToDefaults()
                showResetConfirmation = false
            },
            onDismiss = { showResetConfirmation = false },
            isDestructive = true,
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, borderColor),
            colors =
                CardDefaults.outlinedCardColors(
                    containerColor = containerColor,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            content = content,
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingRow(
    label: String,
    description: String,
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconContainerColor: Color = MaterialTheme.colorScheme.background,
    iconBorderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor)
                    .border(BorderStroke(1.dp, iconBorderColor), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        content()
    }
}

@Composable
private fun SwitchSettingRow(
    label: String,
    description: String,
    imageVector: ImageVector,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingRow(label = label, description = description, imageVector = imageVector) {
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors =
                SwitchDefaults.colors(
                    // Colors when OFF
                    uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.background,
                    uncheckedBorderColor = MaterialTheme.colorScheme.surfaceTint,

                    // Colors when ON
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                ),
        )
    }
}

@Composable
private fun <T> DropdownSettingRow(
    label: String,
    description: String,
    imageVector: ImageVector,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
) {
    SettingRow(label = label, description = description, imageVector = imageVector) {
        OverflowMenu(
            items =
                options.map { option ->
                    OverflowMenuItem(
                        label = optionLabel(option),
                        isSelected = option == selected,
                        onClick = {
                            if (option != selected) {
                                onOptionSelected(option)
                            }
                        },
                    )
                }
        ) { onClick ->
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier =
                        Modifier.padding(start = 12.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                ) {
                    Text(
                        text = optionLabel(selected),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.4f

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground.copy(alpha = alpha),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = alpha)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
