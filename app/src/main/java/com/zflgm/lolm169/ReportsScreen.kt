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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private val BgColor: Color @Composable get() = FlareBg
private val CardColor: Color @Composable get() = FlareCard
private val TextMain: Color @Composable get() = FlareText
private val TextDim: Color @Composable get() = FlareDim
private val Accent: Color @Composable get() = FlareAccent
private val GridColor: Color @Composable get() = FlareLine
private val Green: Color @Composable get() = FlareGreen
private val Orange: Color @Composable get() = FlareAmber
private val Red: Color @Composable get() = FlareRed
private val Muted: Color @Composable get() = FlareFaint

private data class ChartLine(
    val label: String,
    val color: Color,
    val points: List<Float>,
    val widthDp: Float = 2.5f,
    val dashed: Boolean = false
)

@Composable
fun ReportsScreen(onBack: () -> Unit) {
    var loadKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var summaries by remember { mutableStateOf<List<SessionSummary>?>(null) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<SessionDetail?>(null) }
    var detailFailed by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SessionSummary?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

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
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("性能战报", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text("每局结束后自动生成", color = TextDim, fontSize = 11.sp)
                }
                IconButton(onClick = { loadKey++ }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = TextMain)
                }
            }
            Spacer(Modifier.height(12.dp))
            val list = summaries
            when {
                list == null && loading -> LoadingBox(Modifier.fillMaxSize())
                list == null -> ErrorBox(Modifier.fillMaxSize(), "重试") { loadKey++ }
                list.isEmpty() -> EmptyReports(Modifier.fillMaxSize())
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { s ->
                        SessionCard(
                            s = s,
                            onClick = {
                                detail = null
                                detailFailed = false
                                detailId = s.id
                            },
                            onDelete = { pendingDelete = s }
                        )
                    }
                }
            }
        }
    } else {
        val titlePkg = detail?.summary?.pkg
            ?: summaries?.firstOrNull { it.id == currentId }?.pkg
        val titleText = remember(titlePkg) {
            titlePkg?.let { labelOf(context, it) } ?: "战报详情"
        }
        val currentSummary = summaries?.firstOrNull { it.id == currentId }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { detailId = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回列表", tint = TextMain)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        titleText,
                        color = TextMain,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("性能战报", color = TextDim, fontSize = 11.sp)
                }
                IconButton(
                    onClick = { currentSummary?.let { pendingDelete = it } },
                    enabled = !deleting && currentSummary != null
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "删除战报", tint = Red)
                }
            }
            Spacer(Modifier.height(8.dp))
            val d = detail
            when {
                d != null -> DetailContent(d, Modifier.fillMaxSize())
                detailFailed -> ErrorBox(Modifier.fillMaxSize(), "返回列表") { detailId = null }
                else -> LoadingBox(Modifier.fillMaxSize())
            }
        }
    }

    val target = pendingDelete
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) pendingDelete = null },
            title = { Text("删除战报", color = TextMain, fontSize = 16.sp) },
            text = {
                Text(
                    "删除「${labelOf(context, target.pkg)}」这条战报？删除后无法恢复。",
                    color = TextDim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!deleting) {
                            deleting = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { ReportsStore.delete(target.id) }
                                deleting = false
                                pendingDelete = null
                                if (ok) {
                                    if (detailId == target.id) detailId = null
                                    loadKey++
                                }
                            }
                        }
                    }
                ) {
                    Text(if (deleting) "删除中…" else "删除", color = Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, enabled = !deleting) {
                    Text("取消", color = TextDim)
                }
            },
            containerColor = CardColor
        )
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
            "在游戏的启动控制台打开「记录本局性能」，\n启动游戏玩一局，退出后这里就会生成战报。",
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
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = FlareOnAccent)
        ) {
            Text(buttonText)
        }
    }
}

