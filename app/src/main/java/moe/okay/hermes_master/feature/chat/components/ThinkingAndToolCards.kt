package moe.okay.hermes_master.feature.chat.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.delay
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesCompactSpinner
import moe.okay.hermes_master.core.designsystem.components.HermesWavyProgress
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.icon.HermesToolCategory
import moe.okay.hermes_master.core.designsystem.icon.HermesToolIcons
import moe.okay.hermes_master.core.designsystem.text.AnsiTextParser
import moe.okay.hermes_master.core.designsystem.theme.HermesMotion
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.ToolCallStatus
import moe.okay.hermes_master.core.model.ToolCallStep

@Composable
fun ThinkingSectionCard(
    reasoningText: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier,
) {
    if (reasoningText.isBlank()) return
    val extended = HermesTheme.extendedColors
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extended.thinkingContainer,
        contentColor = extended.onThinkingContainer,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { expanded = !expanded }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.Thinking,
                    contentDescription = null,
                    tint = extended.thinkingAccent,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isStreaming) R.string.chat_thinking_streaming else R.string.chat_thinking_title,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!expanded) {
                        Text(
                            text = reasoningText.trim().lineSequence().firstOrNull().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = extended.onThinkingContainer.copy(alpha = 0.8f),
                        )
                    }
                }
                if (isStreaming) {
                    HermesWavyProgress(
                        linear = false,
                        color = extended.thinkingAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) HermesIcons.ExpandLess else HermesIcons.ExpandMore,
                    contentDescription = null,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.spatialSpec()),
                exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.spatialSpec()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SelectionContainer(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = reasoningText,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.onThinkingContainer,
                            )
                        }
                        CompactCopyIconButton(
                            label = "hermes-reasoning",
                            textToCopy = reasoningText,
                            contentDescription = stringResource(R.string.chat_code_copy),
                            tint = extended.onThinkingContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolCallGroupSection(
    steps: List<ToolCallStep>,
    modifier: Modifier = Modifier,
) {
    if (steps.isEmpty()) return
    if (steps.size == 1) {
        ToolCallStepCard(step = steps.first(), modifier = modifier)
        return
    }

    val extended = HermesTheme.extendedColors
    val colorScheme = MaterialTheme.colorScheme
    var groupExpanded by rememberSaveable(steps.first().toolId) { mutableStateOf(false) }

    val runningStep = steps.lastOrNull {
        it.status == ToolCallStatus.RUNNING || it.status == ToolCallStatus.GENERATING
    }
    val failedCount = steps.count { it.status == ToolCallStatus.FAILED }
    val completedCount = steps.count { it.status == ToolCallStatus.COMPLETED }
    val totalDuration = remember(steps) {
        steps.mapNotNull { it.durationSeconds }.takeIf { it.isNotEmpty() }?.sum()
    }
    val distinctNamesSummary = remember(steps) {
        steps.map { it.name }.distinct().joinToString(" · ")
    }
    val runningSubtitle = remember(runningStep) {
        val raw = runningStep?.context?.takeIf { it.isNotBlank() }
            ?: runningStep?.progressMessage?.takeIf { it.isNotBlank() }
        raw?.let(AnsiTextParser::stripAnsi)?.trim()?.takeIf { it.isNotBlank() }
    }
    val leadingFailedVisual = remember(steps, failedCount) {
        if (failedCount > 0) {
            HermesToolIcons.resolve(steps.last { it.status == ToolCallStatus.FAILED }.name)
        } else {
            null
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extended.toolCallContainer,
        contentColor = extended.onToolCallContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { groupExpanded = !groupExpanded }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = when {
                        runningStep != null -> colorScheme.primaryContainer
                        failedCount > 0 -> colorScheme.errorContainer
                        else -> colorScheme.secondaryContainer
                    },
                    contentColor = when {
                        runningStep != null -> colorScheme.onPrimaryContainer
                        failedCount > 0 -> colorScheme.onErrorContainer
                        else -> colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (runningStep != null) {
                            HermesCompactSpinner(
                                size = 15.dp,
                                color = colorScheme.onPrimaryContainer,
                            )
                        } else {
                            Icon(
                                imageVector = leadingFailedVisual?.icon ?: HermesIcons.Tool,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = if (runningStep != null) {
                            stringResource(
                                R.string.chat_tools_group_running,
                                runningStep.name,
                                (completedCount + 1).coerceAtMost(steps.size),
                                steps.size,
                            )
                        } else {
                            stringResource(R.string.chat_tools_group_summary, steps.size)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!groupExpanded) {
                        Text(
                            text = runningSubtitle ?: distinctNamesSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.onToolCallContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (failedCount > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.chat_tools_group_failed_count, failedCount),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                if (totalDuration != null && runningStep == null) {
                    Text(
                        text = String.format(Locale.US, "%.1fs", totalDuration),
                        style = HermesTheme.codeTypography.telemetry,
                        color = extended.onToolCallContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Icon(
                    imageVector = if (groupExpanded) HermesIcons.ExpandLess else HermesIcons.ExpandMore,
                    contentDescription = null,
                )
            }

            if (runningStep != null) {
                val fraction = runningStep.progressPercent?.let { (it.coerceIn(0, 100)) / 100f }
                HermesWavyProgress(
                    progress = fraction?.let { { it } },
                    linear = true,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }

            AnimatedVisibility(
                visible = groupExpanded,
                enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.spatialSpec()),
                exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.spatialSpec()),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    steps.forEachIndexed { index, step ->
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                        key("${step.toolId}:$index") {
                            ToolCallStepCard(
                                step = step,
                                nestedInGroup = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolCallStepCard(
    step: ToolCallStep,
    modifier: Modifier = Modifier,
    nestedInGroup: Boolean = false,
) {
    val extended = HermesTheme.extendedColors
    val colorScheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable(step.toolId) { mutableStateOf(false) }
    val toolVisual = remember(step.name) { HermesToolIcons.resolve(step.name) }
    val (iconBadgeContainer, iconBadgeContent) = when {
        step.status == ToolCallStatus.FAILED -> colorScheme.errorContainer to colorScheme.onErrorContainer
        toolVisual.category == HermesToolCategory.TERMINAL ||
            toolVisual.category == HermesToolCategory.CODE -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        toolVisual.category == HermesToolCategory.FILE -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        toolVisual.category == HermesToolCategory.WEB ||
            toolVisual.category == HermesToolCategory.BROWSER -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        toolVisual.category == HermesToolCategory.MEDIA -> extended.thinkingContainer to extended.onThinkingContainer
        toolVisual.category == HermesToolCategory.INTEGRATION -> extended.successContainer to extended.onSuccessContainer
        else -> colorScheme.surfaceContainerHighest to colorScheme.onSurfaceVariant
    }

    val statusText = when (step.status) {
        ToolCallStatus.GENERATING -> stringResource(R.string.chat_tool_status_generating)
        ToolCallStatus.RUNNING -> stringResource(R.string.chat_tool_status_running)
        ToolCallStatus.COMPLETED -> stringResource(R.string.chat_tool_status_completed)
        ToolCallStatus.FAILED -> stringResource(R.string.chat_tool_status_failed)
    }

    val statusContainer = when (step.status) {
        ToolCallStatus.COMPLETED -> extended.successContainer
        ToolCallStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        ToolCallStatus.RUNNING,
        ToolCallStatus.GENERATING,
        -> MaterialTheme.colorScheme.secondaryContainer
    }
    val statusContent = when (step.status) {
        ToolCallStatus.COMPLETED -> extended.onSuccessContainer
        ToolCallStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
        ToolCallStatus.RUNNING,
        ToolCallStatus.GENERATING,
        -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    val cardContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (nestedInGroup) Modifier else Modifier.clip(MaterialTheme.shapes.medium))
                    .clickable { expanded = !expanded }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = iconBadgeContainer,
                    contentColor = iconBadgeContent,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = toolVisual.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = step.name,
                        style = HermesTheme.codeTypography.inlineCode,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = remember(step.context, step.progressMessage, step.resultSummary) {
                        val raw = step.context?.takeIf { it.isNotBlank() }
                            ?: step.progressMessage?.takeIf { it.isNotBlank() }
                            ?: step.resultSummary?.takeIf { it.isNotBlank() }
                        raw?.let(AnsiTextParser::stripAnsi)?.trim()?.takeIf { it.isNotBlank() }
                    }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.onToolCallContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (step.durationSeconds != null) {
                    Text(
                        text = String.format(Locale.US, "%.2fs", step.durationSeconds),
                        style = HermesTheme.codeTypography.telemetry,
                        color = extended.onToolCallContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = statusContainer,
                    contentColor = statusContent,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }

                Icon(
                    imageVector = if (expanded) HermesIcons.ExpandLess else HermesIcons.ExpandMore,
                    contentDescription = null,
                )
            }

            if (step.status == ToolCallStatus.RUNNING || step.status == ToolCallStatus.GENERATING) {
                val fraction = step.progressPercent?.let { (it.coerceIn(0, 100)) / 100f }
                HermesWavyProgress(
                    progress = fraction?.let { { it } },
                    linear = true,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.spatialSpec()),
                exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.spatialSpec()),
            ) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (step.riskRedacted) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = extended.warningContainer,
                            contentColor = extended.onWarningContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.chat_tool_redacted),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }

                    val argsDisplay = step.argsPreview.ifBlank { step.context.orEmpty() }
                    if (argsDisplay.isNotBlank()) {
                        ToolDetailSectionHeader(
                            title = stringResource(R.string.chat_tool_args_label),
                            clipLabel = "${step.name}-args",
                            textToCopy = argsDisplay,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = extended.codeSurface,
                            contentColor = extended.onCodeSurface,
                        ) {
                            SelectionContainer {
                                Text(
                                    text = argsDisplay,
                                    style = HermesTheme.codeTypography.codeBlock,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp),
                                )
                            }
                        }
                    }

                    val outputDisplay = step.outputText?.takeIf { it.isNotBlank() }
                        ?: step.resultSummary?.takeIf { it.isNotBlank() }
                    if (outputDisplay != null) {
                        val renderedOutput = remember(outputDisplay, extended.onCodeSurface, extended.codeSurface) {
                            AnsiTextParser.toAnnotatedString(
                                input = outputDisplay,
                                defaultForeground = extended.onCodeSurface,
                                defaultBackground = extended.codeSurface,
                            )
                        }
                        val plainOutput = remember(outputDisplay) {
                            if (AnsiTextParser.containsAnsi(outputDisplay)) {
                                AnsiTextParser.stripAnsi(outputDisplay)
                            } else {
                                outputDisplay
                            }
                        }
                        ToolDetailSectionHeader(
                            title = stringResource(R.string.chat_tool_output_label),
                            clipLabel = "${step.name}-output",
                            textToCopy = plainOutput,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = extended.codeSurface,
                            contentColor = extended.onCodeSurface,
                        ) {
                            SelectionContainer {
                                Text(
                                    text = renderedOutput,
                                    style = HermesTheme.codeTypography.codeBlock,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp),
                                )
                            }
                        }
                    }

                    val diffText = step.inlineDiff
                    if (!diffText.isNullOrBlank()) {
                        val renderedDiff = remember(diffText, extended.onCodeSurface, extended.codeSurface) {
                            AnsiTextParser.formatUnifiedDiff(
                                diff = diffText,
                                defaultForeground = extended.onCodeSurface,
                                defaultBackground = extended.codeSurface,
                            )
                        }
                        ToolDetailSectionHeader(
                            title = stringResource(R.string.chat_tool_diff_label),
                            clipLabel = "${step.name}-diff",
                            textToCopy = diffText,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = extended.codeSurface,
                            contentColor = extended.onCodeSurface,
                        ) {
                            SelectionContainer {
                                Text(
                                    text = renderedDiff,
                                    style = HermesTheme.codeTypography.codeBlock,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp),
                                )
                            }
                        }
                    }

                    if (argsDisplay.isBlank() && outputDisplay == null && step.inlineDiff.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.chat_tool_no_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.onToolCallContainer.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }

    if (nestedInGroup) {
        Box(modifier = modifier.fillMaxWidth()) {
            cardContent()
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = extended.toolCallContainer,
            contentColor = extended.onToolCallContainer,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
            content = cardContent,
        )
    }
}

@Composable
private fun ToolDetailSectionHeader(
    title: String,
    clipLabel: String,
    textToCopy: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = HermesTheme.extendedColors.onToolCallContainer.copy(alpha = 0.85f),
        )
        CompactCopyIconButton(
            label = clipLabel,
            textToCopy = textToCopy,
            contentDescription = stringResource(R.string.chat_code_copy),
            tint = HermesTheme.extendedColors.onToolCallContainer.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun CompactCopyIconButton(
    label: String,
    textToCopy: String,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800L)
            copied = false
        }
    }

    IconButton(
        onClick = {
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText(label, textToCopy))
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            copied = true
        },
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = if (copied) HermesIcons.Check else HermesIcons.Copy,
            contentDescription = stringResource(if (copied) R.string.chat_code_copied else R.string.chat_code_copy),
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}
