@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zflgm.lolm169

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val FlareBg = Color(0xFF070A12)
internal val FlareCard = Color(0xFF101725)
internal val FlareCardHi = Color(0xFF14263A)
internal val FlareText = Color(0xFFE8F0FB)
internal val FlareDim = Color(0xFF8B97AC)
internal val FlareAccent = Color(0xFF7CC4FF)
internal val FlareViolet = Color(0xFF9B7BFF)
internal val FlareLine = Color(0xFF1D2739)
internal val FlareGreen = Color(0xFF4DD0A1)
internal val FlareAmber = Color(0xFFFFB74D)
internal val FlareRed = Color(0xFFFF6B6B)

private enum class FlareSection(val label: String) {
    Scheduler("调度"),
    Games("游戏"),
    Settings("设置")
}

@Composable
internal fun FlareApp(
    apps: List<String>,
    isGrid: Boolean,
    ratios: Map<String, String>,
    modes: Map<String, String>,
    cleanMm: Map<String, Boolean>,
    records: Map<String, Boolean>,
    defaultRecord: Boolean,
    defaultMode: String,
    pendingRestore: PendingRestore?,
    onToggleDefaultRecord: () -> Unit,
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onSaveApp: (String, String, String, Boolean, Boolean) -> Unit,
    onLaunch: (String, String, String, Boolean, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onDefaultModeChange: (String) -> Unit,
    onUndoRestore: (PendingRestore) -> Unit,
    onDismissRestore: () -> Unit,
    onCleanWechat: () -> Unit,
    onRestore: () -> Unit
) {
    var sectionName by rememberSaveable { mutableStateOf(FlareSection.Scheduler.name) }
    val section = FlareSection.valueOf(sectionName)
    var reportsOpen by rememberSaveable { mutableStateOf(false) }
    var consolePkg by rememberSaveable { mutableStateOf<String?>(null) }

    if (reportsOpen) {
        ReportsScreen(onBack = { reportsOpen = false })
        return
    }

    Row(Modifier.fillMaxSize().background(FlareBg).statusBarsPadding().navigationBarsPadding()) {
        FlareNavRail(
            section = section,
            onSelect = { sectionName = it.name },
            onReports = { reportsOpen = true }
        )
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (section) {
                FlareSection.Scheduler -> SchedulerPage(
                    defaultMode = defaultMode,
                    pendingRestore = pendingRestore,
                    onDefaultModeChange = onDefaultModeChange,
                    onUndoRestore = onUndoRestore,
                    onDismissRestore = onDismissRestore
                )
                FlareSection.Games -> GamesPage(
                    apps = apps,
                    isGrid = isGrid,
                    ratios = ratios,
                    modes = modes,
                    pendingRestore = pendingRestore,
                    onToggleStyle = onToggleStyle,
                    onAdd = onAdd,
                    onOpenConsole = { consolePkg = it },
                    onUndoRestore = onUndoRestore,
                    onDismissRestore = onDismissRestore
                )
                FlareSection.Settings -> SettingsPage(
                    defaultRecord = defaultRecord,
                    defaultMode = defaultMode,
                    onToggleDefaultRecord = onToggleDefaultRecord,
                    onDefaultModeChange = onDefaultModeChange,
                    onCleanWechat = onCleanWechat,
                    onRestore = onRestore
                )
            }
        }
    }

    val pkg = consolePkg
    if (pkg != null) {
        LaunchConsole(
            pkg = pkg,
            ratioLabel = ratios[pkg] ?: DEFAULT_RATIO.label,
            mode = modes[pkg] ?: GLOBAL_MODE,
            cleanWechat = cleanMm[pkg] ?: true,
            record = records[pkg] ?: defaultRecord,
            defaultMode = defaultMode,
            onLaunch = { ratio, mode, clean, record ->
                consolePkg = null
                onLaunch(pkg, ratio, mode, clean, record)
            },
            onDismiss = { ratio, mode, clean, record ->
                onSaveApp(pkg, ratio, mode, clean, record)
                consolePkg = null
            },
            onRemove = {
                onRemove(pkg)
                consolePkg = null
            }
        )
    }
}

