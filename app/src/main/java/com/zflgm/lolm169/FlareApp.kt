@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zflgm.lolm169

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class FlarePalette(
    val isDark: Boolean,
    val bg: Color,
    val bgTop: Color,
    val card: Color,
    val text: Color,
    val dim: Color,
    val faint: Color,
    val accent: Color,
    val onAccent: Color,
    val violet: Color,
    val line: Color,
    val green: Color,
    val greenSoft: Color,
    val amber: Color,
    val red: Color,
    val consoleTop: Color,
    val logoStart: Color
)

internal val DarkFlarePalette = FlarePalette(
    isDark = true,
    bg = Color(0xFF070A12),
    bgTop = Color(0xFF0B1120),
    card = Color(0xFF101725),
    text = Color(0xFFE8F0FB),
    dim = Color(0xFF8B97AC),
    faint = Color(0xFF55607A),
    accent = Color(0xFF7CC4FF),
    onAccent = Color(0xFF04101F),
    violet = Color(0xFF9B7BFF),
    line = Color(0xFF1D2739),
    green = Color(0xFF4DD0A1),
    greenSoft = Color(0xFF14261F),
    amber = Color(0xFFFFB74D),
    red = Color(0xFFFF6B6B),
    consoleTop = Color(0xFF0B1220),
    logoStart = Color(0xFFBFE2FF)
)

internal val LightFlarePalette = FlarePalette(
    isDark = false,
    bg = Color(0xFFF2F5FA),
    bgTop = Color(0xFFE6EDF8),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF111A26),
    dim = Color(0xFF5D6A7C),
    faint = Color(0xFF8A96A8),
    accent = Color(0xFF1F6FEB),
    onAccent = Color(0xFFFFFFFF),
    violet = Color(0xFF6C4CE0),
    line = Color(0xFFDCE3ED),
    green = Color(0xFF0E8A5F),
    greenSoft = Color(0xFFE3F4EC),
    amber = Color(0xFFB26A00),
    red = Color(0xFFC0392B),
    consoleTop = Color(0xFFEAF0F9),
    logoStart = Color(0xFF2F7FE8)
)

internal val LocalFlarePalette = staticCompositionLocalOf { DarkFlarePalette }

@Composable
internal fun FlareTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalFlarePalette provides if (dark) DarkFlarePalette else LightFlarePalette,
        content = content
    )
}

internal val FlareBg: Color
    @Composable get() = LocalFlarePalette.current.bg
internal val FlareBgTop: Color
    @Composable get() = LocalFlarePalette.current.bgTop
internal val FlareCard: Color
    @Composable get() = LocalFlarePalette.current.card
internal val FlareCardHi: Color
    @Composable get() = LocalFlarePalette.current.card
internal val FlareText: Color
    @Composable get() = LocalFlarePalette.current.text
internal val FlareDim: Color
    @Composable get() = LocalFlarePalette.current.dim
internal val FlareFaint: Color
    @Composable get() = LocalFlarePalette.current.faint
internal val FlareAccent: Color
    @Composable get() = LocalFlarePalette.current.accent
internal val FlareOnAccent: Color
    @Composable get() = LocalFlarePalette.current.onAccent
internal val FlareViolet: Color
    @Composable get() = LocalFlarePalette.current.violet
internal val FlareLine: Color
    @Composable get() = LocalFlarePalette.current.line
internal val FlareGreen: Color
    @Composable get() = LocalFlarePalette.current.green
internal val FlareGreenSoft: Color
    @Composable get() = LocalFlarePalette.current.greenSoft
internal val FlareAmber: Color
    @Composable get() = LocalFlarePalette.current.amber
internal val FlareRed: Color
    @Composable get() = LocalFlarePalette.current.red
internal val FlareConsoleTop: Color
    @Composable get() = LocalFlarePalette.current.consoleTop
internal val FlareLogoStart: Color
    @Composable get() = LocalFlarePalette.current.logoStart

/** 每个模式一套独立的强调色、光晕色、图标和渐变。 */
private data class ModeVisual(
    val accent: Color,
    val glow: Color,
    val icon: ImageVector,
    val gradient: List<Color>
)

