package com.fesu.renjana.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import com.fesu.renjana.core.AppRuntimeRegistry
import com.fesu.renjana.core.InstanceState
import com.fesu.renjana.database.InstanceAppEntity
import com.fesu.renjana.models.Instance
import com.fesu.renjana.ui.components.AppIcon
import com.fesu.renjana.ui.components.EmptyStateIllustration
import com.fesu.renjana.ui.components.Haptics
import com.fesu.renjana.ui.components.PressableCard
import com.fesu.renjana.ui.components.RunningIndicator
import com.fesu.renjana.ui.components.ShimmerInstanceCard
import com.fesu.renjana.ui.components.StaggeredEntrance
import com.fesu.renjana.ui.components.StatHeader
import com.fesu.renjana.ui.components.rememberHaptics
import com.fesu.renjana.ui.viewmodels.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HomeViewMode { LIST, GRID }

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onNavigateToApps: () -> Unit = {},
    onInstanceClick: (String) -> Unit = {},
    onCreateInstance: (String) -> Unit = {}
) {
    val instances by viewModel.instances.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val createdInstanceId by viewModel.createdInstanceId.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var viewMode by remember { mutableStateOf(HomeViewMode.LIST) }
    var editMode by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var pendingStopId by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    // Track scroll state for list
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Per-app runtime state from the registry (reconciled with live processes
    // by the ViewModel's 5s refresh) — replaces the old per-instance service poll.
    val runningApps by viewModel.runningApps.collectAsState()
    val runningStates = runningApps.groupBy { it.instanceId }
        .mapValues { (_, apps) -> InstanceState.RUNNING }

    val runningCount = runningStates.size
    val haptics = rememberHaptics()

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Navigate to new instance after creation
    LaunchedEffect(createdInstanceId) {
        createdInstanceId?.let { id ->
            onCreateInstance(id)
            viewModel.clearCreatedInstanceId()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("实例", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        haptics.tick()
                        viewMode = if (viewMode == HomeViewMode.LIST) HomeViewMode.GRID else HomeViewMode.LIST
                    }) {
                        Icon(
                            if (viewMode == HomeViewMode.LIST) Icons.Filled.ViewModule else Icons.Filled.ViewList,
                                contentDescription = if (viewMode == HomeViewMode.LIST) "切换到网格视图" else "切换到列表视图"
                        )
                    }
                    if (instances.isNotEmpty()) {
                        IconButton(onClick = {
                            haptics.tick()
                            editMode = !editMode
                        }) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "编辑实例",
                                tint = if (editMode) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (!editMode) {
                FloatingActionButton(
                    onClick = {
                        haptics.tap()
                        showCreateDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 10.dp
                    )
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "添加实例",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            // Stats
            if (instances.isNotEmpty() || isLoading) {
                StatHeader(
                    totalInstances = instances.size,
                    runningCount = runningCount
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Content
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Quick Switch bubble onboarding: only while apps are running
                    // and the overlay permission is still missing.
                    val overlayOk = android.provider.Settings.canDrawOverlays(context)
                    var bubbleBannerDismissed by remember { mutableStateOf(false) }
                    if (!overlayOk && runningApps.isNotEmpty() && !bubbleBannerDismissed) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "启用快速切换悬浮球，在运行中的应用之间快速跳转",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            android.net.Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }) { Text("启用") }
                                IconButton(onClick = { bubbleBannerDismissed = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "关闭",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                when {
                    isLoading && instances.isEmpty() -> {
                        Column { repeat(4) { ShimmerInstanceCard() } }
                    }
                    instances.isEmpty() -> {
                        EmptyStateHome(onNavigateToApps = {
                            haptics.tap()
                            onNavigateToApps()
                        })
                    }
                    viewMode == HomeViewMode.LIST -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(instances, key = { _, it -> it.id }) { index, instance ->
                                val state = runningStates[instance.id]
                                StaggeredEntrance(index = index) {
                                    InstanceListCard(
                                        instance = instance,
                                        isRunning = state == InstanceState.RUNNING,
                                        isPaused = state == InstanceState.PAUSED,
                                        editMode = editMode,
                                        viewModel = viewModel,
                                        onClick = {
                                            haptics.tap()
                                            if (editMode) editMode = false
                                            onInstanceClick(instance.id)
                                        },
                                        onLaunch = {
                                            haptics.tap()
                                            viewModel.launchInstance(instance.id)
                                        },
                                        onOpen = {
                                            haptics.tap()
                                            val lastApp = runningApps.lastOrNull { it.instanceId == instance.id }
                                            if (lastApp != null) {
                                                AppRuntimeRegistry.openApp(context, lastApp)
                                            }
                                        },
                                        onStop = {
                                            pendingStopId = instance.id
                                        },
                                        onDelete = {
                                            haptics.reject()
                                            pendingDeleteId = instance.id
                                        }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(instances, key = { it.id }) { instance ->
                                val state = runningStates[instance.id]
                                StaggeredEntrance(index = instances.indexOf(instance)) {
                                    InstanceGridCard(
                                        instance = instance,
                                        isRunning = state == InstanceState.RUNNING,
                                        isPaused = state == InstanceState.PAUSED,
                                        editMode = editMode,
                                        onClick = {
                                            haptics.tap()
                                            if (editMode) editMode = false
                                            onInstanceClick(instance.id)
                                        },
                                        onLaunch = {
                                            haptics.tap()
                                            viewModel.launchInstance(instance.id)
                                        },
                                        onStop = {
                                            pendingStopId = instance.id
                                        },
                                        onDelete = {
                                            haptics.reject()
                                            pendingDeleteId = instance.id
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                } // end Column (banner + list)
            }
        }
    }

    // Create Instance Dialog
    if (showCreateDialog) {
        CreateContainerDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                viewModel.createContainer(name)
                showCreateDialog = false
            }
        )
    }

    // Delete Instance Confirmation Dialog
    pendingStopId?.let { id ->
        val name = instances.firstOrNull { it.id == id }?.appName ?: "此实例"
        val appCount = runningApps.count { it.instanceId == id }
        com.fesu.renjana.ui.components.ConfirmDialog(
            title = "停止 $name？",
            message = "此实例中所有正在运行的应用（$appCount 个）都将被关闭，未保存的状态将会丢失。",
            confirmLabel = "停止",
            onConfirm = {
                viewModel.stopInstance(id)
                pendingStopId = null
            },
            onDismiss = { pendingStopId = null }
        )
    }

    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("删除实例") },
            text = { Text("这将永久删除该实例及其所有数据，是否继续？") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteInstance(id); pendingDeleteId = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CreateContainerDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var containerName by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {
            onDismiss()
            containerName = ""
            nameError = null
        },
        title = { Text("新建实例", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "每个实例的应用、存储和账号都是相互独立的。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = containerName,
                    onValueChange = {
                        containerName = it
                        nameError = null
                    },
                    label = { Text("实例名称") },
                    placeholder = { Text("例如：工作、游戏、购物") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err, color = MaterialTheme.colorScheme.error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (containerName.isBlank()) {
                        nameError = "名称不能为空"
                    } else {
                        onCreate(containerName.trim())
                        containerName = ""
                    }
                }
            ) { Text("创建实例") }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                containerName = ""
            }) { Text("取消") }
        }
    )
}

@Composable
private fun EmptyStateHome(onNavigateToApps: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateIllustration(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "暂无实例",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "克隆你喜欢的应用，同时运行多个账号",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilledTonalButton(
            onClick = onNavigateToApps,
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("浏览可克隆的应用")
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun InstanceListCard(
    instance: Instance,
    isRunning: Boolean,
    isPaused: Boolean,
    editMode: Boolean,
    viewModel: HomeViewModel,
    onClick: () -> Unit,
    onLaunch: () -> Unit,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy年M月d日", Locale.getDefault()) }
    val scale by animateFloatAsState(if (editMode) 0.97f else 1f, label = "cardScale")
    val instanceApps by viewModel.getAppsForInstance(instance.id).collectAsState(initial = emptyList())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .combinedClickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (editMode) 0.dp else 1.dp),
        border = if (editMode) androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        ) else null
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini app grid — up to 4 icons
                Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.BottomEnd) {
                    when {
                        instanceApps.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "添加应用",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        instanceApps.size == 1 -> {
                            AppIcon(
                                packageName = instanceApps[0].packageName,
                                size = 52.dp,
                                showRenjanaBadge = true,
                                instanceColor = instance.config.instanceColor,
                                instanceEmoji = instance.config.instanceEmoji
                            )
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.size(52.dp),
                                userScrollEnabled = false
                            ) {
                                items(instanceApps.take(4)) { app ->
                                    AppIcon(
                                        packageName = app.packageName,
                                        size = 24.dp,
                                        showRenjanaBadge = false
                                    )
                                }
                            }
                            if (instanceApps.size > 4) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${instanceApps.size - 4}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = instance.appName.ifBlank { instance.appName },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isRunning || isPaused) {
                            Spacer(modifier = Modifier.width(6.dp))
                            RunningIndicator(
                                isRunning = isRunning,
                                isPaused = isPaused,
                                size = 7.dp
                            )
                        }
                    }
                    Text(
                        text = if (instanceApps.isEmpty()) "尚未添加应用"
                               else instanceApps.joinToString(", ", limit = 2) { it.appName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateFormat.format(Date(instance.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 11.sp
                    )
                }
                if (!editMode) {
                    if (isRunning || isPaused) {
                        IconButton(onClick = onOpen, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.OpenInNew,
                                contentDescription = "打开实例",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Stop,
                                contentDescription = "停止实例",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (instanceApps.isNotEmpty() || instance.packageName.isNotBlank()) {
                        IconButton(onClick = onLaunch, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = "启动实例",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            if (editMode) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                        .clickable(onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "删除实例",
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun InstanceGridCard(
    instance: Instance,
    isRunning: Boolean,
    isPaused: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onLaunch: () -> Unit,
    onStop: () -> Unit,
    onDelete: () -> Unit
) {
    val scale by animateFloatAsState(if (editMode) 0.97f else 1f, label = "gridScale")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .combinedClickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (editMode) 0.dp else 1.dp),
        border = if (editMode) androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        ) else null
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    AppIcon(
                        packageName = instance.packageName,
                        size = 52.dp,
                        showRenjanaBadge = true,
                        instanceColor = instance.config.instanceColor,
                        instanceEmoji = instance.config.instanceEmoji
                    )
                    if (isRunning || isPaused) {
                        RunningIndicator(
                            isRunning = isRunning,
                            isPaused = isPaused,
                            size = 8.dp,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = instance.appName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!editMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isRunning || isPaused) {
                        OutlinedButton(
                            onClick = onStop,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("停止", fontSize = 11.sp)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onLaunch,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("启动", fontSize = 11.sp)
                        }
                    }
                }
            }
            if (editMode) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                        .clickable(onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "删除实例",
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