@Composable
private fun FlareNavRail(
    section: FlareSection,
    onSelect: (FlareSection) -> Unit,
    onReports: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(FlareCard)
            .padding(horizontal = 14.dp, vertical = 20.dp)
    ) {
        Text(
            "Flare",
            style = TextStyle(
                brush = Brush.linearGradient(listOf(Color(0xFFBFE2FF), FlareViolet)),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Text("性能调度器", color = FlareDim, fontSize = 11.sp)
        Spacer(Modifier.height(26.dp))
        NavItem(Icons.Rounded.Tune, "调度", section == FlareSection.Scheduler) {
            onSelect(FlareSection.Scheduler)
        }
        NavItem(Icons.Rounded.Apps, "游戏", section == FlareSection.Games) {
            onSelect(FlareSection.Games)
        }
        NavItem(Icons.Rounded.Insights, "战报", false) {
            onReports()
        }
        NavItem(Icons.Rounded.Settings, "设置", section == FlareSection.Settings) {
            onSelect(FlareSection.Settings)
        }
        Spacer(Modifier.weight(1f))
        Text("Uperf Game Turbo", color = FlareDim, fontSize = 10.sp)
        Text("Flare 1.4", color = Color(0xFF55607A), fontSize = 10.sp)
    }
}

@Composable
private fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) FlareAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) FlareAccent else FlareDim, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            color = if (selected) FlareText else FlareDim,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SchedulerPage(
    defaultMode: String,
    pendingRestore: PendingRestore?,
    onDefaultModeChange: (String) -> Unit,
    onUndoRestore: (PendingRestore) -> Unit,
    onDismissRestore: () -> Unit
) {
    var snapshot by remember { mutableStateOf(SchedulerSnapshot("", false, false, "")) }
    var loading by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf<String?>(null) }
    var restoring by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var pendingMode by remember { mutableStateOf<String?>(null) }
    var restoreRequest by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(refreshKey, pendingRestore) {
        loading = true
        snapshot = withContext(Dispatchers.IO) { UperfStore.load() }
        loading = false
    }

    LaunchedEffect(pendingMode) {
        val mode = pendingMode ?: return@LaunchedEffect
        applying = mode
        val ok = withContext(Dispatchers.IO) { UperfStore.setMode(mode) }
        if (ok) {
            snapshot = withContext(Dispatchers.IO) { UperfStore.load() }
        }
        applying = null
        pendingMode = null
        if (!ok) Toast.makeText(context, "切换失败，请检查 Uperf 与 root", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(restoreRequest) {
        if (!restoreRequest) return@LaunchedEffect
        restoring = true
        val ok = withContext(Dispatchers.IO) { UperfStore.restorePerapp() }
        snapshot = withContext(Dispatchers.IO) { UperfStore.load() }
        restoring = false
        restoreRequest = false
        Toast.makeText(
            context,
            if (ok) "已恢复 Uperf 按应用规则" else "恢复失败",
            Toast.LENGTH_SHORT
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("调度", "全局性能模式与 Uperf 状态")
        if (pendingRestore != null) {
            PendingRestoreBanner(pendingRestore, onUndoRestore, onDismissRestore)
        }
        StatusCard(snapshot, loading, applying)
        Text("全局模式", color = FlareDim, fontSize = 12.sp)
        val modes = UperfStore.modes
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlareModeCard(modes[0], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
            FlareModeCard(modes[1], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlareModeCard(modes[2], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
            FlareModeCard(modes[3], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
        }
        FlareModeCard(modes[4], snapshot, applying, restoring, Modifier.fillMaxWidth()) { pendingMode = it }
        Text("游戏退出后恢复", color = FlareDim, fontSize = 12.sp)
        DefaultModeRow(defaultMode, onDefaultModeChange)
        if (snapshot.perappBackedUp) {
            OutlinedButton(
                onClick = { restoreRequest = true },
                enabled = applying == null && !restoring,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, FlareLine)
            ) {
                Text(if (restoring) "正在恢复…" else "恢复 Uperf 按应用规则", color = FlareText, fontSize = 13.sp)
            }
        }
        Text(
            "Flare 接管后会写入「- powersave + * 当前模式」，原规则已备份；游戏模式通过临时切换全局模式实现。",
            color = FlareDim,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = FlareText, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = FlareDim, fontSize = 12.sp)
        }
        action?.invoke()
    }
}

@Composable
private fun PendingRestoreBanner(
    pending: PendingRestore,
    onUndo: (PendingRestore) -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF14261F))
            .border(BorderStroke(1.dp, FlareGreen.copy(alpha = 0.35f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "游戏已退出，已恢复到${UperfStore.labelOf(pending.restoredTo)}模式",
                color = FlareGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text("刚才的游戏模式：${UperfStore.labelOf(pending.gameMode)}", color = FlareDim, fontSize = 11.sp)
        }
        TextButton(onClick = { onUndo(pending) }) {
            Text("撤销", color = FlareAccent, fontSize = 13.sp)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = FlareDim, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StatusCard(s: SchedulerSnapshot, loading: Boolean, applying: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FlareCard)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Uperf Game Turbo", color = FlareText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    loading -> "读取中"
                    s.available -> "v${s.version.ifBlank { "?" }}"
                    else -> "未检测到"
                },
                color = FlareDim,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (s.running) FlareGreen else FlareAmber)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    !s.available -> "模块未安装"
                    s.running -> "守护进程运行中"
                    else -> "守护进程已暂停"
                },
                color = FlareDim,
                fontSize = 12.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    s.perappManaged -> "已接管按应用规则"
                    s.perappBackedUp -> "按应用规则生效中"
                    else -> "默认按应用规则"
                },
                color = if (s.perappManaged) FlareGreen else FlareDim,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("当前模式", color = FlareDim, fontSize = 11.sp)
        Text(
            when {
                applying != null -> "切换到${UperfStore.labelOf(applying)}…"
                s.mode.isBlank() -> "未知"
                else -> UperfStore.labelOf(s.mode)
            },
            color = FlareAccent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FlareModeCard(
    mode: UperfMode,
    snapshot: SchedulerSnapshot,
    applying: String?,
    restoring: Boolean,
    modifier: Modifier,
    onSelect: (String) -> Unit
) {
    val selected = snapshot.mode == mode.value
    val enabled = snapshot.available && applying == null && !restoring
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) FlareCardHi else FlareCard)
            .border(
                BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) FlareAccent else FlareLine),
                RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled) { onSelect(mode.value) }
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                mode.label,
                color = if (selected) FlareAccent else FlareText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            when {
                applying == mode.value -> CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = FlareAccent,
                    strokeWidth = 2.dp
                )
                selected -> Text("当前", color = FlareAccent, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(mode.desc, color = FlareDim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Text(mode.value, color = if (selected) FlareViolet else Color(0xFF55607A), fontSize = 10.sp)
    }
}

