package moe.okay.hermes_master.feature.settings

import android.Manifest
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import moe.okay.hermes_master.AppContainer
import moe.okay.hermes_master.BuildConfig
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesCompactSpinner
import moe.okay.hermes_master.core.designsystem.components.HermesConnectionStatus
import moe.okay.hermes_master.core.designsystem.components.HermesWavyProgress
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.designsystem.theme.HermesThemeMode
import moe.okay.hermes_master.core.model.ApprovalMode
import moe.okay.hermes_master.core.model.CodeFontPreset
import moe.okay.hermes_master.core.model.ConnectionState
import moe.okay.hermes_master.core.model.GatewayAuthMode
import moe.okay.hermes_master.core.model.GatewayNodeConfig
import moe.okay.hermes_master.core.model.HermesUserPreferences
import moe.okay.hermes_master.core.model.NodeKind
import moe.okay.hermes_master.core.model.NotificationPreferences
import moe.okay.hermes_master.core.storage.CustomFontImportFailure
import moe.okay.hermes_master.core.storage.CustomFontImportResult
import moe.okay.hermes_master.core.storage.CustomFontStorage
import moe.okay.hermes_master.feature.chat.components.GlobalApprovalModeSelector
import moe.okay.hermes_master.feature.chat.toBadgeDetail
import moe.okay.hermes_master.feature.chat.toBadgeStatus
import moe.okay.hermes_master.hermesViewModelFactory