@Composable
private fun modeVisual(value: String): ModeVisual {
    val dark = LocalFlarePalette.current.isDark
    return when (value) {
        "powersave" -> ModeVisual(
            accent = if (dark) Color(0xFF4DD0A1) else Color(0xFF0E8A5F),
            glow = Color(0xFF123A2C),
            icon = Icons.Rounded.BatterySaver,
            gradient = if (dark) listOf(Color(0xFF6FE7BE), Color(0xFF2E9E7A))
            else listOf(Color(0xFF34C795), Color(0xFF0E8A5F))
        )
        "balance" -> ModeVisual(
            accent = if (dark) Color(0xFF6FC3FF) else Color(0xFF1F6FEB),
            glow = Color(0xFF122A44),
            icon = Icons.Rounded.Balance,
            gradient = if (dark) listOf(Color(0xFF9BD8FF), Color(0xFF3A7BD5))
            else listOf(Color(0xFF5B9DF5), Color(0xFF1F6FEB))
        )
        "performance" -> ModeVisual(
            accent = if (dark) Color(0xFF9B7BFF) else Color(0xFF6C4CE0),
            glow = Color(0xFF231A44),
            icon = Icons.Rounded.Speed,
            gradient = if (dark) listOf(Color(0xFFC0A8FF), Color(0xFF7B5CFF))
            else listOf(Color(0xFF9A80F0), Color(0xFF6C4CE0))
        )
        "fast" -> ModeVisual(
            accent = if (dark) Color(0xFFFFB74D) else Color(0xFFB26A00),
            glow = Color(0xFF3F2A0C),
            icon = Icons.Rounded.Bolt,
            gradient = if (dark) listOf(Color(0xFFFFD08A), Color(0xFFFF9E3D))
            else listOf(Color(0xFFE09B3D), Color(0xFFB26A00))
        )
        "crazy" -> ModeVisual(
            accent = if (dark) Color(0xFFFF5C8A) else Color(0xFFC2185B),
            glow = Color(0xFF3F0F1F),
            icon = Icons.Rounded.LocalFireDepartment,
            gradient = if (dark) listOf(Color(0xFFFF8FB0), Color(0xFFFF3D6E))
            else listOf(Color(0xFFE85C8C), Color(0xFFC2185B))
        )
        else -> ModeVisual(
            accent = FlareAccent,
            glow = Color(0xFF10202F),
            icon = Icons.Rounded.Speed,
            gradient = listOf(FlareAccent, FlareViolet)
        )
    }
}

/** 带呼吸和扩散波纹的状态点。 */
@Composable
private fun PulseDot(color: Color, active: Boolean, size: androidx.compose.ui.unit.Dp = 8.dp) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )
    val breath by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    Box(Modifier.size(size * 2.7f), contentAlignment = Alignment.Center) {
        if (active) {
            val second = (progress + 0.5f) % 1f
            WaveDot(color, size, progress, 1f)
            WaveDot(color, size, second, 0.65f)
        }
        Box(
            Modifier
                .size(size)
                .graphicsLayer { alpha = if (active) breath else 1f }
                .background(color, CircleShape)
        )
    }
}

/** 单个扩散波纹：首尾 alpha 都是 0，循环时不会突跳。 */
@Composable
private fun WaveDot(color: Color, size: androidx.compose.ui.unit.Dp, progress: Float, strength: Float) {
    val scale = 1f + progress * 1.5f
    val alpha = when {
        progress < 0.18f -> progress / 0.18f * 0.30f
        else -> 0.30f * (1f - (progress - 0.18f) / 0.82f)
    } * strength
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(color, CircleShape)
    )
}