@Composable
private fun DefaultModeRow(defaultMode: String, onChange: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UperfStore.modes.forEach { mode ->
            SelectChip(
                label = mode.label,
                selected = defaultMode == mode.value,
                onClick = { onChange(mode.value) }
            )
        }
    }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) FlareAccent.copy(alpha = 0.16f) else FlareCard)
            .border(BorderStroke(1.dp, if (selected) FlareAccent else FlareLine), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, color = if (selected) FlareAccent else FlareDim, fontSize = 13.sp)
    }
}

@Composable
private fun GamesPage(
    apps: List<String>,
    isGrid: Boolean,
    ratios: Map<String, String>,
    modes: Map<String, String>,
    pendingRestore: PendingRestore?,
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onOpenConsole: (String) -> Unit,
    onUndoRestore: (PendingRestore) -> Unit,
    onDismissRestore: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp)) {
        PageHeader("游戏", "${apps.size} 个应用 · 点击进入启动控制台") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleStyle) {
                    Icon(
                        if (isGrid) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "切换视图",
                        tint = FlareDim
                    )
                }
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = FlareAccent, contentColor = Color(0xFF04101F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加", fontSize = 13.sp)
                }
            }
        }
        if (pendingRestore != null) {
            Spacer(Modifier.height(12.dp))
            PendingRestoreBanner(pendingRestore, onUndoRestore, onDismissRestore)
        }
        if (apps.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("还没有添加应用", color = FlareText, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("点右上角「添加」，把游戏或横屏应用加进来。", color = FlareDim, fontSize = 12.sp)
            }
            return
        }
        Spacer(Modifier.height(14.dp))
        if (isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                gridItems(apps, key = { it }) { pkg ->
                    GameCard(
                        pkg = pkg,
                        ratioLabel = ratios[pkg] ?: DEFAULT_RATIO.label,
                        mode = modes[pkg] ?: GLOBAL_MODE,
                        onClick = { onOpenConsole(pkg) }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listItems(apps, key = { it }) { pkg ->
                    GameRow(
                        pkg = pkg,
                        ratioLabel = ratios[pkg] ?: DEFAULT_RATIO.label,
                        mode = modes[pkg] ?: GLOBAL_MODE,
                        onClick = { onOpenConsole(pkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameCard(pkg: String, ratioLabel: String, mode: String, onClick: () -> Unit) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    val pm = context.packageManager
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            AppIcon(pm, pkg, 62.dp)
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FlareAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF04101F), modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            label,
            color = FlareText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniBadge(ratioLabel, FlareAccent)
            MiniBadge(if (mode == GLOBAL_MODE) "跟随全局" else UperfStore.labelOf(mode), FlareViolet)
        }
    }
}

@Composable
private fun GameRow(pkg: String, ratioLabel: String, mode: String, onClick: () -> Unit) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    val pm = context.packageManager
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlareCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(pm, pkg, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = FlareText, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniBadge(ratioLabel, FlareAccent)
                MiniBadge(if (mode == GLOBAL_MODE) "跟随全局" else UperfStore.labelOf(mode), FlareViolet)
            }
        }
        Icon(Icons.Rounded.PlayArrow, contentDescription = "启动", tint = FlareDim)
    }
}

