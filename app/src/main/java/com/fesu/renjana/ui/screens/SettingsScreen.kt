package com.fesu.renjana.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fesu.renjana.RenjanaApplication
import kotlinx.coroutines.launch
import com.fesu.renjana.ui.theme.AccentBlue
import com.fesu.renjana.ui.theme.AccentGreen
import com.fesu.renjana.ui.theme.AccentOrange
import com.fesu.renjana.ui.theme.AccentPink
import com.fesu.renjana.BuildConfig
import com.fesu.renjana.ui.theme.AccentPurple

data class AccentOption(val name: String, val color: Color)

private val accentOptions = listOf(
    AccentOption("蓝色", AccentBlue),
    AccentOption("紫色", AccentPurple),
    AccentOption("绿色", AccentGreen),
    AccentOption("橙色", AccentOrange),
    AccentOption("粉色", AccentPink),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    darkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    accentColor: Color = AccentBlue,
    onAccentChange: (Color) -> Unit = {},
    onNavigateToErrorLogs: () -> Unit = {}
) {
    val instanceManager = remember { RenjanaApplication.get().instanceManager }
    val instanceCount by instanceManager.getInstanceCount().collectAsState(initial = 0)
    var showClearAllDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("清除所有数据", fontWeight = FontWeight.Bold) },
            text = { Text("这将删除所有实例及其数据。此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch { instanceManager.deleteAllInstances() }
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("全部删除") }
            },
            dismissButton = { TextButton(onClick = { showClearAllDialog = false }) { Text("取消") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", fontWeight = FontWeight.Bold) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {

        // ── Appearance ──
        SectionTitle("外观")
        SettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Brightness6,
                title = "深色模式",
                subtitle = "纯黑 OLED 主题",
                checked = darkMode,
                onCheckedChange = onToggleDarkMode
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Palette, contentDescription = "强调色", modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("强调色", style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accentOptions.forEach { option ->
                        val isSelected = accentColor == option.color
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(option.color)
                                .semantics {
                                    contentDescription = "${option.name}强调色"
                                    selected = isSelected
                                }
                                .clickable(
                                    onClickLabel = "使用${option.name}强调色",
                                    onClick = { onAccentChange(option.color) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(14.dp)) {}
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Storage ──
        SectionTitle("存储")
        SettingsCard {
            SettingsInfoRow(icon = Icons.Filled.Storage, title = "实例", value = "$instanceCount")
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            ClickableRow(
                icon = Icons.Filled.CleaningServices,
                title = "清除所有数据",
                subtitle = "删除所有实例及其数据",
                isDanger = true,
                onClick = { showClearAllDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Diagnostics ──
        SectionTitle("诊断")
        SettingsCard {
            SettingsInfoRow(
                icon = Icons.Filled.Info,
                title = "每个实例的通知",
                value = "已启用"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            ClickableRow(
                icon = Icons.Filled.BugReport,
                title = "错误日志",
                subtitle = "查看崩溃报告和 logcat 捕获记录",
                isDanger = false,
                onClick = onNavigateToErrorLogs
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── About ──
        SectionTitle("关于")
        SettingsCard {
            SettingsInfoRow(icon = Icons.Filled.Info, title = "版本", value = BuildConfig.VERSION_NAME)
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            SettingsInfoRow(icon = Icons.Filled.Code, title = "应用", value = "Renjana 容器")
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("作者", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("JOSSKIXG", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Renjana 是一款 Android 虚拟容器，可使用不同账号运行同一应用的多个实例。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "仅供教育和研究用途。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp)
    ) { Column { content() } }
}

@Composable
private fun SettingsInfoRow(icon: ImageVector, title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector, title: String, subtitle: String,
    checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = title, modifier = Modifier.size(24.dp),
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
private fun ClickableRow(
    icon: ImageVector, title: String, subtitle: String,
    onClick: () -> Unit, isDanger: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = title, modifier = Modifier.size(24.dp),
            tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, style = MaterialTheme.typography.bodyLarge,
                color = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
