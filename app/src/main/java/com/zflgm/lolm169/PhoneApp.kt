package com.zflgm.lolm169

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class PhoneTab(val label: String, val icon: ImageVector) {
    Scheduler("调度", Icons.Rounded.Tune),
    Games("游戏", Icons.Rounded.Apps),
    Reports("战报", Icons.Rounded.Insights)
}

@Composable
internal fun PhoneApp(
    apps: List<String>,
    appearance: String,
    onAppearanceChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onLaunch: (String) -> Unit
) {
    var tabName by rememberSaveable { mutableStateOf(PhoneTab.Scheduler.name) }
    val tab = PhoneTab.valueOf(tabName)
    val isDark = LocalFlarePalette.current.isDark

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(FlareBgTop, FlareBg)))
            .statusBarsPadding()
    ) {
        PhoneHeader(
            isDark = isDark,
            onToggleAppearance = { onAppearanceChange(if (isDark) "light" else "dark") }
        )
        Box(Modifier.weight(1f)) {
            Crossfade(targetState = tab, animationSpec = tween(220), label = "phone-tab") { current ->
                when (current) {
                    PhoneTab.Scheduler -> PhoneSchedulerPage()
                    PhoneTab.Games -> PhoneGamesPage(apps, onAdd, onRemove, onLaunch)
                    PhoneTab.Reports -> ReportsScreen(
                        onBack = { tabName = PhoneTab.Scheduler.name }
                    )
                }
            }
        }
        NavigationBar(
            containerColor = FlareCard,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding()
        ) {
            PhoneTab.entries.forEach { item ->
                NavigationBarItem(
                    selected = tab == item,
                    onClick = { tabName = item.name },
                    icon = { Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(21.dp)) },
                    label = { Text(item.label, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = FlareAccent,
                        selectedTextColor = FlareAccent,
                        indicatorColor = FlareAccent.copy(alpha = 0.14f),
                        unselectedIconColor = FlareDim,
                        unselectedTextColor = FlareDim
                    )
                )
            }
        }
    }
}

