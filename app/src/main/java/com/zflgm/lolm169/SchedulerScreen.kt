package com.zflgm.lolm169

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val SchedulerBg = Color(0xFF070A12)
private val SchedulerCard = Color(0xFF101725)
private val SchedulerText = Color(0xFFE8F0FB)
private val SchedulerDim = Color(0xFF8B97AC)
private val SchedulerAccent = Color(0xFF7CC4FF)
private val SchedulerViolet = Color(0xFF9B7BFF)
private val SchedulerLine = Color(0xFF1D2739)
private val SchedulerSelected = Color(0xFF14263A)
private val SchedulerGreen = Color(0xFF4DD0A1)
private val SchedulerAmber = Color(0xFFFFB74D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(SchedulerSnapshot("", false, false, "")) }
    var loading by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf<String?>(null) }
    var restoring by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var pendingMode by remember { mutableStateOf<String?>(null) }
    var restoreRequest by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(refreshKey) {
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
            Toast.makeText(context, "已切换到${UperfStore.labelOf(mode)}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "切换失败：请确认 Uperf 与 root 正常", Toast.LENGTH_LONG).show()
        }
        applying = null
        pendingMode = null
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
            if (ok) "已恢复 Uperf 按应用规则" else "恢复失败：请确认备份存在",
            Toast.LENGTH_SHORT
        ).show()
    }

    Scaffold(
        containerColor = SchedulerBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("性能调度", color = SchedulerText, fontSize = 18.sp)
                        Text("Uperf 全局模式", color = SchedulerDim, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = SchedulerText)
                    }
                },
                actions = {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = SchedulerText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SchedulerCard)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusCard(snapshot, loading, applying)
            if (!snapshot.available && !loading) {
                MissingModuleCard()
            }
            Text(
                "调度模式",
                color = SchedulerDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            val modes = UperfStore.modes
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard(modes[0], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
                ModeCard(modes[1], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard(modes[2], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
                ModeCard(modes[3], snapshot, applying, restoring, Modifier.weight(1f)) { pendingMode = it }
            }
            ModeCard(modes[4], snapshot, applying, restoring, Modifier.fillMaxWidth()) { pendingMode = it }

            if (snapshot.perappBackedUp) {
                OutlinedButton(
                    onClick = { restoreRequest = true },
                    enabled = applying == null && !restoring,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SchedulerLine)
                ) {
                    Text(
                        if (restoring) "正在恢复…" else "恢复 Uperf 按应用规则",
                        color = SchedulerText,
                        fontSize = 13.sp
                    )
                }
            }
            Text(
                "Flare 接管后会写入「- powersave + * 当前模式」，原规则已备份，可随时恢复。",
                color = SchedulerDim,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StatusCard(s: SchedulerSnapshot, loading: Boolean, applying: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SchedulerCard)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Uperf Game Turbo", color = SchedulerText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    loading -> "读取中"
                    s.available -> "v${s.version.ifBlank { "?" }}"
                    else -> "未检测到"
                },
                color = SchedulerDim,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (s.running) SchedulerGreen else SchedulerAmber)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    !s.available -> "模块未安装"
                    s.running -> "守护进程运行中"
                    else -> "守护进程已暂停（可能被锁频）"
                },
                color = SchedulerDim,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                s.perappManaged -> "已接管按应用规则，五档全局生效"
                s.perappBackedUp -> "Uperf 按应用规则生效中（原规则已备份）"
                else -> "Uperf 默认按应用规则"
            },
            color = if (s.perappManaged) SchedulerGreen else SchedulerDim,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(12.dp))
        Text("当前模式", color = SchedulerDim, fontSize = 11.sp)
        Text(
            when {
                applying != null -> "切换到${UperfStore.labelOf(applying)}…"
                s.mode.isBlank() -> "未知"
                else -> UperfStore.labelOf(s.mode)
            },
            color = SchedulerAccent,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MissingModuleCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF2A2114))
            .padding(14.dp)
    ) {
        Text("未检测到 Uperf Game Turbo", color = SchedulerAmber, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "请先在 KernelSU 安装并启用 Uperf 模块，再回到这里刷新。",
            color = SchedulerDim,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ModeCard(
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
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) SchedulerSelected else SchedulerCard)
            .border(
                BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) SchedulerAccent else SchedulerLine),
                RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled) { onSelect(mode.value) }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                mode.label,
                color = if (selected) SchedulerAccent else SchedulerText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            when {
                applying == mode.value -> CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = SchedulerAccent,
                    strokeWidth = 2.dp
                )
                selected -> Text("当前", color = SchedulerAccent, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(mode.desc, color = SchedulerDim, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(mode.value, color = if (selected) SchedulerViolet else Color(0xFF55607A), fontSize = 10.sp)
    }
}