@Composable
fun SettingsRoute(
    container: AppContainer,
    onNavigateBack: () -> Unit,
    onOpenDiagnostics: (String?) -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = hermesViewModelFactory { SettingsViewModel(container.hermesRepository) },
    )
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSelectNode = settingsViewModel::selectNode,
        onToggleMockMode = settingsViewModel::setMockMode,
        onThemeModeChange = settingsViewModel::updateThemeMode,
        onDynamicColorChange = settingsViewModel::updateDynamicColor,
        onReducedMotionChange = settingsViewModel::updateReducedMotion,
        onCodeFontPresetChange = settingsViewModel::updateCodeFontPreset,
        onCodeFontSizeChange = settingsViewModel::updateCodeFontSizeSp,
        onApplyCustomCodeFont = settingsViewModel::applyCustomCodeFont,
        onReportCustomFontError = settingsViewModel::reportCustomFontError,
        onClearCustomCodeFont = settingsViewModel::clearCustomCodeFont,
        onApplyProfile = settingsViewModel::updateActiveProfile,
        onUpdateApprovalMode = settingsViewModel::updateApprovalMode,
        onOpenNewNodeEditor = settingsViewModel::openNewNodeEditor,
        onOpenEditNodeEditor = settingsViewModel::openEditNodeEditor,
        onCloseNodeEditor = settingsViewModel::closeNodeEditor,
        onSaveNode = settingsViewModel::saveNode,
        onDeleteNode = settingsViewModel::deleteNode,
        onOpenDiagnostics = onOpenDiagnostics,
        onOpenGallery = onOpenGallery,
        onDismissBanner = settingsViewModel::dismissBanner,
        onUpdateNotificationPrefs = { transform ->
            settingsViewModel.updateNotificationPreferences(transform)
            container.notificationCoordinator.refreshKeepAlive()
        },
        hasNotificationPermission = { container.notificationManager.hasNotificationPermission() },
        onNotificationPermissionResult = { container.notificationCoordinator.refreshKeepAlive() },
        onSendTestNotification = { container.notificationManager.sendTestNotification() },
        onShowNotificationNotice = settingsViewModel::showNotificationNotice,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onSelectNode: (String) -> Unit,
    onToggleMockMode: (Boolean) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onCodeFontPresetChange: (CodeFontPreset) -> Unit,
    onCodeFontSizeChange: (Int) -> Unit,
    onApplyCustomCodeFont: (path: String, displayName: String, notice: String) -> Unit,
    onReportCustomFontError: (String) -> Unit,
    onClearCustomCodeFont: (notice: String) -> Unit,
    onApplyProfile: (String, String) -> Unit,
    onOpenNewNodeEditor: () -> Unit,
    onOpenEditNodeEditor: (GatewayNodeConfig) -> Unit,
    onCloseNodeEditor: () -> Unit,
    onSaveNode: (
        existingId: String?,
        name: String,
        rawBaseUrl: String,
        kind: NodeKind,
        authMode: GatewayAuthMode,
        defaultProfile: String,
        allowCleartext: Boolean,
        newBearerToken: String,
        newSessionToken: String,
        clearExistingSecret: Boolean,
        savedNotice: String,
        invalidInputMessage: String,
    ) -> Unit,
    onDeleteNode: (String, String) -> Unit,
    onOpenDiagnostics: (String?) -> Unit,
    onOpenGallery: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdateApprovalMode: (ApprovalMode, String) -> Unit = { _, _ -> },
    onUpdateNotificationPrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit = {},
    hasNotificationPermission: () -> Boolean = { true },
    onNotificationPermissionResult: () -> Unit = {},
    onSendTestNotification: () -> Boolean = { true },
    onShowNotificationNotice: (String, Boolean) -> Unit = { _, _ -> },
    showDebugFeatures: Boolean = BuildConfig.DEBUG,
) {
    val prefs = uiState.preferences
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteNode by remember { mutableStateOf<GatewayNodeConfig?>(null) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var codeFontExpanded by rememberSaveable { mutableStateOf(false) }
    var notificationPermissionGranted by remember { mutableStateOf(hasNotificationPermission()) }
    var sendTestAfterPermissionGrant by remember { mutableStateOf(false) }
    var isImportingFont by remember { mutableStateOf(false) }

    val testSentNotice = stringResource(R.string.settings_notifications_test_sent)
    val testDeniedNotice = stringResource(R.string.settings_notifications_test_denied)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val effective = granted && hasNotificationPermission()
        notificationPermissionGranted = effective
        onNotificationPermissionResult()
        if (sendTestAfterPermissionGrant) {
            sendTestAfterPermissionGrant = false
            if (effective && onSendTestNotification()) {
                onShowNotificationNotice(testSentNotice, false)
            } else {
                onShowNotificationNotice(testDeniedNotice, true)
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        notificationPermissionGranted = hasNotificationPermission()
        onNotificationPermissionResult()
        onPauseOrDispose { }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isImportingFont = true
            try {
                when (val result = CustomFontStorage.importFontFromUri(context, uri)) {
                    is CustomFontImportResult.Success -> {
                        val notice = resources.getString(
                            R.string.settings_code_font_applied_notice,
                            result.displayName,
                        )
                        onApplyCustomCodeFont(result.filePath, result.displayName, notice)
                    }
                    is CustomFontImportResult.Failure -> {
                        onReportCustomFontError(formatCustomFontFailure(resources, result.reason))
                    }
                }
            } finally {
                isImportingFont = false
            }
        }
    }

    LaunchedEffect(uiState.noticeBanner, uiState.errorBanner, uiState.isNodeEditorOpen) {
        val message = uiState.noticeBanner
            ?: uiState.errorBanner?.takeIf { !uiState.isNodeEditorOpen }
            ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissBanner()
    }

    val themeMode = when (prefs.themeMode) {
        HermesThemeMode.Light.name -> HermesThemeMode.Light
        HermesThemeMode.Dark.name -> HermesThemeMode.Dark
        else -> HermesThemeMode.System
    }

    val profileState = rememberTextFieldState(initialText = prefs.activeProfile)
    LaunchedEffect(prefs.activeProfile) {
        if (profileState.text.toString() != prefs.activeProfile) {
            profileState.setTextAndPlaceCursorAtEnd(prefs.activeProfile)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = HermesIcons.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val hasTopActivity = uiState.isUpdatingApprovalMode ||
                uiState.isApplyingProfile ||
                uiState.deletingNodeIds.isNotEmpty()
            if (hasTopActivity) {
                HermesWavyProgress(
                    linear = true,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .padding(horizontal = 16.dp),
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 820.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item("gateway_group") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_nodes_section),
                            actionLabel = stringResource(R.string.settings_add_node),
                            onAction = onOpenNewNodeEditor,
                        )
                        SettingsGroupCard {
                            CompactConnectionStatusRow(
                                connectionState = uiState.connectionState,
                                onDiagnose = { onOpenDiagnostics(prefs.activeNode?.id) },
                            )

                            prefs.nodes.forEach { node ->
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                                val isSelected = node.id == prefs.activeNode?.id
                                val hasSecret = node.id in uiState.configuredSecretNodeIds
                                GatewayNodeCompactRow(
                                    node = node,
                                    isSelected = isSelected,
                                    hasStoredSecret = hasSecret,
                                    isDeleting = node.id in uiState.deletingNodeIds,
                                    onSelect = { onSelectNode(node.id) },
                                    onDiagnose = { onOpenDiagnostics(node.id) },
                                    onEdit = { onOpenEditNodeEditor(node) },
                                    onDelete = { pendingDeleteNode = node },
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                            SettingsActionRow(
                                icon = HermesIcons.Hub,
                                title = stringResource(R.string.settings_profile_short_label),
                                subtitle = prefs.activeProfile.ifBlank { "default" },
                                trailing = {
                                    if (uiState.isApplyingProfile) {
                                        HermesCompactSpinner(size = 16.dp)
                                    } else {
                                        Icon(
                                            imageVector = HermesIcons.Edit,
                                            contentDescription = stringResource(R.string.common_edit),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                onClick = { showProfileDialog = true },
                            )

                            if (showDebugFeatures) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.chat_mock_toggle),
                                    checked = prefs.useMockMode,
                                    enabled = true,
                                    onCheckedChange = onToggleMockMode,
                                )
                            }
                        }
                    }
                }

                item("approvals_group") {
                    val manualNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.MANUAL.wireValue)
                    val smartNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.SMART.wireValue)
                    val offNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.OFF.wireValue)
                    val isConnected = uiState.connectionState is ConnectionState.Ready
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionHeader(title = stringResource(R.string.settings_approvals_section))
                        GlobalApprovalModeSelector(
                            selectedMode = uiState.approvalMode,
                            enabled = isConnected && !uiState.isUpdatingApprovalMode,
                            onSelectMode = { mode ->
                                val notice = when (mode) {
                                    ApprovalMode.MANUAL -> manualNotice
                                    ApprovalMode.SMART -> smartNotice
                                    ApprovalMode.OFF -> offNotice
                                }
                                onUpdateApprovalMode(mode, notice)
                            },
                        )
                        Text(
                            text = stringResource(
                                if (isConnected) {
                                    R.string.settings_approvals_session_hint
                                } else {
                                    R.string.approval_policy_disconnected_hint
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                item("notifications_group") {
                    NotificationSettingsSection(
                        prefs = prefs.notifications,
                        permissionGranted = notificationPermissionGranted,
                        onRequestPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                sendTestAfterPermissionGrant = false
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    },
                                )
                            }
                        },
                        onOpenSystemNotificationSettings = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                },
                            )
                        },
                        onUpdateNotificationPrefs = { transform ->
                            val next = transform(prefs.notifications)
                            val enablingSomething = next.enabled && (
                                (!prefs.notifications.enabled) ||
                                    (next.notifyApprovals && !prefs.notifications.notifyApprovals) ||
                                    (next.notifyTurnComplete && !prefs.notifications.notifyTurnComplete) ||
                                    (next.notifyTurnError && !prefs.notifications.notifyTurnError) ||
                                    (next.notifyInbox && !prefs.notifications.notifyInbox) ||
                                    (next.backgroundKeepAlive && !prefs.notifications.backgroundKeepAlive)
                                )
                            if (enablingSomething &&
                                !notificationPermissionGranted &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                sendTestAfterPermissionGrant = false
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateNotificationPrefs(transform)
                        },
                        onTestNotification = {
                            if (notificationPermissionGranted) {
                                if (onSendTestNotification()) {
                                    onShowNotificationNotice(testSentNotice, false)
                                } else {
                                    onShowNotificationNotice(testDeniedNotice, true)
                                }
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                sendTestAfterPermissionGrant = true
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onShowNotificationNotice(testDeniedNotice, true)
                            }
                        },
                    )
                }

                item("appearance_group") {
                    val removedNotice = stringResource(R.string.settings_code_font_removed_notice)
                    val presetLabel = when (prefs.codeFontPreset) {
                        CodeFontPreset.IOSEVKA -> stringResource(R.string.settings_code_font_preset_iosevka)
                        CodeFontPreset.JETBRAINS_MONO -> stringResource(R.string.settings_code_font_preset_jetbrains)
                        CodeFontPreset.SOURCE_CODE_PRO -> stringResource(R.string.settings_code_font_preset_source_code_pro)
                        CodeFontPreset.SYSTEM_MONOSPACE -> stringResource(R.string.settings_code_font_preset_system)
                        CodeFontPreset.CUSTOM -> stringResource(
                            R.string.settings_code_font_preset_custom,
                            prefs.customCodeFontName ?: "Custom",
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionHeader(title = stringResource(R.string.settings_appearance_section))
                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val modeOptions = listOf(
                                    HermesThemeMode.System to R.string.theme_mode_system,
                                    HermesThemeMode.Light to R.string.theme_mode_light,
                                    HermesThemeMode.Dark to R.string.theme_mode_dark,
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    modeOptions.forEachIndexed { index, (mode, labelRes) ->
                                        SegmentedButton(
                                            selected = themeMode == mode,
                                            onClick = { onThemeModeChange(mode.name) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = modeOptions.size,
                                            ),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text(
                                                text = stringResource(labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                            SettingsSwitchRow(
                                title = stringResource(R.string.theme_dynamic_color),
                                checked = prefs.dynamicColor,
                                enabled = true,
                                onCheckedChange = onDynamicColorChange,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                            SettingsSwitchRow(
                                title = stringResource(R.string.theme_reduced_motion),
                                checked = prefs.reducedMotionOverride ?: false,
                                enabled = true,
                                onCheckedChange = onReducedMotionChange,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                            SettingsActionRow(
                                icon = HermesIcons.SlashCommand,
                                title = stringResource(R.string.settings_code_font_section),
                                subtitle = stringResource(
                                    R.string.settings_code_font_summary,
                                    presetLabel,
                                    prefs.codeFontSizeSp,
                                ),
                                trailing = {
                                    Icon(
                                        imageVector = if (codeFontExpanded) {
                                            HermesIcons.ExpandLess
                                        } else {
                                            HermesIcons.ExpandMore
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = { codeFontExpanded = !codeFontExpanded },
                            )
                            AnimatedVisibility(
                                visible = codeFontExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                CodeTypographySettingsSection(
                                    selectedPreset = prefs.codeFontPreset,
                                    customFontPath = prefs.customCodeFontPath,
                                    customFontName = prefs.customCodeFontName,
                                    codeFontSizeSp = prefs.codeFontSizeSp,
                                    isImportingFont = isImportingFont,
                                    onSelectPreset = onCodeFontPresetChange,
                                    onImportCustomFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                                    onRemoveCustomFont = {
                                        CustomFontStorage.deleteCustomFontFile(context, prefs.customCodeFontPath)
                                        onClearCustomCodeFont(removedNotice)
                                    },
                                    onCodeFontSizeChange = onCodeFontSizeChange,
                                )
                            }
                        }
                    }
                }

                item("tools_group") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionHeader(
                            title = stringResource(
                                if (showDebugFeatures) {
                                    R.string.settings_tools_section
                                } else {
                                    R.string.diagnostics_title
                                },
                            ),
                        )
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = HermesIcons.Diagnostics,
                                title = stringResource(R.string.settings_open_diagnostics),
                                onClick = { onOpenDiagnostics(prefs.activeNode?.id) },
                            )
                            if (showDebugFeatures) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                                SettingsActionRow(
                                    icon = HermesIcons.Palette,
                                    title = stringResource(R.string.settings_open_gallery),
                                    onClick = onOpenGallery,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        val appliedMsg = stringResource(R.string.settings_profile_section)
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(stringResource(R.string.settings_profile_edit_title)) },
            text = {
                OutlinedTextField(
                    state = profileState,
                    label = { Text(stringResource(R.string.settings_node_profile_label)) },
                    textStyle = HermesTheme.codeTypography.inlineCode,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showProfileDialog = false
                        onApplyProfile(profileState.text.toString(), appliedMsg)
                    },
                    enabled = !uiState.isApplyingProfile,
                ) {
                    Text(stringResource(R.string.settings_profile_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    pendingDeleteNode?.let { nodeToDelete ->
        val deletedNotice = stringResource(R.string.settings_node_deleted)
        AlertDialog(
            onDismissRequest = { pendingDeleteNode = null },
            title = { Text(stringResource(R.string.settings_node_delete_title)) },
            text = { Text(stringResource(R.string.settings_node_delete_body, nodeToDelete.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteNode = null
                        onDeleteNode(nodeToDelete.id, deletedNotice)
                    },
                ) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNode = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (uiState.isNodeEditorOpen) {
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded)
        ModalBottomSheet(
            onDismissRequest = onCloseNodeEditor,
            sheetState = sheetState,
        ) {
            GatewayNodeEditorSheet(
                editingNode = uiState.editingNode,
                hasExistingSecret = uiState.editingNode?.id in uiState.configuredSecretNodeIds,
                isSaving = uiState.isSavingNode,
                errorBanner = uiState.errorBanner,
                onDismiss = onCloseNodeEditor,
                onSave = onSaveNode,
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = actionLabel,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                },
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    },
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun CompactConnectionStatusRow(
    connectionState: ConnectionState,
    onDiagnose: () -> Unit,
) {
    val extended = HermesTheme.extendedColors
    val badgeStatus = connectionState.toBadgeStatus()
    val detail = connectionState.toBadgeDetail()
    val dotColor = when (badgeStatus) {
        HermesConnectionStatus.Connected -> extended.success
        HermesConnectionStatus.Connecting -> MaterialTheme.colorScheme.secondary
        HermesConnectionStatus.Reconnecting -> extended.warning
        HermesConnectionStatus.Offline -> MaterialTheme.colorScheme.onSurfaceVariant
        HermesConnectionStatus.AuthError -> MaterialTheme.colorScheme.error
        HermesConnectionStatus.Mock -> extended.thinkingAccent
    }
    val statusText = stringResource(
        when (badgeStatus) {
            HermesConnectionStatus.Connected -> R.string.status_connected
            HermesConnectionStatus.Connecting -> R.string.status_connecting
            HermesConnectionStatus.Reconnecting -> R.string.status_reconnecting
            HermesConnectionStatus.Offline -> R.string.status_offline
            HermesConnectionStatus.AuthError -> R.string.status_auth_error
            HermesConnectionStatus.Mock -> R.string.status_mock
        },
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape),
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (!detail.isNullOrBlank()) {
            Text(
                text = detail,
                style = HermesTheme.codeTypography.telemetry,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
            onClick = onDiagnose,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_node_diagnose),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun GatewayNodeCompactRow(
    node: GatewayNodeConfig,
    isSelected: Boolean,
    hasStoredSecret: Boolean,
    isDeleting: Boolean,
    onSelect: () -> Unit,
    onDiagnose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isBuiltInMock = node.id == HermesUserPreferences.DEFAULT_MOCK_NODE_ID
    var menuExpanded by remember(node.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onSelect)
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (hasStoredSecret) {
                    Icon(
                        imageVector = HermesIcons.VaultKey,
                        contentDescription = stringResource(R.string.settings_node_vault_encrypted),
                        tint = HermesTheme.extendedColors.success,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = "${node.baseUrl} · ${node.kind.name}",
                style = HermesTheme.codeTypography.telemetry,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                enabled = !isDeleting,
                modifier = Modifier.size(48.dp),
            ) {
                if (isDeleting) {
                    HermesCompactSpinner(
                        size = 16.dp,
                        contentDescription = stringResource(R.string.common_delete),
                    )
                } else {
                    Icon(
                        imageVector = HermesIcons.MoreVert,
                        contentDescription = stringResource(R.string.chat_session_actions),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_node_diagnose)) },
                    leadingIcon = {
                        Icon(
                            imageVector = HermesIcons.Diagnostics,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDiagnose()
                    },
                )
                if (!isBuiltInMock) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.common_edit)) },
                        leadingIcon = {
                            Icon(
                                imageVector = HermesIcons.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.common_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = HermesIcons.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GatewayNodeEditorSheet(
    editingNode: GatewayNodeConfig?,
    hasExistingSecret: Boolean,
    isSaving: Boolean,
    errorBanner: String?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        rawBaseUrl: String,
        kind: NodeKind,
        authMode: GatewayAuthMode,
        defaultProfile: String,
        allowCleartext: Boolean,
        newBearerToken: String,
        newSessionToken: String,
        clearExistingSecret: Boolean,
        savedNotice: String,
        invalidInputMessage: String,
    ) -> Unit,
) {
    val nameState = rememberTextFieldState(initialText = editingNode?.name.orEmpty())
    val urlState = rememberTextFieldState(initialText = editingNode?.baseUrl.orEmpty())
    val profileState = rememberTextFieldState(initialText = editingNode?.defaultProfile ?: "default")
    val bearerState = rememberTextFieldState()
    val sessionTokenState = rememberTextFieldState()

    var selectedKind by rememberSaveable(editingNode?.id) {
        mutableStateOf(editingNode?.kind ?: NodeKind.TAILSCALE)
    }
    var selectedAuthMode by rememberSaveable(editingNode?.id) {
        mutableStateOf(editingNode?.authMode ?: GatewayAuthMode.BEARER_TOKEN)
    }
    var allowCleartext by rememberSaveable(editingNode?.id) {
        mutableStateOf(editingNode?.allowInsecureCleartext ?: false)
    }
    var clearExistingSecret by rememberSaveable(editingNode?.id) {
        mutableStateOf(false)
    }

    val invalidMessage = stringResource(R.string.settings_node_invalid_input)
    val savedNotice = stringResource(
        R.string.settings_node_saved,
        nameState.text.toString().trim().ifEmpty { "Gateway" },
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(
                if (editingNode == null) {
                    R.string.settings_node_editor_add_title
                } else {
                    R.string.settings_node_editor_edit_title
                },
            ),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )

        if (!errorBanner.isNullOrBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = errorBanner,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        OutlinedTextField(
            state = nameState,
            label = { Text(stringResource(R.string.settings_node_name_label)) },
            placeholder = { Text(stringResource(R.string.settings_node_name_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            state = urlState,
            textStyle = HermesTheme.codeTypography.inlineCode,
            label = { Text(stringResource(R.string.settings_node_url_label)) },
            placeholder = { Text(stringResource(R.string.settings_node_url_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            state = profileState,
            textStyle = HermesTheme.codeTypography.inlineCode,
            label = { Text(stringResource(R.string.settings_node_profile_label)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.settings_node_kind_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                NodeKind.TAILSCALE to R.string.settings_node_kind_tailscale,
                NodeKind.HTTPS_PROXY to R.string.settings_node_kind_https,
                NodeKind.LAN to R.string.settings_node_kind_lan,
                NodeKind.LOCAL_LOOPBACK to R.string.settings_node_kind_loopback,
            ).forEach { (kind, labelRes) ->
                FilterChip(
                    selected = selectedKind == kind,
                    onClick = {
                        selectedKind = kind
                        when (kind) {
                            NodeKind.LAN, NodeKind.LOCAL_LOOPBACK -> allowCleartext = true
                            NodeKind.HTTPS_PROXY -> allowCleartext = false
                            NodeKind.TAILSCALE, NodeKind.MOCK -> Unit
                        }
                    },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
            }
        }

        Text(
            text = stringResource(R.string.settings_node_auth_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                GatewayAuthMode.NONE to R.string.settings_node_auth_none,
                GatewayAuthMode.BEARER_TOKEN to R.string.settings_node_auth_bearer,
                GatewayAuthMode.SESSION_TOKEN to R.string.settings_node_auth_session,
                GatewayAuthMode.WS_TICKET to R.string.settings_node_auth_ticket,
            ).forEach { (auth, labelRes) ->
                FilterChip(
                    selected = selectedAuthMode == auth,
                    onClick = { selectedAuthMode = auth },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .toggleable(
                    value = allowCleartext,
                    role = Role.Switch,
                    onValueChange = { allowCleartext = it },
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_node_cleartext),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_node_cleartext_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = allowCleartext,
                onCheckedChange = null,
            )
        }

        if (selectedAuthMode != GatewayAuthMode.NONE) {
            OutlinedSecureTextField(
                state = bearerState,
                label = { Text(stringResource(R.string.settings_node_bearer_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedSecureTextField(
                state = sessionTokenState,
                label = { Text(stringResource(R.string.settings_node_session_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (hasExistingSecret) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .toggleable(
                            value = clearExistingSecret,
                            role = Role.Checkbox,
                            onValueChange = { clearExistingSecret = it },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = clearExistingSecret,
                        onCheckedChange = null,
                    )
                    Text(
                        text = stringResource(R.string.settings_node_clear_secret),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.common_cancel))
            }
            Button(
                onClick = {
                    onSave(
                        editingNode?.id,
                        nameState.text.toString(),
                        urlState.text.toString(),
                        selectedKind,
                        selectedAuthMode,
                        profileState.text.toString(),
                        allowCleartext,
                        bearerState.text.toString(),
                        sessionTokenState.text.toString(),
                        clearExistingSecret,
                        savedNotice,
                        invalidMessage,
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                if (isSaving) {
                    HermesCompactSpinner(
                        size = 16.dp,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Text(stringResource(R.string.common_save))
            }
        }
        Spacer(modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CodeTypographySettingsSection(
    selectedPreset: CodeFontPreset,
    customFontPath: String?,
    customFontName: String?,
    codeFontSizeSp: Int,
    isImportingFont: Boolean,
    onSelectPreset: (CodeFontPreset) -> Unit,
    onImportCustomFont: () -> Unit,
    onRemoveCustomFont: () -> Unit,
    onCodeFontSizeChange: (Int) -> Unit,
) {
    val extended = HermesTheme.extendedColors
    val fontSizeSliderState = rememberSliderState(
        value = codeFontSizeSp.toFloat(),
        steps = HermesUserPreferences.MAX_CODE_FONT_SIZE_SP - HermesUserPreferences.MIN_CODE_FONT_SIZE_SP - 1,
        trackRange = HermesUserPreferences.MIN_CODE_FONT_SIZE_SP.toFloat()..
            HermesUserPreferences.MAX_CODE_FONT_SIZE_SP.toFloat(),
    )

    LaunchedEffect(codeFontSizeSp) {
        if (!fontSizeSliderState.isDragging && fontSizeSliderState.value.roundToInt() != codeFontSizeSp) {
            fontSizeSliderState.value = codeFontSizeSp.toFloat()
        }
    }

    val previewSizeSp = fontSizeSliderState.value
        .roundToInt()
        .coerceIn(
            HermesUserPreferences.MIN_CODE_FONT_SIZE_SP,
            HermesUserPreferences.MAX_CODE_FONT_SIZE_SP,
        )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selectedPreset == CodeFontPreset.IOSEVKA,
                onClick = { onSelectPreset(CodeFontPreset.IOSEVKA) },
                label = {
                    Text(
                        text = stringResource(R.string.settings_code_font_preset_iosevka),
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            FilterChip(
                selected = selectedPreset == CodeFontPreset.JETBRAINS_MONO,
                onClick = { onSelectPreset(CodeFontPreset.JETBRAINS_MONO) },
                label = {
                    Text(
                        text = stringResource(R.string.settings_code_font_preset_jetbrains),
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            FilterChip(
                selected = selectedPreset == CodeFontPreset.SOURCE_CODE_PRO,
                onClick = { onSelectPreset(CodeFontPreset.SOURCE_CODE_PRO) },
                label = {
                    Text(
                        text = stringResource(R.string.settings_code_font_preset_source_code_pro),
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            FilterChip(
                selected = selectedPreset == CodeFontPreset.SYSTEM_MONOSPACE,
                onClick = { onSelectPreset(CodeFontPreset.SYSTEM_MONOSPACE) },
                label = {
                    Text(
                        text = stringResource(R.string.settings_code_font_preset_system),
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            if (!customFontPath.isNullOrBlank()) {
                FilterChip(
                    selected = selectedPreset == CodeFontPreset.CUSTOM,
                    onClick = { onSelectPreset(CodeFontPreset.CUSTOM) },
                    label = {
                        Text(
                            text = stringResource(
                                R.string.settings_code_font_preset_custom,
                                customFontName ?: "Custom Font",
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onImportCustomFont,
                enabled = !isImportingFont,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                if (isImportingFont) {
                    HermesCompactSpinner(size = 16.dp)
                } else {
                    Icon(
                        imageVector = HermesIcons.UploadFont,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.settings_code_font_import),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            if (!customFontPath.isNullOrBlank()) {
                TextButton(
                    onClick = onRemoveCustomFont,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = HermesIcons.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_code_font_remove),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_code_font_size_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.settings_code_font_size_value, previewSizeSp),
                style = HermesTheme.codeTypography.telemetry,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            state = fontSizeSliderState,
            onValueChange = { newValue -> fontSizeSliderState.value = newValue },
            onValueChangeFinished = {
                onCodeFontSizeChange(
                    fontSizeSliderState.value
                        .roundToInt()
                        .coerceIn(
                            HermesUserPreferences.MIN_CODE_FONT_SIZE_SP,
                            HermesUserPreferences.MAX_CODE_FONT_SIZE_SP,
                        ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = extended.codeSurface,
            contentColor = extended.onCodeSurface,
            border = BorderStroke(1.dp, extended.codeBorder),
        ) {
            Text(
                text = stringResource(R.string.typography_code_sample),
                style = HermesTheme.codeTypography.codeBlock.copy(
                    fontSize = previewSizeSp.sp,
                    lineHeight = (previewSizeSp + 7).sp,
                ),
                modifier = Modifier
                    .padding(12.dp)
                    .horizontalScroll(rememberScrollState()),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationSettingsSection(
    prefs: NotificationPreferences,
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemNotificationSettings: () -> Unit,
    onUpdateNotificationPrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit,
    onTestNotification: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader(title = stringResource(R.string.settings_notifications_section))

        SettingsGroupCard {
            if (!permissionGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = HermesIcons.NotificationsOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_notifications_permission_title),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TextButton(
                                onClick = onRequestPermission,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_notifications_permission_grant),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            TextButton(
                                onClick = onOpenSystemNotificationSettings,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_notifications_permission_settings),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            SettingsSwitchRow(
                title = stringResource(R.string.settings_notifications_enable_all),
                description = stringResource(R.string.settings_notifications_enable_all_desc),
                checked = prefs.enabled,
                enabled = true,
                onCheckedChange = { checked ->
                    onUpdateNotificationPrefs { it.copy(enabled = checked) }
                },
            )

            AnimatedVisibility(
                visible = prefs.enabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_notifications_approvals),
                        description = stringResource(R.string.settings_notifications_approvals_desc),
                        checked = prefs.notifyApprovals,
                        enabled = true,
                        onCheckedChange = { checked ->
                            onUpdateNotificationPrefs { it.copy(notifyApprovals = checked) }
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_notifications_turn_complete),
                        description = stringResource(R.string.settings_notifications_turn_complete_desc),
                        checked = prefs.notifyTurnComplete,
                        enabled = true,
                        onCheckedChange = { checked ->
                            onUpdateNotificationPrefs { it.copy(notifyTurnComplete = checked) }
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_notifications_turn_error),
                        description = stringResource(R.string.settings_notifications_turn_error_desc),
                        checked = prefs.notifyTurnError,
                        enabled = true,
                        onCheckedChange = { checked ->
                            onUpdateNotificationPrefs { it.copy(notifyTurnError = checked) }
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_notifications_inbox),
                        description = stringResource(R.string.settings_notifications_inbox_desc),
                        checked = prefs.notifyInbox,
                        enabled = true,
                        onCheckedChange = { checked ->
                            onUpdateNotificationPrefs { it.copy(notifyInbox = checked) }
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_notifications_keepalive),
                        description = stringResource(R.string.settings_notifications_keepalive_desc),
                        checked = prefs.backgroundKeepAlive,
                        enabled = true,
                        onCheckedChange = { checked ->
                            onUpdateNotificationPrefs { it.copy(backgroundKeepAlive = checked) }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        TextButton(
                            onClick = onTestNotification,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = HermesIcons.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_notifications_test),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatCustomFontFailure(
    resources: Resources,
    failure: CustomFontImportFailure,
): String = when (failure) {
    CustomFontImportFailure.UNREADABLE -> resources.getString(R.string.settings_code_font_error_unreadable)
    CustomFontImportFailure.FILE_TOO_LARGE -> resources.getString(R.string.settings_code_font_error_too_large)
    CustomFontImportFailure.INVALID_FONT_FORMAT -> resources.getString(R.string.settings_code_font_error_invalid_format)
}