@Composable
private fun SessionCard(s: SessionSummary, onClick: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val appLabel = remember(s.pkg) { labelOf(context, s.pkg) }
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
                    appLabel,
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
            val score = remember(s.id) { scoreOf(s) }
            val scoreTint = when {
                score.total >= 90 -> Green
                score.total >= 80 -> Accent
                score.total >= 70 -> Orange
                else -> Red
            }
            Spacer(Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scoreTint.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    "${score.total}",
                    color = scoreTint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "删除",
                    tint = Muted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatMini("${s.avgFps}", "平均FPS", Accent, Modifier.weight(1f))
            StatMini("${s.low1Pct}", "1% Low", Orange, Modifier.weight(1f))
            StatMini("${s.jankPct}%", "卡顿", if (s.jankPct > 0) Red else Green, Modifier.weight(1f))
            StatMini("${s.avgTempC.roundToInt()}°", "平均温度", Red, Modifier.weight(1f))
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
private fun ScoreCard(score: SessionScore, baseline: Int) {
    val color = when {
        score.total >= 90 -> Green
        score.total >= 80 -> Accent
        score.total >= 70 -> Orange
        else -> Red
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardColor)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(92.dp)
        ) {
            Text("${score.total}", color = color, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("综合评分", color = TextDim, fontSize = 10.sp)
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
                Text(score.grade, color = color, fontSize = 10.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text("基准 $baseline 帧", color = Muted, fontSize = 9.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreBar("流畅度", score.smooth, Accent)
            ScoreBar("稳定性", score.stable, Green)
            ScoreBar("卡顿控制", score.jank, Orange)
            ScoreBar("温控", score.thermal, Red)
        }
    }
}

@Composable
private fun ScoreBar(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextDim, fontSize = 11.sp, modifier = Modifier.width(52.dp))
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(GridColor)
        ) {
            Box(
                Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text("$value", color = TextMain, fontSize = 11.sp, modifier = Modifier.width(22.dp))
    }
}

@Composable
private fun DetailContent(d: SessionDetail, modifier: Modifier) {
    val context = LocalContext.current
    val base = d.summary
    val auto = remember(base.spanSec) { ReportsStore.autoWindow(base.spanSec) }
    var range by remember(base.id) {
        mutableStateOf(auto.first.toFloat()..auto.second.toFloat())
    }
    val manual = range.start.roundToInt() != auto.first || range.endInclusive.roundToInt() != auto.second
    val s = remember(base.id, range) {
        if (!manual) base
        else ReportsStore.summarizeWindow(d, range.start.roundToInt(), range.endInclusive.roundToInt())
    }
    val appLabel = remember(s.pkg) { labelOf(context, s.pkg) }
    val maxFps = (d.fps.maxOrNull() ?: 0f).roundToInt()
    val maxC7 = d.c7MaxGhz.maxOrNull() ?: 0f
    val maxGpu = (d.gpuBusy.maxOrNull() ?: 0f).roundToInt()
    val maxTemp = d.tempC.maxOrNull() ?: 0f
    val span = s.spanSec.toFloat().coerceAtLeast(1f)
    val winStart = s.winStartSec.toFloat()
    val winEnd = s.winEndSec.toFloat()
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
                        appLabel,
                        color = TextMain,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("${s.timeText} · ${s.durationText} · ${s.sampleCount} 个采样点", color = TextDim, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(windowText(s, manual), color = TextDim, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (s.monitor) Tag("监控", Accent)
                    if (s.lock) Tag("锁频", Orange)
                }
            }
        }
        item { ScoreCard(scoreOf(s), targetFpsOf(s)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("${s.avgFps}", "平均 FPS", Accent, Modifier.weight(1f))
                    StatCell("${s.low1Pct}", "1% Low", Orange, Modifier.weight(1f))
                    StatCell("${s.minFps}", "最低 2s", Muted, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("${s.jankPct}%", "卡顿占比", if (s.jankPct > 0) Red else Green, Modifier.weight(1f))
                    StatCell("${s.c7FullPct}%", "CPU7 满频", Green, Modifier.weight(1f))
                    StatCell(String.format(Locale.US, "%.1f°C", s.avgTempC), "平均温度", Red, Modifier.weight(1f))
                }
            }
        }
        item {
            ChartCard(
                title = "帧率",
                subtitle = "全程峰值 $maxFps FPS",
                lines = listOf(ChartLine("FPS", Accent, d.fps)),
                elapsed = d.elapsedSec,
                spanSec = span,
                windowStart = winStart,
                windowEnd = winEnd,
                footer = {
                    FpsRangeFooter(
                        spanSec = base.spanSec,
                        auto = auto,
                        range = range,
                        manual = manual,
                        onRangeChange = { r ->
                            val spanF = base.spanSec.toFloat().coerceAtLeast(1f)
                            val start = r.start.coerceIn(0f, (spanF - 10f).coerceAtLeast(0f))
                            val end = r.endInclusive.coerceIn((start + 10f).coerceAtMost(spanF), spanF)
                            range = start..end
                        },
                        onAuto = { range = auto.first.toFloat()..auto.second.toFloat() },
                        onFull = { range = 0f..base.spanSec.toFloat() }
                    )
                }
            )
        }
        item {
            ChartCard(
                title = "CPU7 频率",
                subtitle = if (maxC7 > 0f) String.format(Locale.US, "上限 %.2f GHz", maxC7) else "无数据",
                lines = listOf(
                    ChartLine("上限", Muted, d.c7MaxGhz, widthDp = 4.5f, dashed = true),
                    ChartLine("实际", Orange, d.c7Ghz, widthDp = 3f)
                ),
                elapsed = d.elapsedSec,
                spanSec = span,
                windowStart = winStart,
                windowEnd = winEnd,
                yDecimals = 1
            )
        }
        item {
            ChartCard(
                title = "GPU 占用",
                subtitle = "全程峰值 $maxGpu%",
                lines = listOf(ChartLine("占用", Green, d.gpuBusy)),
                elapsed = d.elapsedSec,
                spanSec = span,
                windowStart = winStart,
                windowEnd = winEnd,
                fixedMax = 100f
            )
        }
        item {
            ChartCard(
                title = "温度",
                subtitle = String.format(
                    Locale.US,
                    "平均 %.1f°C · 稳态 %.1f°C · 峰值 %.1f°C",
                    s.avgTempC,
                    s.steadyTempC,
                    s.maxTempC
                ),
                lines = listOf(ChartLine("CPU/GPU/电池最高温", Red, d.tempC)),
                elapsed = d.elapsedSec,
                spanSec = span,
                windowStart = winStart,
                windowEnd = winEnd,
                yDecimals = 1
            )
        }
        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun FpsRangeFooter(
    spanSec: Int,
    auto: Pair<Int, Int>,
    range: ClosedFloatingPointRange<Float>,
    manual: Boolean,
    onRangeChange: (ClosedFloatingPointRange<Float>) -> Unit,
    onAuto: () -> Unit,
    onFull: () -> Unit
) {
    val spanF = spanSec.toFloat().coerceAtLeast(1f)
    val startSec = range.start.roundToInt().coerceIn(0, spanSec)
    val endSec = range.endInclusive.roundToInt().coerceIn(startSec, spanSec)
    val full = startSec <= 0 && endSec >= spanSec
    val label = when {
        !manual -> "自动 ${clockText(auto.first)}–${clockText(auto.second)}"
        full -> "全程"
        else -> "${clockText(startSec)}–${clockText(endSec)} · 有效 ${clockText(endSec - startSec)}"
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("统计区间", color = TextDim, fontSize = 11.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = if (manual) Accent else TextDim,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onAuto,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("自动", color = if (!manual) Accent else TextDim, fontSize = 11.sp)
            }
            TextButton(
                onClick = onFull,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("全程", color = if (full) Accent else TextDim, fontSize = 11.sp)
            }
        }
        RangeSlider(
            value = range,
            onValueChange = onRangeChange,
            valueRange = 0f..spanF,
            colors = SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent,
                inactiveTrackColor = GridColor
            )
        )
        Row(Modifier.fillMaxWidth()) {
            Text(clockText(0), color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
            Text(clockText(spanSec), color = Muted, fontSize = 9.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "拖动摇杆选择区间，评分、统计与图表阴影实时更新",
            color = Muted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    lines: List<ChartLine>,
    elapsed: List<Float>,
    spanSec: Float,
    windowStart: Float,
    windowEnd: Float,
    fixedMax: Float? = null,
    yDecimals: Int = 0,
    footer: (@Composable () -> Unit)? = null
) {
    val measurer = rememberTextMeasurer()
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
        val gridColor = GridColor
        val axisColor = TextDim
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val leftPad = 34.dp.toPx()
            val rightPad = 6.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 20.dp.toPx()
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val peak = lines.maxOfOrNull { line -> line.points.maxOrNull() ?: 0f } ?: 0f
            val top = fixedMax ?: (peak * 1.08f).coerceAtLeast(1f)
            val span = spanSec.coerceAtLeast(1f)
            fun xOf(sec: Float) = leftPad + (sec / span).coerceIn(0f, 1f) * plotW
            fun yOf(value: Float) = topPad + plotH - (value / top).coerceIn(0f, 1f) * plotH

            // 剔除段阴影
            val ws = xOf(windowStart)
            val we = xOf(windowEnd)
            val shade = Color.Black.copy(alpha = 0.32f)
            if (ws > leftPad + 1f) {
                drawRect(shade, Offset(leftPad, topPad), Size(ws - leftPad, plotH))
            }
            if (we < leftPad + plotW - 1f) {
                drawRect(shade, Offset(we, topPad), Size(leftPad + plotW - we, plotH))
            }

            repeat(4) { i ->
                val y = topPad + plotH * i / 3f
                drawLine(gridColor, Offset(leftPad, y), Offset(leftPad + plotW, y), strokeWidth = 1f)
            }

            // Y 轴刻度
            val labelStyle = TextStyle(color = axisColor, fontSize = 9.sp)
            listOf(
                formatAxis(top, yDecimals) to topPad,
                formatAxis(top / 2f, yDecimals) to (topPad + plotH / 2f),
                "0" to (topPad + plotH)
            ).forEach { (text, centerY) ->
                val layout = measurer.measure(text, labelStyle)
                drawText(layout, topLeft = Offset(0f, centerY - layout.size.height / 2f))
            }

            // X 轴时间刻度
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                val text = clockText((span * f).roundToInt())
                val layout = measurer.measure(text, labelStyle)
                val x = (xOf(span * f) - layout.size.width / 2f)
                    .coerceIn(0f, size.width - layout.size.width)
                drawText(layout, topLeft = Offset(x, topPad + plotH + 3.dp.toPx()))
            }

            // 有效段边界
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            listOf(ws, we).forEach { x ->
                if (x > leftPad + 1f && x < leftPad + plotW - 1f) {
                    drawLine(
                        axisColor,
                        Offset(x, topPad),
                        Offset(x, topPad + plotH),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }
            }

            lines.forEach { line ->
                val pts = line.points
                if (pts.size < 2) return@forEach
                val path = Path()
                pts.forEachIndexed { index, value ->
                    val sec = elapsed.getOrNull(index) ?: (span * index / (pts.size - 1).toFloat())
                    val x = xOf(sec)
                    val y = yOf(value)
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
        footer?.invoke()
    }
}

private fun clockText(sec: Int): String =
    String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)

private fun formatAxis(value: Float, decimals: Int): String =
    if (decimals <= 0) value.roundToInt().toString()
    else String.format(Locale.US, "%.${decimals}f", value)

private fun windowText(s: SessionSummary, manual: Boolean = false): String {
    val trimStart = s.winStartSec
    val trimEnd = (s.spanSec - s.winEndSec).coerceAtLeast(0)
    if (manual) {
        return "手动区间 ${clockText(s.winStartSec)}–${clockText(s.winEndSec)} · 有效 ${clockText(s.winEndSec - s.winStartSec)}"
    }
    return if (trimStart <= 0 && trimEnd <= 0) {
        "全程统计（未剔除起止段）"
    } else {
        "有效段 ${clockText(trimStart)}–${clockText(s.winEndSec)} · 已剔除前 ${clockText(trimStart)} / 后 ${clockText(trimEnd)}"
    }
}