@Composable
private fun MiniBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, color = color, fontSize = 10.sp)
    }
}

@Composable
private fun SettingsPage(
    defaultRecord: Boolean,
    defaultMode: String,
    onToggleDefaultRecord: () -> Unit,
    onDefaultModeChange: (String) -> Unit,
    onCleanWechat: () -> Unit,
    onRestore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("设置", "启动、清理与恢复")
        SettingsCard {
            SettingSwitchRow(
                title = "新游戏默认记录",
                subtitle = "新添加的游戏默认开启性能记录；已有游戏在启动控制台单独设置",
                checked = defaultRecord,
                onCheckedChange = { onToggleDefaultRecord() }
            )
        }
        SettingsCard {
            Column(Modifier.padding(16.dp)) {
                Text("默认恢复模式", color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("游戏退出后自动恢复到这个模式", color = FlareDim, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                DefaultModeRow(defaultMode, onDefaultModeChange)
            }
        }
        SettingsCard {
            SettingActionRow("清微信", "停止微信进程并移除最近任务卡片", onCleanWechat)
        }
        SettingsCard {
            SettingActionRow("恢复显示", "重置分辨率、旋转和 Uperf 状态", onRestore)
        }
        SettingsCard {
            Column(Modifier.padding(16.dp)) {
                Text("关于", color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text("Flare 性能调度器 1.4", color = FlareDim, fontSize = 12.sp)
                Text("模块：lolm_169_auto · Uperf Game Turbo", color = FlareDim, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(18.dp))
    ) {
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = FlareText, fontSize = 14.sp)
            Text(subtitle, color = FlareDim, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = FlareAccent)
        )
    }
}

@Composable
private fun SettingActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = FlareText, fontSize = 14.sp)
            Text(subtitle, color = FlareDim, fontSize = 11.sp)
        }
        Text("执行", color = FlareAccent, fontSize = 12.sp)
    }
}

