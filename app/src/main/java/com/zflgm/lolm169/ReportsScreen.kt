package com.zflgm.lolm169

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private val BgColor = Color(0xFF0E1116)
private val CardColor = Color(0xFF161A21)
private val TextMain = Color(0xFFE9EEF7)
private val TextDim = Color(0xFF8B93A3)
private val Accent = Color(0xFF5B9DFF)
private val GridColor = Color(0xFF232936)
private val Green = Color(0xFF4DD0A1)
private val Orange = Color(0xFFFFB74D)
private val Red = Color(0xFFFF6B6B)
private val Muted = Color(0xFF55607A)

private data class ChartLine(
    val label: String,
    val color: Color,
    val points: List<Float>,
    val widthDp: Float = 2.5f,
    val dashed: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(onBack: () -> Unit) {
    var loadKey by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var summaries by remember { mutableStateOf<List<SessionSummary>?>(null) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<SessionDetail?>(null) }
    var detailFailed by remember { mutableStateOf(false) }

    LaunchedEffect(loadKey) {
        loading = true
        summaries = withContext(Dispatchers.IO) { ReportsStore.loadSummaries() }
        loading = false
    }

    LaunchedEffect(detailId) {
        val id = detailId
        if (id == null) {
            detail = null
            detailFailed = false
            return@LaunchedEffect
        }
        detail = withContext(Dispatchers.IO) { ReportsStore.loadDetail(id) }
        detailFailed = detail == null
    }

    BackHandler {
        if (detailId != null) detailId = null else onBack()
    }

    val currentId = detailId
    if (currentId == null) {
        Scaffold(
            containerColor = BgColor,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("性能战报", color = TextMain, fontSize = 18.sp)
                            Text("每局结束后自动生成", color = TextDim, fontSize = 11.sp)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = TextMain)
                        }
                    },
                    actions = {
                        IconButton(onClick = { loadKey++ }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = TextMain)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CardColor)
                )
            }
        ) { padding ->
            val list = summaries
            when {
                list == null && loading -> LoadingBox(Modifier.fillMaxSize().padding(padding))
                list == null -> ErrorBox(Modifier.fillMaxSize().padding(padding), "重试") { loadKey++ }
                list.isEmpty() -> EmptyReports(Modifier.fillMaxSize().padding(padding))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { s ->
                        SessionCard(s) {
                            detail = null
                            detailFailed = false
                            detailId = s.id
                        }
                    }
                }
            }
        }
    } else {
        val context = LocalContext.current
        val titlePkg = detail?.summary?.pkg
            ?: summaries?.firstOrNull { it.id == currentId }?.pkg
        Scaffold(
            containerColor = BgColor,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (titlePkg != null) labelOf(context, titlePkg) else "战报详情",
                                color = TextMain,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("性能战报", color = TextDim, fontSize = 11.sp)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { detailId = null }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "返回列表", tint = TextMain)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CardColor)
                )
            }
        ) { padding ->
            val d = detail
            when {
                d != null -> DetailContent(d, Modifier.fillMaxSize().padding(padding))
                detailFailed -> ErrorBox(Modifier.fillMaxSize().padding(padding), "返回列表") { detailId = null }
                else -> LoadingBox(Modifier.fillMaxSize().padding(padding))
            }
        }
    }
}

@Composable
private fun LoadingBox(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Accent)
    }
}

@Composable
private fun EmptyReports(modifier: Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("还没有性能记录", color = TextMain, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "打开首页顶栏的「性能记录」开关，\n启动游戏玩一局，退出后这里就会生成战报。",
            color = TextDim,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ErrorBox(modifier: Modifier, buttonText: String, onClick: () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("读取不到记录", color = TextMain, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text("需要 root 权限（KernelSU / Magisk）", color = TextDim, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF07101F))
        ) {
            Text(buttonText)
        }
    }
}

@Composable
private fun SessionCard(s: SessionSummary, onClick: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardColor)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(context.packageManager, s.pkg, 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    labelOf(context, s.pkg),
                    color = TextMain,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text("${s.timeText} · ${s.durationText}", color = TextDim, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (s.monitor) Tag("监控", Accent)
                if (s.lock) Tag("锁频", Orange)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatMini("${s.avgFps}", "平均FPS", Accent, Modifier.weight(1f))
            StatMini("${s.minFps}", "最低FPS", Orange, Modifier.weight(1f))
            StatMini("${s.jankPct}%", "卡顿", if (s.jankPct > 0) Red else Green, Modifier.weight(1f))
            StatMini("${s.maxTempC.roundToInt()}°", "峰值温度", Red, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 9.sp)
    }
}