@Composable
private fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "press"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private enum class FlareSection(val label: String) {
    Scheduler("调度"),
    Games("游戏"),
    Reports("战报"),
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
    appearance: String,
    pendingRestore: PendingRestore?,
    refreshTick: Int,
    onToggleDefaultRecord: () -> Unit,
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onSaveApp: (String, String, String, Boolean, Boolean) -> Unit,
    onLaunch: (String, String, String, Boolean, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onDefaultModeChange: (String) -> Unit,
    onAppearanceChange: (String) -> Unit,
    onUndoRestore: (PendingRestore) -> Unit,
    onDismissRestore: () -> Unit,
    onCleanWechat: () -> Unit,
    onRestore: () -> Unit
) {
    var sectionName by rememberSaveable { mutableStateOf(FlareSection.Scheduler.name) }
    val section = FlareSection.valueOf(sectionName)
    var consolePkg by rememberSaveable { mutableStateOf<String?>(null) }
    var consoleRect by remember { mutableStateOf<Rect?>(null) }
    val isDark = LocalFlarePalette.current.isDark
    var schedulerAvailable by remember { mutableStateOf(UperfStore.isModuleAvailable()) }
    LaunchedEffect(refreshTick, section) {
        schedulerAvailable = withContext(Dispatchers.IO) { UperfStore.load().available }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(FlareBgTop, FlareBg)))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.radialGradient(
                        listOf(FlareViolet.copy(alpha = 0.10f), Color.Transparent)
                    )
                )
        )
        Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            FlareNavRail(
                section = section,
                isDark = isDark,
                onSelect = { sectionName = it.name },
                onToggleAppearance = {
                    onAppearanceChange(if (isDark) "light" else "dark")
                }
            )
            Box(Modifier.weight(1f).fillMaxHeight()) {
                AnimatedContent(
                    targetState = section,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInVertically { it / 40 }) togetherWith
                            fadeOut(tween(140))
                    },
                    label = "section"
                ) { current ->
                    when (current) {
                        FlareSection.Scheduler -> SchedulerPage(
                            defaultMode = defaultMode,
                            pendingRestore = pendingRestore,
                            refreshTick = refreshTick,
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
                            schedulerAvailable = schedulerAvailable,
                            onToggleStyle = onToggleStyle,
                            onAdd = onAdd,
                            onOpenConsole = { pkg, rect ->
                                consoleRect = rect
                                consolePkg = pkg
                            },
                            onUndoRestore = onUndoRestore,
                            onDismissRestore = onDismissRestore
                        )
                        FlareSection.Reports -> ReportsScreen(
                    onBack = { sectionName = FlareSection.Scheduler.name }
                )
                FlareSection.Settings -> SettingsPage(
                            defaultRecord = defaultRecord,
                            defaultMode = defaultMode,
                            appearance = appearance,
                            schedulerAvailable = schedulerAvailable,
                            onToggleDefaultRecord = onToggleDefaultRecord,
                            onDefaultModeChange = onDefaultModeChange,
                            onAppearanceChange = onAppearanceChange,
                            onCleanWechat = onCleanWechat,
                            onRestore = onRestore
                        )
                    }
                }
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
            schedulerAvailable = schedulerAvailable,
            originRect = consoleRect,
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
    isDark: Boolean,
    onSelect: (FlareSection) -> Unit,
    onToggleAppearance: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(FlareCard.copy(alpha = if (isDark) 0.74f else 0.86f))
            .padding(horizontal = 14.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Flare",
                    style = TextStyle(
                        brush = Brush.linearGradient(listOf(FlareLogoStart, FlareViolet)),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text("性能调度器", color = FlareDim, fontSize = 11.sp)
            }
            ThemeToggle(isDark = isDark, onToggle = onToggleAppearance)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .width(30.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.horizontalGradient(listOf(FlareAccent, FlareViolet)))
        )
        Spacer(Modifier.height(22.dp))
        NavItem(Icons.Rounded.Tune, "调度", section == FlareSection.Scheduler) {
            onSelect(FlareSection.Scheduler)
        }
        NavItem(Icons.Rounded.Apps, "游戏", section == FlareSection.Games) {
            onSelect(FlareSection.Games)
        }
        NavItem(Icons.Rounded.Insights, "战报", section == FlareSection.Reports) {
            onSelect(FlareSection.Reports)
        }
        NavItem(Icons.Rounded.Settings, "设置", section == FlareSection.Settings) {
            onSelect(FlareSection.Settings)
        }
        Spacer(Modifier.weight(1f))
        Text("Uperf Game Turbo", color = FlareDim, fontSize = 10.sp)
        Text("Flare 1.6.12", color = FlareFaint, fontSize = 10.sp)
    }
}

