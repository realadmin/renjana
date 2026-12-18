package com.fesu.renjana.ui.screens

import com.fesu.renjana.utils.L

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Layers
import com.fesu.renjana.core.InstanceShortcutManager
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.fesu.renjana.RenjanaApplication
import com.fesu.renjana.core.InstanceState
import com.fesu.renjana.core.DeviceDatabase
import com.fesu.renjana.database.InstanceAppEntity
import com.fesu.renjana.ui.components.AppIcon
import com.fesu.renjana.ui.components.EmptyStateIllustration
import com.fesu.renjana.ui.components.Haptics
import com.fesu.renjana.ui.components.RunningIndicator
import com.fesu.renjana.ui.components.rememberHaptics
import com.fesu.renjana.ui.theme.StatusRunning
import com.fesu.renjana.ui.theme.StatusPaused
import com.fesu.renjana.ui.theme.StatusIdle
import com.fesu.renjana.ui.viewmodels.InstanceDetailViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InstanceDetailViewModelFactory(
    private val instanceId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return InstanceDetailViewModel(instanceId) as T
    }
}

enum class DetailTab(val label: String, val icon: ImageVector) {
    OVERVIEW(L("概览", "Overview"), Icons.Filled.Info),
    APPS(L("应用", "Apps"), Icons.Filled.Apps),
    CONFIG(L("配置", "Config"), Icons.Filled.Settings),
    DEVICE(L("设备", "Device"), Icons.Filled.PhoneAndroid),
    DANGER(L("危险", "Danger"), Icons.Filled.Warning)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstanceDetailScreen(
    instanceId: String,
    onNavigateBack: () -> Unit,
    onNavigateToDiagnostics: () -> Unit = {},
    onNavigateToAddApp: (instanceId: String) -> Unit = {},
    viewModel: InstanceDetailViewModel = viewModel(
        factory = InstanceDetailViewModelFactory(instanceId)
    )
) {
    val instance by viewModel.instance.collectAsState()
    val error by viewModel.error.collectAsState()
    val actionSuccess by viewModel.actionSuccess.collectAsState()
    val isDeleted by viewModel.isDeleted.collectAsState()
    val launchEligibility by viewModel.launchEligibility.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(DetailTab.OVERVIEW) }
    val haptics = rememberHaptics()
    var shortcutMessage by remember { mutableStateOf<String?>(null) }
    var showStopConfirm by remember { mutableStateOf(false) }

    // Per-app runtime state, reconciled against live processes by the ViewModel
    val runningApps by viewModel.runningApps.collectAsState()

    // Running state derives from live apps — accurate for multi-app instances
    var runningState by remember { mutableStateOf<InstanceState>(InstanceState.IDLE) }
    LaunchedEffect(runningApps) {
        runningState = if (runningApps.isNotEmpty()) InstanceState.RUNNING else InstanceState.IDLE
    }

    LaunchedEffect(isDeleted) { if (isDeleted) onNavigateBack() }
    LaunchedEffect(error) {
        error?.let { snackbarHostState.showSnackbar(it); viewModel.clearError() }
    }
    LaunchedEffect(actionSuccess) {
        actionSuccess?.let { snackbarHostState.showSnackbar(it); viewModel.clearActionSuccess() }
    }
    LaunchedEffect(shortcutMessage) {
        shortcutMessage?.let { snackbarHostState.showSnackbar(it); shortcutMessage = null }
    }