@Composable
private fun StatMini(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = TextDim, fontSize = 10.sp)
    }
}

@Composable
private fun StatCell(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardColor)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextDim, fontSize = 10.sp)
    }
}

@Composable
private fun DetailContent(d: SessionDetail, modifier: Modifier) {
    val context = LocalContext.current
    val s = d.summary
    val maxFps = (d.fps.maxOrNull() ?: 0f).roundToInt()
    val maxC7 = d.c7MaxGhz.maxOrNull() ?: 0f
    val maxGpu = (d.gpuBusy.maxOrNull() ?: 0f).roundToInt()
    val maxTemp = d.tempC.maxOrNull() ?: 0f
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardColor)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(context.packageManager, s.pkg, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        labelOf(context, s.pkg),
                        color = TextMain,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("${s.timeText} · ${s.durationText} · ${s.sampleCount} 个采样点", color = TextDim, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (s.monitor) Tag("监控", Accent)
                    if (s.lock) Tag("锁频", Orange)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("${s.avgFps}", "平均 FPS", Accent, Modifier.weight(1f))
                    StatCell("${s.minFps}", "最低 FPS", Orange, Modifier.weight(1f))
                    StatCell("${s.jankPct}%", "卡顿占比", if (s.jankPct > 0) Red else Green, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("${s.c7FullPct}%", "CPU7 满频", Green, Modifier.weight(1f))
                    StatCell(String.format(Locale.US, "%.1f°C", s.maxTempC), "温度峰值", Red, Modifier.weight(1f))
                    StatCell("${s.sampleCount}", "采样点", TextMain, Modifier.weight(1f))
                }
            }
        }
        item {
            ChartCard(
                title = "帧率",
                subtitle = "峰值 $maxFps FPS",
                lines = listOf(ChartLine("FPS", Accent, d.fps))
            )
        }
        item {
            ChartCard(
                title = "CPU7 频率",
                subtitle = if (maxC7 > 0f) String.format(Locale.US, "上限 %.2f GHz", maxC7) else "无数据",
                lines = listOf(
                    ChartLine("上限", Muted, d.c7MaxGhz, widthDp = 4.5f, dashed = true),
                    ChartLine("实际", Orange, d.c7Ghz, widthDp = 3f)
                )
            )
        }
        item {
            ChartCard(
                title = "GPU 占用",
                subtitle = "峰值 $maxGpu%",
                lines = listOf(ChartLine("占用", Green, d.gpuBusy)),
                fixedMax = 100f
            )
        }
        item {
            ChartCard(
                title = "温度",
                subtitle = String.format(Locale.US, "峰值 %.1f°C", maxTemp),
                lines = listOf(ChartLine("CPU/GPU/电池最高温", Red, d.tempC))
            )
        }
        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    lines: List<ChartLine>,
    fixedMax: Float? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardColor)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                title,
                color = TextMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(subtitle, color = TextDim, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            val peak = lines.maxOfOrNull { line -> line.points.maxOrNull() ?: 0f } ?: 0f
            val top = fixedMax ?: (peak * 1.08f).coerceAtLeast(1f)
            repeat(4) { i ->
                val y = size.height * i / 3f
                drawLine(GridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            lines.forEach { line ->
                val pts = line.points
                if (pts.size < 2) return@forEach
                val path = Path()
                pts.forEachIndexed { index, value ->
                    val x = size.width * index / (pts.size - 1).toFloat()
                    val y = size.height - (value / top).coerceIn(0f, 1f) * size.height
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                val stroke = if (line.dashed) {
                    Stroke(
                        width = line.widthDp.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(8.dp.toPx(), 8.dp.toPx())
                        )
                    )
                } else {
                    Stroke(width = line.widthDp.dp.toPx(), cap = StrokeCap.Round)
                }
                drawPath(path, line.color, style = stroke)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            lines.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(line.color)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(line.label, color = TextDim, fontSize = 10.sp)
                }
            }
        }
    }
}