@Composable
private fun ThemeToggle(isDark: Boolean, onToggle: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressScale(interaction)
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onToggle
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isDark,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.5f)) togetherWith
                    fadeOut(tween(140))
            },
            label = "themeToggle"
        ) { dark ->
            Icon(
                imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (dark) "切换到浅色模式" else "切换到深色模式",
                tint = if (dark) FlareAmber else FlareViolet,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (selected) FlareAccent.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(220),
        label = "navBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) FlareAccent else FlareDim,
        animationSpec = tween(220),
        label = "navFg"
    )
    val barHeight by animateDpAsState(
        targetValue = if (selected) 18.dp else 6.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "navBar"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) FlareAccent else Color.Transparent)
        )
        Spacer(Modifier.width(9.dp))
        Icon(icon, contentDescription = label, tint = foreground, modifier = Modifier.size(21.dp))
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
    refreshTick: Int,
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

    LaunchedEffect(refreshKey, pendingRestore, refreshTick) {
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
        PageHeader(
            "调度",
            when {
                loading -> "读取 Uperf 状态…"
                !snapshot.available -> "仅分辨率模式（Uperf 模块已禁用）"
                else -> "全局性能模式与 Uperf 状态"
            }
        )
        AnimatedVisibility(
            visible = pendingRestore != null,
            enter = fadeIn(tween(220)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140))
        ) {
            pendingRestore?.let { PendingRestoreBanner(it, onUndoRestore, onDismissRestore) }
        }
        StatusCard(snapshot, loading, applying)
        if (!loading && !snapshot.available) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FlareCard)
                    .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("仅分辨率模式", color = FlareText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "检测到 Uperf 模块未安装或已在 KernelSU 中禁用，启动游戏时只修改分辨率与旋转，不会切换性能调度。",
                    color = FlareDim,
                    fontSize = 12.sp
                )
            }
        } else {
        Text("全局模式", color = FlareDim, fontSize = 12.sp)
        val modes = UperfStore.modes
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val spacing = 12.dp
            if (maxWidth >= 900.dp) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    modes.forEach { mode ->
                        FlareModeCard(
                            mode = mode,
                            snapshot = snapshot,
                            applying = applying,
                            restoring = restoring,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) { pendingMode = it }
                    }
                }
            } else {
                val cardWidth = (maxWidth - spacing) / 2f
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    modes.forEach { mode ->
                        FlareModeCard(
                            mode = mode,
                            snapshot = snapshot,
                            applying = applying,
                            restoring = restoring,
                            modifier = Modifier.width(cardWidth)
                        ) { pendingMode = it }
                    }
                }
            }
        }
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
        }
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
            .background(FlareGreenSoft)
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
    val onlyResolution = !loading && !s.available
    val visual = if (onlyResolution) modeVisual("balance") else modeVisual(if (applying != null) applying else s.mode)
    val statusColor = when {
        !s.available -> FlareDim
        s.running -> FlareGreen
        else -> FlareAmber
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(20.dp))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.radialGradient(
                        listOf(visual.accent.copy(alpha = 0.13f), Color.Transparent)
                    )
                )
        )
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(visual.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        visual.icon,
                        contentDescription = null,
                        tint = visual.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (onlyResolution) "仅分辨率模式" else "Uperf Game Turbo",
                    color = FlareText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    when {
                        loading -> "读取中"
                        s.available -> "v${s.version.ifBlank { "?" }}"
                        else -> "仅分辨率"
                    },
                    color = FlareDim,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot(color = statusColor, active = s.running)
                Spacer(Modifier.width(4.dp))
                Text(
                    when {
                        onlyResolution -> "Uperf 模块已禁用或未安装"
                        !s.available -> "读取中"
                        s.running -> "守护进程运行中"
                        else -> "守护进程已暂停"
                    },
                    color = FlareDim,
                    fontSize = 12.sp
                )
                Spacer(Modifier.weight(1f))
                if (!onlyResolution) {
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
            }
            Spacer(Modifier.height(16.dp))
            Text(if (onlyResolution) "当前状态" else "当前模式", color = FlareDim, fontSize = 11.sp)
            AnimatedContent(
                targetState = when {
                    onlyResolution -> "仅分辨率模式"
                    applying != null -> "切换到${UperfStore.labelOf(applying)}…"
                    s.mode.isBlank() -> "未知"
                    else -> UperfStore.labelOf(s.mode)
                },
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
                },
                label = "currentMode"
            ) { text ->
                Text(
                    text,
                    color = visual.accent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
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
    val visual = modeVisual(mode.value)
    val isDark = LocalFlarePalette.current.isDark
    val selected = snapshot.mode == mode.value
    val enabled = snapshot.available && applying == null && !restoring
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (selected) {
            if (isDark) visual.glow.copy(alpha = 0.62f) else visual.accent.copy(alpha = 0.10f)
        } else FlareCard,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "modeBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) visual.accent else FlareLine,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "modeBorder"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) visual.accent else FlareText,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "modeLabel"
    )
    val badgeAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(220),
        label = "badge"
    )
    Column(
        modifier = modifier
            .pressScale(interaction)
            .defaultMinSize(minHeight = 150.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled
            ) { onSelect(mode.value) }
            .padding(16.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        if (selected) visual.gradient else listOf(FlareLine, FlareLine)
                    )
                )
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                visual.icon,
                contentDescription = null,
                tint = if (selected) visual.accent else FlareDim,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                mode.label,
                color = labelColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            when {
                applying == mode.value -> CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = visual.accent,
                    strokeWidth = 2.dp
                )
                badgeAlpha > 0.01f -> Text(
                    "当前",
                    color = visual.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.graphicsLayer { alpha = badgeAlpha }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            mode.desc,
            color = FlareDim,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Text(
            mode.value,
            color = if (selected) visual.accent.copy(alpha = 0.75f) else FlareFaint,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun DefaultModeRow(defaultMode: String, onChange: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UperfStore.modes.forEach { mode ->
            SelectChip(
                label = mode.label,
                selected = defaultMode == mode.value,
                accent = modeVisual(mode.value).accent,
                onClick = { onChange(mode.value) }
            )
        }
    }
}

@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    accent: Color = FlareAccent,
    onClick: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.16f) else FlareCard,
        animationSpec = tween(220),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else FlareLine,
        animationSpec = tween(220),
        label = "chipBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accent else FlareDim,
        animationSpec = tween(220),
        label = "chipFg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, color = contentColor, fontSize = 13.sp)
    }
}