@Composable
private fun LaunchConsole(
    pkg: String,
    ratioLabel: String,
    mode: String,
    cleanWechat: Boolean,
    record: Boolean,
    defaultMode: String,
    onLaunch: (String, String, Boolean, Boolean) -> Unit,
    onDismiss: (String, String, Boolean, Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    val pm = context.packageManager
    var ratio by rememberSaveable(pkg) { mutableStateOf(ratioLabel) }
    var selectedMode by rememberSaveable(pkg) { mutableStateOf(mode) }
    var clean by rememberSaveable(pkg) { mutableStateOf(cleanWechat) }
    var recordEnabled by rememberSaveable(pkg) { mutableStateOf(record) }

    BackHandler { onDismiss(ratio, selectedMode, clean, recordEnabled) }

    Dialog(
        onDismissRequest = { onDismiss(ratio, selectedMode, clean, recordEnabled) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B1220), FlareBg, FlareBg)))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 顶部操作栏：启动按钮固定在右上角，任何滚动都不会把它推走
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("启动控制台", color = FlareText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        label,
                        color = FlareDim,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onLaunch(ratio, selectedMode, clean, recordEnabled) },
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FlareAccent, contentColor = Color(0xFF04101F))
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("启动游戏", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = { onDismiss(ratio, selectedMode, clean, recordEnabled) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = FlareDim)
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val stacked = maxWidth < 840.dp
                if (stacked) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ConsoleHero(
                            label = label,
                            pkg = pkg,
                            pm = pm,
                            ratioLabel = ratio,
                            selectedMode = selectedMode,
                            defaultMode = defaultMode,
                            record = recordEnabled,
                            fillHeight = false,
                            onRemove = onRemove,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ConsoleSettings(
                            ratio = ratio,
                            selectedMode = selectedMode,
                            clean = clean,
                            record = recordEnabled,
                            defaultMode = defaultMode,
                            scrollable = false,
                            onRatio = { ratio = it },
                            onMode = { selectedMode = it },
                            onClean = { clean = it },
                            onRecord = { recordEnabled = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ConsoleHero(
                            label = label,
                            pkg = pkg,
                            pm = pm,
                            ratioLabel = ratio,
                            selectedMode = selectedMode,
                            defaultMode = defaultMode,
                            record = recordEnabled,
                            fillHeight = true,
                            onRemove = onRemove,
                            modifier = Modifier.weight(0.36f).fillMaxHeight()
                        )
                        ConsoleSettings(
                            ratio = ratio,
                            selectedMode = selectedMode,
                            clean = clean,
                            record = recordEnabled,
                            defaultMode = defaultMode,
                            scrollable = true,
                            onRatio = { ratio = it },
                            onMode = { selectedMode = it },
                            onClean = { clean = it },
                            onRecord = { recordEnabled = it },
                            modifier = Modifier.weight(0.64f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleHero(
    label: String,
    pkg: String,
    pm: android.content.pm.PackageManager,
    ratioLabel: String,
    selectedMode: String,
    defaultMode: String,
    record: Boolean,
    fillHeight: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(132.dp)
                    .background(
                        Brush.radialGradient(listOf(FlareViolet.copy(alpha = 0.28f), Color.Transparent)),
                        RoundedCornerShape(50)
                    )
            )
            AppIcon(pm, pkg, 88.dp)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            label,
            color = FlareText,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(pkg, color = FlareDim, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp))
        ConsoleSummaryRow("显示比例", ratioLabel)
        ConsoleSummaryRow("性能模式", if (selectedMode == GLOBAL_MODE) "跟随全局" else UperfStore.labelOf(selectedMode))
        ConsoleSummaryRow("退出恢复", UperfStore.labelOf(defaultMode))
        ConsoleSummaryRow("记录战报", if (record) "开启" else "关闭")
        if (fillHeight) {
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.height(16.dp))
        }
        TextButton(onClick = onRemove) {
            Text("从列表移除", color = FlareRed, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ConsoleSummaryRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FlareDim, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = FlareText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(FlareLine))
}

@Composable
private fun ConsoleSettings(
    ratio: String,
    selectedMode: String,
    clean: Boolean,
    record: Boolean,
    defaultMode: String,
    scrollable: Boolean,
    onRatio: (String) -> Unit,
    onMode: (String) -> Unit,
    onClean: (Boolean) -> Unit,
    onRecord: (Boolean) -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(24.dp))
            .padding(20.dp)
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        SectionTitle("显示比例")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RATIO_OPTIONS.forEach { opt ->
                SelectChip(opt.label, ratio == opt.label) { onRatio(opt.label) }
            }
        }
        Spacer(Modifier.height(18.dp))

        SectionTitle("性能模式")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip("跟随全局", selectedMode == GLOBAL_MODE) { onMode(GLOBAL_MODE) }
            UperfStore.modes.forEach { m ->
                SelectChip(m.label, selectedMode == m.value) { onMode(m.value) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (selectedMode == GLOBAL_MODE) "使用当前全局模式，不额外切换"
            else "启动时切到${UperfStore.labelOf(selectedMode)}，退出自动恢复到${UperfStore.labelOf(defaultMode)}",
            color = FlareDim,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(20.dp))

        SectionTitle("启动选项")
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("记录本局性能", color = FlareText, fontSize = 13.sp)
                Text("生成战报；仅影响这个游戏", color = FlareDim, fontSize = 11.sp)
            }
            Switch(checked = record, onCheckedChange = onRecord, colors = SwitchDefaults.colors(checkedTrackColor = FlareAccent))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(FlareLine))
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("启动前清理微信", color = FlareText, fontSize = 13.sp)
                Text("避免改分辨率后微信掉平板模式", color = FlareDim, fontSize = 11.sp)
            }
            Switch(checked = clean, onCheckedChange = onClean, colors = SwitchDefaults.colors(checkedTrackColor = FlareGreen))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = FlareDim, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.height(1.dp).weight(1f).background(FlareLine))
    }
    Spacer(Modifier.height(10.dp))
}