@Composable
private fun PhoneHeader(isDark: Boolean, onToggleAppearance: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Flare", color = FlareText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("性能调度器", color = FlareFaint, fontSize = 10.sp)
        }
        Text("v${BuildConfig.VERSION_NAME}", color = FlareFaint, fontSize = 10.sp)
        IconButton(onClick = onToggleAppearance, modifier = Modifier.size(38.dp)) {
            Icon(
                if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isDark) "切换到浅色" else "切换到深色",
                tint = FlareDim,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun PhoneSchedulerPage() {
    var snapshot by remember { mutableStateOf(SchedulerSnapshot("", false, false, "")) }
    var loading by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(refreshKey) {
        loading = true
        snapshot = withContext(Dispatchers.IO) { UperfStore.load() }
        loading = false
    }

    LaunchedEffect(applying) {
        val mode = applying ?: return@LaunchedEffect
        val ok = withContext(Dispatchers.IO) { UperfStore.applyGlobalMode(mode) }
        if (ok) snapshot = withContext(Dispatchers.IO) { UperfStore.load() }
        applying = null
        if (!ok) Toast.makeText(context, "切换失败，请检查 Uperf 与 root", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PhoneStatusCard(snapshot, loading)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("全局模式", color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (loading || applying != null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.6.dp,
                    color = FlareAccent
                )
                Spacer(Modifier.width(8.dp))
            }
            IconButton(
                onClick = { refreshKey++ },
                enabled = applying == null,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "刷新",
                    tint = FlareDim,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        UperfStore.modes.chunked(2).forEach { rowModes ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowModes.forEach { mode ->
                    PhoneModeCard(
                        mode = mode,
                        current = snapshot.mode,
                        enabled = applying == null && snapshot.available,
                        modifier = Modifier.weight(1f)
                    ) { applying = mode.value }
                }
                if (rowModes.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(
            "模式只通过作者提供的 /data/powercfg.sh 下发，不改写 Uperf 的按应用规则。",
            color = FlareDim,
            fontSize = 11.sp
        )
        Text(
            "游戏启动后由模块自带的 perapp 规则自动切到 performance，熄屏自动 powersave，这里只影响全局默认档。",
            color = FlareDim,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PhoneStatusCard(snapshot: SchedulerSnapshot, loading: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlareCard)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(FlareViolet.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Speed,
                contentDescription = null,
                tint = FlareViolet,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("Uperf Game Turbo", color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(
                when {
                    loading -> "正在读取状态…"
                    !snapshot.available -> "未检测到 Uperf 模块"
                    else -> "版本 ${snapshot.version.ifBlank { "未知" }} · 按应用规则接管"
                },
                color = FlareDim,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BreathingDot(if (snapshot.running) FlareGreen else FlareRed)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (snapshot.running) "运行中" else "未运行",
                    color = if (snapshot.running) FlareGreen else FlareRed,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "当前 ${phoneModeLabel(snapshot.mode)}",
                color = FlareText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BreathingDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "phone-dot")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1300, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "phone-dot-alpha"
    )
    Box(
        Modifier
            .size(7.dp)
            .background(color.copy(alpha = alpha), CircleShape)
    )
}

@Composable
private fun PhoneModeCard(
    mode: UperfMode,
    current: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val selected = current == mode.value
    val accent = phoneModeAccent(mode.value)
    val icon = phoneModeIcon(mode.value)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.12f) else FlareCard)
            .border(
                width = 1.dp,
                color = if (selected) accent else FlareLine,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.weight(1f))
            if (selected) {
                Text(
                    "当前",
                    color = accent,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(mode.label, color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(mode.desc, color = FlareDim, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PhoneGamesPage(
    apps: List<String>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onLaunch: (String) -> Unit
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("游戏", color = FlareText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("点击卡片启动，战报自动记录", color = FlareFaint, fontSize = 10.sp)
            }
            Button(
                onClick = onAdd,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FlareAccent,
                    contentColor = FlareOnAccent
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 12.dp,
                    vertical = 6.dp
                ),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加", fontSize = 12.sp)
            }
        }
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "还没有添加游戏\n点右上角「添加」选择要启动的应用",
                    color = FlareDim,
                    fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
            ) {
                items(apps, key = { it }) { pkg ->
                    PhoneGameRow(
                        pkg = pkg,
                        onClick = {
                            Toast.makeText(context, "正在启动…", Toast.LENGTH_SHORT).show()
                            onLaunch(pkg)
                        },
                        onRemove = { onRemove(pkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneGameRow(pkg: String, onClick: () -> Unit, onRemove: () -> Unit) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlareCard),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(start = 12.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(context.packageManager, pkg, 42.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    color = FlareText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(pkg, color = FlareFaint, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(40.dp)
        ) {
            Icon(
                Icons.Rounded.Delete,
                contentDescription = "移除",
                tint = FlareFaint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun phoneModeLabel(value: String): String = when (value) {
    "" -> "未知"
    "auto" -> "自动"
    else -> UperfStore.labelOf(value)
}

private fun phoneModeAccent(value: String): Color = when (value) {
    "powersave" -> Color(0xFF4DD0A1)
    "balance" -> Color(0xFF6FC3FF)
    "performance" -> Color(0xFF9B7BFF)
    "fast" -> Color(0xFFFFB74D)
    "crazy" -> Color(0xFFFF5C8A)
    else -> Color(0xFF7CC4FF)
}

private fun phoneModeIcon(value: String): ImageVector = when (value) {
    "powersave" -> Icons.Rounded.BatterySaver
    "balance" -> Icons.Rounded.Balance
    "performance" -> Icons.Rounded.Speed
    "fast" -> Icons.Rounded.Bolt
    "crazy" -> Icons.Rounded.LocalFireDepartment
    else -> Icons.Rounded.Speed
}