    if (showStopConfirm) {
        com.fesu.renjana.ui.components.StopConfirmDialog(
            what = viewModel.instance.value?.appName ?: L("此实例", "this instance"),
            onConfirm = { showStopConfirm = false; viewModel.stopInstance() },
            onDismiss = { showStopConfirm = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(L("删除实例", "Delete Instance"), fontWeight = FontWeight.Bold) },
            text = { Text(L("这将永久删除此实例及其全部数据，且无法恢复。", "This will permanently delete this instance and all its data. This cannot be undone.")) },
            confirmButton = {
                TextButton(
                    onClick = { showDeleteDialog = false; viewModel.deleteInstance() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(L("删除", "Delete")) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(L("取消", "Cancel")) } }
        )
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(L("清除数据", "Clear Data"), fontWeight = FontWeight.Bold) },
            text = { Text(L("这将清除此实例的全部数据（文件、缓存、偏好设置）。是否继续？", "This will clear all data for this instance (files, cache, preferences). Continue?")) },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false; viewModel.clearData() }) { Text(L("清除", "Clear")) }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text(L("取消", "Cancel")) } }
        )
    }
    // ── Customize Dialog (color + emoji) ──────────────────────────────────
    if (showCustomizeDialog) {
        val presetColors = listOf(
            "#F44336" to L("红色", "Red"),
            "#FF5722" to L("橙色", "Orange"),
            "#FFC107" to L("琥珀色", "Amber"),
            "#4CAF50" to L("绿色", "Green"),
            "#009688" to L("青色", "Teal"),
            "#2196F3" to L("蓝色", "Blue"),
            "#3F51B5" to L("靛蓝色", "Indigo"),
            "#9C27B0" to L("紫色", "Purple"),
            "#E91E63" to L("粉色", "Pink"),
            "#607D8B" to L("蓝灰色", "Blue Grey"),
            "#795548" to L("棕色", "Brown"),
            "#FF9800" to L("深橙色", "Deep Orange")
        )
        var pendingColor by remember { mutableStateOf(instance?.config?.instanceColor) }
        var pendingEmoji by remember { mutableStateOf(instance?.config?.instanceEmoji ?: "") }
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text(L("自定义图标", "Customize Icon"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Color grid
                    Text(
                        L("强调色", "Accent Color"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(6),
                        modifier = Modifier.height(80.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(presetColors) { (hex, name) ->
                            val selected = pendingColor == hex
                            val parsedColor = try {
                                androidx.compose.ui.graphics.Color(
                                    android.graphics.Color.parseColor(hex)
                                )
                            } catch (e: Exception) { MaterialTheme.colorScheme.primary }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(parsedColor)
                                    .then(
                                        if (selected) Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            CircleShape
                                        ) else Modifier
                                    )
                                    .clickable(onClickLabel = L("使用 $name 强调色", "Use $name accent color")) { pendingColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = L("$name 已选中", "$name selected"),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        // "None" option
                        item {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .then(
                                        if (pendingColor == null) Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            CircleShape
                                        ) else Modifier
                                    )
                                    .clickable(onClickLabel = L("移除强调色", "Remove accent color")) { pendingColor = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "✕",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    // Emoji input
                    Text(
                        L("标签 / 表情符号（最多 2 个字符）", "Label / Emoji (max 2 chars)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pendingEmoji,
                        onValueChange = { if (it.length <= 2) pendingEmoji = it },
                        placeholder = { Text(L("例如：2 或 🔥", "e.g. 2 or 🔥")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateVisualConfig(pendingColor, pendingEmoji)
                    showCustomizeDialog = false
                }) { Text(L("保存", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) { Text(L("取消", "Cancel")) }
            }
        )
    }

    if (showRenameDialog) {
        var editName by remember { mutableStateOf(instance?.appName ?: "") }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(L("重命名", "Rename"), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editName, onValueChange = { editName = it },
                    label = { Text(L("名称", "Name")) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editName.isNotBlank()) viewModel.renameInstance(editName.trim())
                    showRenameDialog = false
                }) { Text(L("保存", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text(L("取消", "Cancel")) } }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val inst = instance
        if (inst == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        val dateFormat = remember(com.fesu.renjana.utils.I18n.revision.value) { SimpleDateFormat(L("yyyy年M月d日 HH:mm", "dd MMM yyyy, HH:mm"), Locale.getDefault()) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // ── Hero Header with gradient (single layer — no nested surface box) ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to MaterialTheme.colorScheme.primaryContainer,
                                0.6f to MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                                1f to MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(24.dp)
                    .padding(bottom = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = L("返回", "Back"))
                        }
                        Row {
                            IconButton(onClick = {
                                val pinned = InstanceShortcutManager.requestPinShortcut(context, inst)
                                shortcutMessage = if (pinned) L("快捷方式已添加到主屏幕", "Shortcut added to homescreen")
                                                  else L("此启动器不支持主屏幕快捷方式", "Homescreen shortcuts not supported on this launcher")
                            }) {
                                Icon(Icons.Filled.Home, contentDescription = L("添加到主屏幕", "Add to homescreen"))
                            }
                            IconButton(onClick = { showRenameDialog = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = L("重命名", "Rename"))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(
                            packageName = inst.packageName,
                            size = 72.dp,
                            showRenjanaBadge = true,
                            instanceColor = inst.config.instanceColor,
                            instanceEmoji = inst.config.instanceEmoji
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = inst.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                RunningIndicator(
                                    isRunning = runningState == InstanceState.RUNNING,
                                    isPaused = runningState == InstanceState.PAUSED,
                                    size = 9.dp
                                )
                            }
                            Text(
                                text = if (inst.packageName.isNotBlank()) inst.packageName else L("容器（${launchEligibility.appCount} 个应用）", "Container (${launchEligibility.appCount} apps)"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (inst.versionName.isNotBlank()) {
                                Text(
                                    text = "v${inst.versionName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = when (runningState) {
                                    InstanceState.RUNNING -> L("运行中", "Running")
                                    InstanceState.PAUSED -> L("已暂停", "Paused")
                                    InstanceState.STOPPED -> L("已停止", "Stopped")
                                    InstanceState.ERROR -> L("错误", "Error")
                                    else -> L("空闲", "Idle")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when (runningState) {
                                    InstanceState.RUNNING -> MaterialTheme.colorScheme.primary
                                    InstanceState.PAUSED -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    if (runningState == InstanceState.RUNNING || runningState == InstanceState.PAUSED) {
                        Button(
                            onClick = { haptics.confirm(); showStopConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(L("停止", "Stop"), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        val appCount = launchEligibility.appCount
                        Button(
                            onClick = {
                                haptics.confirm()
                                when {
                                    launchEligibility.canLaunchInstance -> viewModel.launchInstance()
                                    appCount == 0 -> onNavigateToAddApp(inst.id)
                                    else -> selectedTab = DetailTab.APPS
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when (appCount) {
                                    0 -> L("添加应用以启动", "Add App to Launch")
                                    1 -> L("启动实例", "Launch Instance")
                                    else -> L("选择要启动的应用", "Choose App to Launch")
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!launchEligibility.canLaunchInstance) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (appCount == 0) {
                                    L("启动前请先为此实例添加应用。", "Add an app to this Instance before launching.")
                                } else {
                                    L("此实例包含多个应用，请在“应用”中使用播放按钮启动。", "This Instance has multiple apps. Use a play button in Apps.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ── Tab Bar ──
            val tabs = DetailTab.values()
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOf(selectedTab),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                divider = {}
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                        icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        selectedContentColor = if (tab == DetailTab.DANGER) MaterialTheme.colorScheme.error
                                               else MaterialTheme.colorScheme.primary,
                        unselectedContentColor = if (tab == DetailTab.DANGER) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                                 else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Tab Content ──
            when (selectedTab) {
                DetailTab.OVERVIEW -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // ── Customize Card ────────────────────────────────
                        SectionCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCustomizeDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Color preview circle
                                    val accentColor = inst.config.instanceColor?.let {
                                        try {
                                            androidx.compose.ui.graphics.Color(
                                                android.graphics.Color.parseColor(it)
                                            )
                                        } catch (e: Exception) { null }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                accentColor ?: MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .then(
                                                if (accentColor == null) Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                    CircleShape
                                                ) else Modifier
                                            )
                                    )
                                    Column {
                                        Text(
                                            L("自定义", "Customize"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            buildString {
                                                val c = inst.config.instanceColor
                                                val e = inst.config.instanceEmoji
                                                if (c != null) append(c)
                                                if (c != null && !e.isNullOrBlank()) append("  ·  ")
                                                if (!e.isNullOrBlank()) append(e)
                                                if (c == null && e.isNullOrBlank()) append(L("未设置颜色或标签", "No color or label set"))
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!inst.config.instanceEmoji.isNullOrBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = inst.config.instanceEmoji!!,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                        SectionCard {
                            InfoRow(L("创建时间", "Created"), dateFormat.format(Date(inst.createdAt)))
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            InfoRow(L("上次使用", "Last Used"), dateFormat.format(Date(inst.lastUsed)))
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            InfoRow(L("版本", "Version"), "${inst.versionName} (${inst.versionCode})")
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            InfoRow(L("实例 ID", "Instance ID"), inst.id)
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            InfoRow(L("数据路径", "Data Path"), inst.dataPath, maxLines = 2)
                        }
                        FilledTonalButton(
                            onClick = onNavigateToDiagnostics,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(L("运行诊断", "Run Diagnostics"))
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
                DetailTab.APPS -> {
                    val instanceApps by viewModel.instanceApps.collectAsState()
                    var pendingRemovePackage by remember { mutableStateOf<String?>(null) }
                    var pendingClosePackage by remember { mutableStateOf<String?>(null) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (instanceApps.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                EmptyStateIllustration(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = L("此实例中没有应用", "No apps in this Instance"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = L("启动此实例前请先添加应用", "Add an app before launching this Instance"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = if (instanceApps.size == 1) {
                                    L("使用播放按钮启动此应用。", "Use the play button to launch this app.")
                                } else {
                                    L("使用每个应用的播放按钮，在此实例中启动它。", "Use each app's play button to launch it in this Instance.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            instanceApps.forEach { app ->
                                val running = runningApps.firstOrNull { it.packageName == app.packageName }
                                val runDuration = running?.let {
                                    val mins = (System.currentTimeMillis() - it.startedAt) / 60_000
                                    if (mins < 1) L("刚刚", "just now") else L("$mins 分钟", "for $mins min")
                                }
                                ListItem(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (running != null) viewModel.openApp(app.packageName)
                                            else viewModel.launchApp(app.packageName)
                                        },
                                    headlineContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(app.appName, fontWeight = FontWeight.Medium)
                                            if (running != null) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                RunningIndicator(isRunning = true, isPaused = false, size = 8.dp)
                                            }
                                        }
                                    },
                                    supportingContent = {
                                        Column {
                                            Text(
                                                app.packageName,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = if (running != null) L("运行中（$runDuration）", "Running $runDuration") else L("已停止", "Stopped"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (running != null) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingContent = {
                                        AppIcon(
                                            packageName = app.packageName,
                                            size = 44.dp,
                                            showRenjanaBadge = false
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (running != null) {
                                                FilledIconButton(
                                                    onClick = { viewModel.openApp(app.packageName) },
                                                    colors = IconButtonDefaults.filledIconButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ),
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.OpenInNew,
                                                        contentDescription = L("打开 ${app.appName}", "Open ${app.appName}"),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = { pendingClosePackage = app.packageName },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = L("关闭 ${app.appName}", "Close ${app.appName}"),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            } else {
                                                FilledIconButton(
                                                    onClick = { viewModel.launchApp(app.packageName) },
                                                    colors = IconButtonDefaults.filledIconButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ),
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.PlayArrow,
                                                        contentDescription = L("启动 ${app.appName}", "Launch ${app.appName}"),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = { pendingRemovePackage = app.packageName },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = L("移除 ${app.appName}", "Remove ${app.appName}"),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                                Divider(modifier = Modifier.padding(horizontal = 8.dp))
                            }
                        }
                        OutlinedButton(
                            onClick = { onNavigateToAddApp(inst.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(L("添加应用", "Add App"))
                        }
                        pendingRemovePackage?.let { pkg ->
                            AlertDialog(
                                onDismissRequest = { pendingRemovePackage = null },
                                title = { Text(L("移除应用", "Remove App")) },
                                text = { Text(L("从此实例中移除 $pkg？", "Remove $pkg from this instance?")) },
                                confirmButton = {
                                    TextButton(
                                        onClick = { viewModel.removeApp(pkg); pendingRemovePackage = null },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text(L("移除", "Remove")) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { pendingRemovePackage = null }) { Text(L("取消", "Cancel")) }
                                }
                            )
                        }
                        pendingClosePackage?.let { pkg ->
                            val appLabel = instanceApps.firstOrNull { it.packageName == pkg }?.appName ?: pkg
                            com.fesu.renjana.ui.components.StopConfirmDialog(
                                what = appLabel,
                                onConfirm = { viewModel.closeApp(pkg); pendingClosePackage = null },
                                onDismiss = { pendingClosePackage = null }
                            )
                        }
                    }
                }
                DetailTab.CONFIG -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionCard {
                            ConfigToggleRow(
                                icon = Icons.Filled.CloudOff,
                                title = L("Google 服务（GMS）", "Google Services (GMS)"),
                                subtitle = L("拦截 Google 登录、Firebase、Play Billing", "Intercept Google Sign-In, Firebase, Play Billing"),
                                checked = inst.config.enableGms,
                                onCheckedChange = { viewModel.toggleGms(it) }
                            )
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            ConfigToggleRow(
                                icon = Icons.Filled.VerifiedUser,
                                title = L("伪装签名", "Spoof Signature"),
                                subtitle = L("隐藏原始 APK 签名", "Hide the original APK signature"),
                                checked = inst.config.spoofSignature,
                                onCheckedChange = { viewModel.toggleSpoofSignature(it) }
                            )
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            ConfigToggleRow(
                                icon = Icons.Filled.Security,
                                title = L("防检测", "Anti-Detection"),
                                subtitle = L("防止被目标应用检测", "Prevent detection by target app"),
                                checked = inst.config.enableAntiDetection,
                                onCheckedChange = { viewModel.toggleAntiDetection(it) }
                            )
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            ConfigToggleRow(
                                icon = Icons.Filled.Fingerprint,
                                title = L("指纹伪装", "Fingerprint Spoofing"),
                                subtitle = L("随机化设备指纹", "Randomize device fingerprint"),
                                checked = inst.config.enableFingerprint,
                                onCheckedChange = { viewModel.toggleFingerprint(it) }
                            )
                        }

                        // ── Quick Switch Bubble ──────────────────────────────
                        val context = LocalContext.current
                        var overlayGranted by remember {
                            mutableStateOf(Settings.canDrawOverlays(context))
                        }
                        SectionCard {
                            ConfigToggleRow(
                                icon = Icons.Outlined.Layers,
                                title = L("快速切换悬浮球", "Quick switch bubble"),
                                subtitle = if (overlayGranted)
                                    L("用于在运行中的实例之间切换的悬浮球", "Floating bubble to switch between running instances")
                                else
                                    L("点击以先授予悬浮窗权限", "Tap to grant overlay permission first"),
                                checked = overlayGranted &&
                                    RenjanaApplication.get().bubbleService != null,
                                onCheckedChange = { enabled ->
                                    if (!Settings.canDrawOverlays(context)) {
                                        // Send user to the system overlay permission screen
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        context.startActivity(intent)
                                    } else {
                                        overlayGranted = true
                                        if (enabled) {
                                            com.fesu.renjana.core.QuickSwitchBubbleService
                                                .start(context)
                                        } else {
                                            com.fesu.renjana.core.QuickSwitchBubbleService
                                                .stop(context)
                                        }
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
                DetailTab.DEVICE -> {
                    DeviceSpoofSection(
                        instance = inst,
                        viewModel = viewModel
                    )
                }
                DetailTab.DANGER -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                            DangerRow(
                                icon = Icons.Filled.Clear,
                                title = L("清除数据", "Clear Data"),
                                subtitle = L("重置文件、缓存和偏好设置", "Reset files, cache, and preferences"),
                                actionText = L("清除", "Clear"),
                                onClick = { showClearDialog = true },
                                textColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Divider(modifier = Modifier.padding(start = 16.dp))
                            DangerRow(
                                icon = Icons.Filled.Delete,
                                title = L("删除实例", "Delete Instance"),
                                subtitle = L("永久移除此实例", "Permanently remove this instance"),
                                actionText = L("删除", "Delete"),
                                onClick = { showDeleteDialog = true },
                                textColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) { Column { content() } }
}

@Composable
private fun InfoRow(label: String, value: String, maxLines: Int = 1) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value, style = MaterialTheme.typography.bodyMedium, maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(start = 16.dp)
        )
    }
}

@Composable
private fun ConfigToggleRow(
    icon: ImageVector, title: String, subtitle: String,
    checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = null, modifier = Modifier.size(24.dp),
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DangerRow(
    icon: ImageVector, title: String, subtitle: String,
    actionText: String, onClick: () -> Unit,
    textColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = textColor)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = textColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.7f))
        }
        TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = textColor)) {
            Text(actionText)
        }
    }
}

@Composable
private fun DeviceSpoofSection(
    instance: com.fesu.renjana.models.Instance,
    viewModel: InstanceDetailViewModel
) {
    val config = instance.config
    var model by remember(config.spoofModel) { mutableStateOf(config.spoofModel ?: "") }
    var brand by remember(config.spoofBrand) { mutableStateOf(config.spoofBrand ?: "") }
    var manufacturer by remember(config.spoofManufacturer) { mutableStateOf(config.spoofManufacturer ?: "") }
    var androidVersion by remember(config.spoofAndroidVersion) { mutableStateOf(config.spoofAndroidVersion ?: "") }
    var androidId by remember(config.spoofAndroidId) { mutableStateOf(config.spoofAndroidId ?: "") }
    var serial by remember(config.spoofSerial) { mutableStateOf(config.spoofSerial ?: "") }

    // Extended fingerprint state
    var canvasHash by remember(config.canvasHash) { mutableStateOf(config.canvasHash ?: "") }
    var canvasNoise by remember(config.canvasNoise) { mutableStateOf(config.canvasNoise?.toString() ?: "") }
    var screenDensityDpi by remember(config.screenDensityDpi) { mutableStateOf(config.screenDensityDpi?.toString() ?: "") }
    var screenWidthDp by remember(config.screenWidthDp) { mutableStateOf(config.screenWidthDp?.toString() ?: "") }
    var screenHeightDp by remember(config.screenHeightDp) { mutableStateOf(config.screenHeightDp?.toString() ?: "") }
    var screenRefreshRate by remember(config.screenRefreshRate) { mutableStateOf(config.screenRefreshRate?.toString() ?: "") }
    var sensorAccel by remember(config.sensorAccelerometer) { mutableStateOf(config.sensorAccelerometer ?: true) }
    var sensorGyro by remember(config.sensorGyroscope) { mutableStateOf(config.sensorGyroscope ?: false) }
    var sensorMag by remember(config.sensorMagnetometer) { mutableStateOf(config.sensorMagnetometer ?: false) }
    var sensorBaro by remember(config.sensorBarometer) { mutableStateOf(config.sensorBarometer ?: false) }
    var sensorProx by remember(config.sensorProximity) { mutableStateOf(config.sensorProximity ?: true) }
    var batteryCapacity by remember(config.batteryCapacityMah) { mutableStateOf(config.batteryCapacityMah?.toString() ?: "") }
    var wifiMac by remember(config.wifiMacPrefix) { mutableStateOf(config.wifiMacPrefix ?: "") }

    var extendedExpanded by remember { mutableStateOf(false) }

    val randomizedProfile by viewModel.randomizedProfile.collectAsState()
    val isFetchingDevice by viewModel.isFetchingDevice.collectAsState()

    // Auto-populate from DeviceRepository if fingerprint enabled and fields empty
    LaunchedEffect(config.enableFingerprint) {
        if (config.enableFingerprint && model.isBlank() && brand.isBlank()) {
            viewModel.randomizeDeviceProfile()
        }
    }

    // When ViewModel returns a randomized profile, populate the fields
    LaunchedEffect(randomizedProfile) {
        randomizedProfile?.let { p ->
            model = p.model
            brand = p.brand
            manufacturer = p.manufacturer
            androidVersion = p.androidVersion
            androidId = p.androidId
            serial = p.serial
            // Also populate extended fingerprint from DeviceDatabase
            val profile = DeviceDatabase.profiles.firstOrNull {
                it.model == p.model || it.brand.equals(p.brand, ignoreCase = true)
            }
            if (profile != null) {
                val seed = p.androidId.hashCode().toLong()
                val screenSpecs = DeviceDatabase.generateScreenSpecs(profile, seed)
                val sensorProfile = DeviceDatabase.generateSensorProfile(profile, seed)
                canvasHash = DeviceDatabase.generateCanvasHash(seed)
                canvasNoise = ((seed % 100).toFloat() / 1000f).toString()
                screenDensityDpi = screenSpecs.dpi.toString()
                screenWidthDp = screenSpecs.widthDp.toString()
                screenHeightDp = screenSpecs.heightDp.toString()
                screenRefreshRate = screenSpecs.refreshRate.toString()
                sensorAccel = sensorProfile.accelerometer
                sensorGyro = sensorProfile.gyroscope
                sensorMag = sensorProfile.magnetometer
                sensorBaro = sensorProfile.barometer
                sensorProx = sensorProfile.proximity
                batteryCapacity = DeviceDatabase.generateBatteryCapacity(profile, seed).toString()
                wifiMac = DeviceDatabase.generateWifiMacPrefix(profile.brand, seed)
            }
            viewModel.clearRandomizedProfile()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L("通过 Tadiphone 从数千个真实设备配置中随机生成。", "Randomize from thousands of real device profiles via Tadiphone."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = { viewModel.randomizeDeviceProfile() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                enabled = !isFetchingDevice
            ) {
                if (isFetchingDevice) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(L("随机生成", "Randomize"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        SectionCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SpoofTextField(L("设备型号", "Device Model"), model, L("例如：Galaxy S23", "e.g., Galaxy S23")) { model = it }
                SpoofTextField(L("品牌", "Brand"), brand, L("例如：Samsung", "e.g., Samsung")) { brand = it }
                SpoofTextField(L("制造商", "Manufacturer"), manufacturer, L("例如：Samsung", "e.g., Samsung")) { manufacturer = it }
                SpoofTextField(L("Android 版本", "Android Version"), androidVersion, L("例如：14", "e.g., 14")) { androidVersion = it }
                SpoofTextField("Android ID", androidId, L("16 位十六进制字符（自动生成）", "16-char hex (auto-generated)")) { androidId = it }
                SpoofTextField(L("序列号", "Serial Number"), serial, L("例如：RX8N400XXXXX", "e.g., RX8N400XXXXX")) { serial = it }
            }
        }

        Button(
            onClick = {
                viewModel.updateDeviceSpoof(
                    model = model, brand = brand, manufacturer = manufacturer,
                    androidVersion = androidVersion, androidId = androidId, serial = serial
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(L("保存设备身份", "Save Device Identity"), fontWeight = FontWeight.SemiBold)
        }

        // ── Extended Fingerprint Section ──────────────────────────────────
        Divider(modifier = Modifier.padding(vertical = 4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = if (extendedExpanded) L("收起扩展指纹", "Collapse extended fingerprint") else L("展开扩展指纹", "Expand extended fingerprint")) {
                    extendedExpanded = !extendedExpanded
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L("扩展指纹", "Extended Fingerprint"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (extendedExpanded) "▲" else "▼",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (extendedExpanded) {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // Canvas
                    Text(L("画布", "Canvas"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SpoofTextField(L("画布哈希（32 位十六进制字符）", "Canvas Hash (32-char hex)"), canvasHash, L("例如：a3f1...", "e.g., a3f1...")) { canvasHash = it }
                    SpoofTextField(L("画布噪声（0.000–0.099）", "Canvas Noise (0.000–0.099)"), canvasNoise, L("例如：0.042", "e.g., 0.042")) { canvasNoise = it }

                    Divider()

                    // Screen
                    Text(L("屏幕", "Screen"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SpoofTextField(L("密度 DPI", "Density DPI"), screenDensityDpi, L("例如：440", "e.g., 440")) { screenDensityDpi = it }
                    SpoofTextField(L("宽度 DP", "Width DP"), screenWidthDp, L("例如：392", "e.g., 392")) { screenWidthDp = it }
                    SpoofTextField(L("高度 DP", "Height DP"), screenHeightDp, L("例如：848", "e.g., 848")) { screenHeightDp = it }
                    SpoofTextField(L("刷新率（Hz）", "Refresh Rate (Hz)"), screenRefreshRate, L("例如：60.0", "e.g., 60.0")) { screenRefreshRate = it }

                    Divider()

                    // Sensors
                    Text(L("传感器", "Sensors"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SensorToggleRow(L("加速度计", "Accelerometer"), sensorAccel) { sensorAccel = it }
                    SensorToggleRow(L("陀螺仪", "Gyroscope"), sensorGyro) { sensorGyro = it }
                    SensorToggleRow(L("磁力计", "Magnetometer"), sensorMag) { sensorMag = it }
                    SensorToggleRow(L("气压计", "Barometer"), sensorBaro) { sensorBaro = it }
                    SensorToggleRow(L("距离传感器", "Proximity"), sensorProx) { sensorProx = it }

                    Divider()

                    // Battery & Network
                    Text(L("电池与网络", "Battery & Network"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SpoofTextField(L("电池容量（mAh）", "Battery Capacity (mAh)"), batteryCapacity, L("例如：4500", "e.g., 4500")) { batteryCapacity = it }
                    SpoofTextField(L("WiFi MAC 前缀", "WiFi MAC Prefix"), wifiMac, L("例如：AC:37:43", "e.g., AC:37:43")) { wifiMac = it }
                }
            }

            Button(
                onClick = {
                    val updatedConfig = config.copy(
                        canvasHash = canvasHash.ifBlank { null },
                        canvasNoise = canvasNoise.toFloatOrNull(),
                        screenDensityDpi = screenDensityDpi.toIntOrNull(),
                        screenWidthDp = screenWidthDp.toIntOrNull(),
                        screenHeightDp = screenHeightDp.toIntOrNull(),
                        screenRefreshRate = screenRefreshRate.toFloatOrNull(),
                        sensorAccelerometer = sensorAccel,
                        sensorGyroscope = sensorGyro,
                        sensorMagnetometer = sensorMag,
                        sensorBarometer = sensorBaro,
                        sensorProximity = sensorProx,
                        batteryCapacityMah = batteryCapacity.toIntOrNull(),
                        wifiMacPrefix = wifiMac.ifBlank { null },
                    )
                    viewModel.updateExtendedFingerprint(updatedConfig)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(L("保存扩展身份", "Save Extended Identity"), fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SensorToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SpoofTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            textStyle = MaterialTheme.typography.bodyMedium
        )
    }
}
