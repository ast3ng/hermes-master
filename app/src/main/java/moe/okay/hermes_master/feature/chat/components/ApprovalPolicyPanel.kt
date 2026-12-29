package moe.okay.hermes_master.feature.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesWavyProgress
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.ApprovalMode

@Composable
fun ApprovalPolicyPanel(
    approvalMode: ApprovalMode,
    sessionYolo: Boolean,
    isConnected: Boolean,
    isUpdating: Boolean,
    onToggleSessionYolo: (Boolean) -> Unit,
    onSelectApprovalMode: (ApprovalMode) -> Unit,
    modifier: Modifier = Modifier,
    showSessionYolo: Boolean = true,
) {
    val extended = HermesTheme.extendedColors
    val globalYoloActive = approvalMode == ApprovalMode.OFF
    val effectiveSessionYolo = sessionYolo || globalYoloActive

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isUpdating) {
            HermesWavyProgress(
                linear = true,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (!isConnected) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.approval_policy_disconnected_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (showSessionYolo) {
            val containerColor = when {
                globalYoloActive -> extended.dangerApprovalContainer
                effectiveSessionYolo -> extended.warningContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val contentColor = when {
                globalYoloActive -> extended.onDangerApprovalContainer
                effectiveSessionYolo -> extended.onWarningContainer
                else -> MaterialTheme.colorScheme.onSurface
            }
            val borderColor = when {
                globalYoloActive -> extended.dangerApproval.copy(alpha = 0.45f)
                effectiveSessionYolo -> extended.warning.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
            val switchEnabled = isConnected && !isUpdating && !globalYoloActive

            Surface(
                shape = MaterialTheme.shapes.large,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .toggleable(
                            value = effectiveSessionYolo,
                            enabled = switchEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleSessionYolo,
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = when {
                            globalYoloActive -> extended.dangerApproval
                            effectiveSessionYolo -> extended.warning
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = when {
                            globalYoloActive -> extended.onDangerApproval
                            effectiveSessionYolo -> extended.onWarning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = HermesIcons.Yolo,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.approval_policy_session_yolo_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(
                                when {
                                    globalYoloActive -> R.string.approval_policy_session_yolo_overridden_desc
                                    effectiveSessionYolo -> R.string.approval_policy_session_yolo_active_desc
                                    else -> R.string.approval_policy_session_yolo_idle_desc
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.85f),
                        )
                    }

                    Switch(
                        checked = effectiveSessionYolo,
                        onCheckedChange = null,
                        enabled = switchEnabled,
                    )
                }
            }
        }

        GlobalApprovalModeSelector(
            selectedMode = approvalMode,
            enabled = isConnected && !isUpdating,
            onSelectMode = onSelectApprovalMode,
        )
    }
}

@Composable
fun GlobalApprovalModeSelector(
    selectedMode: ApprovalMode,
    enabled: Boolean,
    onSelectMode: (ApprovalMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = HermesTheme.extendedColors
    val modes = listOf(
        ApprovalMode.MANUAL,
        ApprovalMode.SMART,
        ApprovalMode.OFF,
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            Text(
                text = stringResource(R.string.approval_policy_global_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                    .semantics { heading() },
            )

            modes.forEachIndexed { index, mode ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
                val selected = selectedMode == mode
                val accentColor = when (mode) {
                    ApprovalMode.MANUAL -> MaterialTheme.colorScheme.primary
                    ApprovalMode.SMART -> extended.thinkingAccent
                    ApprovalMode.OFF -> extended.dangerApproval
                }
                val icon = when (mode) {
                    ApprovalMode.MANUAL -> HermesIcons.Security
                    ApprovalMode.SMART -> HermesIcons.SmartApproval
                    ApprovalMode.OFF -> HermesIcons.Yolo
                }
                val titleRes = when (mode) {
                    ApprovalMode.MANUAL -> R.string.approval_policy_mode_manual_title
                    ApprovalMode.SMART -> R.string.approval_policy_mode_smart_title
                    ApprovalMode.OFF -> R.string.approval_policy_mode_off_title
                }
                val descRes = when (mode) {
                    ApprovalMode.MANUAL -> R.string.approval_policy_mode_manual_desc
                    ApprovalMode.SMART -> R.string.approval_policy_mode_smart_desc
                    ApprovalMode.OFF -> R.string.approval_policy_mode_off_desc
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelectMode(mode) },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected && mode == ApprovalMode.OFF) {
                                extended.dangerApproval
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = stringResource(descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RadioButton(
                        selected = selected,
                        onClick = null,
                        enabled = enabled,
                    )
                }
            }
        }
    }
}