@Composable
private fun GamesPage(
    apps: List<String>,
    isGrid: Boolean,
    ratios: Map<String, String>,
    modes: Map<String, String>,
    pendingRestore: PendingRestore?,
    schedulerAvailable: Boolean,
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onOpenConsole: (String, Rect) -> Unit,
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
                    colors = ButtonDefaults.buttonColors(containerColor = FlareAccent, contentColor = FlareOnAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加", fontSize = 13.sp)
                }
            }
        }
        AnimatedVisibility(
            visible = pendingRestore != null,
            enter = fadeIn(tween(220)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(140))
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                pendingRestore?.let { PendingRestoreBanner(it, onUndoRestore, onDismissRestore) }
            }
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
                        schedulerAvailable = schedulerAvailable,
                        modifier = Modifier.animateItem(),
                        onClick = { origin -> onOpenConsole(pkg, origin) }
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
                        schedulerAvailable = schedulerAvailable,
                        modifier = Modifier.animateItem(),
                        onClick = { origin -> onOpenConsole(pkg, origin) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    pkg: String,
    ratioLabel: String,
    mode: String,
    schedulerAvailable: Boolean,
    modifier: Modifier = Modifier,
    onClick: (Rect) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    val pm = context.packageManager
    val interaction = remember { MutableInteractionSource() }
    val ripple = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val modeColor = if (mode == GLOBAL_MODE) FlareAccent else modeVisual(mode).accent
    var cardRect by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FlareCard)
            .border(BorderStroke(1.dp, FlareLine), RoundedCornerShape(20.dp))
            .onGloballyPositioned { coords ->
                cardRect = coords.boundsInWindow()
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    ripple.snapTo(0f)
                    ripple.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                }
                onClick(cardRect)
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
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
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = FlareOnAccent, modifier = Modifier.size(14.dp))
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
                MiniBadge(
                    if (!schedulerAvailable) "仅分辨率"
                    else if (mode == GLOBAL_MODE) "跟随全局"
                    else UperfStore.labelOf(mode),
                    FlareViolet
                )
            }
        }
        if (ripple.value < 1f) {
            Canvas(Modifier.matchParentSize()) {
                val p = ripple.value
                val maxRadius = size.maxDimension * 0.85f
                val radius = maxRadius * (0.18f + 0.82f * p)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f * (1f - p)),
                            modeColor.copy(alpha = 0.38f * (1f - p)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = modeColor.copy(alpha = 0.60f * (1f - p)),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun GameRow(
    pkg: String,
    ratioLabel: String,
    mode: String,
    schedulerAvailable: Boolean,
    modifier: Modifier = Modifier,
    onClick: (Rect) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    val pm = context.packageManager
    val interaction = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    var rowRect by remember { mutableStateOf(Rect.Zero) }
    Row(
        modifier = modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlareCard)
            .onGloballyPositioned { coords ->
                rowRect = coords.boundsInWindow()
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick(rowRect)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(pm, pkg, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = FlareText, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniBadge(ratioLabel, FlareAccent)
                MiniBadge(
                    if (!schedulerAvailable) "仅分辨率"
                    else if (mode == GLOBAL_MODE) "跟随全局"
                    else UperfStore.labelOf(mode),
                    FlareViolet
                )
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
    appearance: String,
    schedulerAvailable: Boolean,
    onToggleDefaultRecord: () -> Unit,
    onDefaultModeChange: (String) -> Unit,
    onAppearanceChange: (String) -> Unit,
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
                if (schedulerAvailable) {
                    Text("游戏退出后自动恢复到这个模式", color = FlareDim, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    DefaultModeRow(defaultMode, onDefaultModeChange)
                } else {
                    Text("仅分辨率模式（Uperf 模块已禁用），无需设置恢复模式", color = FlareDim, fontSize = 11.sp)
                }
            }
        }
        SettingsCard {
            Column(Modifier.padding(16.dp)) {
                Text("外观", color = FlareText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("深色、浅色，或跟随系统", color = FlareDim, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "dark" to "深色",
                        "light" to "浅色",
                        "system" to "跟随系统"
                    ).forEach { (value, label) ->
                        SelectChip(
                            label = label,
                            selected = appearance == value,
                            onClick = { onAppearanceChange(value) }
                        )
                    }
                }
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
                Text("Flare 性能调度器 1.6.12", color = FlareDim, fontSize = 12.sp)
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
    schedulerAvailable: Boolean,
    originRect: Rect?,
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
    val enter = remember { Animatable(0f) }
    val enterTop = remember { Animatable(0f) }
    val enterHero = remember { Animatable(0f) }
    val enterSettings = remember { Animatable(0f) }
    val enterButton = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { enter.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        launch {
            delay(60)
            enterTop.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        launch {
            delay(100)
            enterHero.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
        launch {
            delay(140)
            enterSettings.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            enterButton.animateTo(
                1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }
    val consoleAccent = if (mode == GLOBAL_MODE) FlareAccent else modeVisual(mode).accent
    val consoleBg = Brush.verticalGradient(
        listOf(
            lerpColor(consoleAccent, FlareBg, 0.90f),
            FlareBg,
            FlareBg
        )
    )
    val p = enter.value

    BackHandler { onDismiss(ratio, selectedMode, clean, recordEnabled) }

    Dialog(
        onDismissRequest = { onDismiss(ratio, selectedMode, clean, recordEnabled) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f * p))
                    .background(consoleAccent.copy(alpha = 0.14f * p))
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (p / 0.12f).coerceIn(0f, 1f) }
                    .background(consoleBg)
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (p / 0.18f).coerceIn(0f, 1f)
                        val s = 0.96f + 0.04f * enter.value
                        scaleX = s
                        scaleY = s
                        translationY = (1f - enter.value) * 24.dp.toPx()
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
            // 顶部操作栏：启动按钮固定在右上角，任何滚动都不会把它推走
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .graphicsLayer {
                        alpha = enterTop.value
                        translationY = (1f - enterTop.value) * -10.dp.toPx()
                    },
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
                    modifier = Modifier
                        .height(44.dp)
                        .graphicsLayer {
                            val s = 0.88f + 0.12f * enterButton.value
                            scaleX = s
                            scaleY = s
                            alpha = enterButton.value
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FlareAccent, contentColor = FlareOnAccent)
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
                            schedulerAvailable = schedulerAvailable,
                            record = recordEnabled,
                            fillHeight = false,
                            onRemove = onRemove,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = enterHero.value
                                    translationY = (1f - enterHero.value) * 18.dp.toPx()
                                }
                        )
                        ConsoleSettings(
                            ratio = ratio,
                            selectedMode = selectedMode,
                            clean = clean,
                            record = recordEnabled,
                            defaultMode = defaultMode,
                            schedulerAvailable = schedulerAvailable,
                            scrollable = false,
                            onRatio = { ratio = it },
                            onMode = { selectedMode = it },
                            onClean = { clean = it },
                            onRecord = { recordEnabled = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = enterSettings.value
                                    translationY = (1f - enterSettings.value) * 22.dp.toPx()
                                }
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
                            schedulerAvailable = schedulerAvailable,
                            record = recordEnabled,
                            fillHeight = true,
                            onRemove = onRemove,
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = enterHero.value
                                    translationY = (1f - enterHero.value) * 18.dp.toPx()
                                }
                        )
                        ConsoleSettings(
                            ratio = ratio,
                            selectedMode = selectedMode,
                            clean = clean,
                            record = recordEnabled,
                            defaultMode = defaultMode,
                            schedulerAvailable = schedulerAvailable,
                            scrollable = true,
                            onRatio = { ratio = it },
                            onMode = { selectedMode = it },
                            onClean = { clean = it },
                            onRecord = { recordEnabled = it },
                            modifier = Modifier
                                .weight(0.64f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = enterSettings.value
                                    translationY = (1f - enterSettings.value) * 22.dp.toPx()
                                }
                        )
                    }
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
    schedulerAvailable: Boolean,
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
                        Brush.radialGradient(
                            listOf(
                                FlareViolet.copy(alpha = if (LocalFlarePalette.current.isDark) 0.28f else 0.14f),
                                Color.Transparent
                            )
                        ),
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
        ConsoleSummaryRow(
            "性能模式",
            if (!schedulerAvailable) "仅分辨率模式"
            else if (selectedMode == GLOBAL_MODE) "跟随全局"
            else UperfStore.labelOf(selectedMode)
        )
        ConsoleSummaryRow("退出恢复", if (!schedulerAvailable) "仅分辨率模式" else UperfStore.labelOf(defaultMode))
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
    schedulerAvailable: Boolean,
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
        if (schedulerAvailable) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("跟随全局", selectedMode == GLOBAL_MODE) { onMode(GLOBAL_MODE) }
                UperfStore.modes.forEach { m ->
                    SelectChip(
                        label = m.label,
                        selected = selectedMode == m.value,
                        accent = modeVisual(m.value).accent,
                        onClick = { onMode(m.value) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (selectedMode == GLOBAL_MODE) "使用当前全局模式，不额外切换"
                else "启动时切到${UperfStore.labelOf(selectedMode)}，退出自动恢复到${UperfStore.labelOf(defaultMode)}",
                color = FlareDim,
                fontSize = 11.sp
            )
        } else {
            Text(
                "仅分辨率模式：Uperf 模块已禁用，启动和退出时不会切换性能调度",
                color = FlareDim,
                fontSize = 11.sp
            )
        }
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
