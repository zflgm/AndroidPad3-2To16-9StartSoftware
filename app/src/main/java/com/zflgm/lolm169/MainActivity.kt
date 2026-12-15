package com.zflgm.lolm169

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val MODULE_ACTION = "/data/adb/modules/lolm_169_auto/action.sh"
private const val RECOVER_SCRIPT = "/data/adb/modules/lolm_169_auto/recover.sh"
private const val RATIO_KEY = "ratio_"
private const val LOCK_KEY = "lock_"
private const val CLEAN_MM_KEY = "cleanmm_"
private const val WECHAT_PKG = "com.tencent.mm"
private const val CLEAN_MM_CMD =
    "/system/bin/am force-stop --user 0 $WECHAT_PKG; " +
        "/system/bin/am force-stop --user 999 $WECHAT_PKG; " +
        "for id in \$(dumpsys activity recents | sed -n '/Recent tasks:/,\$p' | " +
        "grep -o 'Task{[^}]*$WECHAT_PKG[^}]*}' | grep -o '#[0-9]*' | tr -d '#'); do " +
        "/system/bin/am stack remove \$id >/dev/null 2>&1; done"

private data class RatioOption(val label: String, val arg: String)

// arg 为 wm size 的竖屏基准尺寸（宽x高），横屏时系统自动交换宽高
private val RATIO_OPTIONS = listOf(
    RatioOption("3:2 原生", "3:2"),
    RatioOption("16:9", "1715x3048"),
    RatioOption("20:9", "1372x3048"),
    RatioOption("21:9", "1300x3048"),
    RatioOption("22:9", "1247x3048")
)
private val DEFAULT_RATIO = RATIO_OPTIONS[3]

class MainActivity : ComponentActivity() {

    private val prefs by lazy { getSharedPreferences("launcher", MODE_PRIVATE) }
    private var apps by mutableStateOf<List<String>>(emptyList())
    private var isGrid by mutableStateOf(true)
    private var ratios by mutableStateOf<Map<String, String>>(emptyMap())
    private var locks by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var cleanMm by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var monitorEnabled by mutableStateOf(false)
    private var showReports by mutableStateOf(false)
    private var showScheduler by mutableStateOf(false)
    private var ratioPkg by mutableStateOf<String?>(null)
    private var ratioIsNew by mutableStateOf(false)

    private val pickApp = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val data = result.data
        val pkg = data?.component?.packageName
            ?: data?.getStringExtra("android.intent.extra.PACKAGE_NAME")
            ?: data?.getStringExtra("package")
        if (pkg.isNullOrBlank()) {
            toast("没有识别到应用")
            return@registerForActivityResult
        }
        if (apps.contains(pkg)) {
            toast("已经在列表里了")
            return@registerForActivityResult
        }
        apps = apps + pkg
        saveApps()
        ratioIsNew = true
        ratioPkg = pkg
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        apps = prefs.getString("apps", "")
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
        isGrid = prefs.getBoolean("grid", true)
        ratios = apps.associateWith { pkg ->
            prefs.getString(RATIO_KEY + pkg, DEFAULT_RATIO.label) ?: DEFAULT_RATIO.label
        }
        monitorEnabled = prefs.getBoolean("monitor", false)
        locks = apps.associateWith { pkg -> prefs.getBoolean(LOCK_KEY + pkg, false) }
        cleanMm = apps.associateWith { pkg -> prefs.getBoolean(CLEAN_MM_KEY + pkg, true) }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7CC4FF),
                    background = Color(0xFF070A12),
                    surface = Color(0xFF101725),
                    onPrimary = Color(0xFF04101F),
                    onBackground = Color(0xFFE8F0FB),
                    onSurface = Color(0xFFE8F0FB)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF070A12)) {
                    if (showScheduler) {
                        SchedulerScreen(onBack = { showScheduler = false })
                    } else if (showReports) {
                        ReportsScreen(onBack = { showReports = false })
                    } else {
                        LauncherScreen(
                            apps = apps,
                            isGrid = isGrid,
                            ratios = ratios,
                            monitorEnabled = monitorEnabled,
                            locks = locks,
                            onToggleMonitor = {
                                monitorEnabled = !monitorEnabled
                                prefs.edit().putBoolean("monitor", monitorEnabled).apply()
                                toast(if (monitorEnabled) "性能记录已开启" else "性能记录已关闭")
                            },
                            onToggleStyle = {
                                isGrid = !isGrid
                                prefs.edit().putBoolean("grid", isGrid).apply()
                            },
                            onAdd = {
                                pickApp.launch(
                                    Intent(Intent.ACTION_PICK_ACTIVITY).putExtra(
                                        Intent.EXTRA_INTENT,
                                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                                    )
                                )
                            },
                            onLongPress = { pkg ->
                                ratioIsNew = false
                                ratioPkg = pkg
                            },
                            onOpenReports = { showReports = true },
                            onOpenScheduler = { showScheduler = true },
                            onCleanWechat = ::cleanWechat,
                            onLaunch = ::launchPackage,
                            onRestore = ::restoreDisplay
                        )
                    }

                    val dialogPkg = ratioPkg
                    if (dialogPkg != null) {
                        RatioDialog(
                            appName = labelOf(this, dialogPkg),
                            currentLabel = ratioLabelFor(dialogPkg),
                            lockEnabled = locks[dialogPkg] == true,
                            onLockChange = { enabled ->
                                prefs.edit().putBoolean(LOCK_KEY + dialogPkg, enabled).apply()
                                locks = locks + (dialogPkg to enabled)
                            },
                            cleanWechat = cleanMm[dialogPkg] ?: true,
                            onCleanChange = { enabled ->
                                prefs.edit().putBoolean(CLEAN_MM_KEY + dialogPkg, enabled).apply()
                                cleanMm = cleanMm + (dialogPkg to enabled)
                            },
                            isNew = ratioIsNew,
                            onDismiss = {
                                if (ratioIsNew) {
                                    removeApp(dialogPkg)
                                    toast("已取消添加")
                                }
                                ratioPkg = null
                            },
                            onPick = { opt ->
                                saveRatio(dialogPkg, opt.label)
                                ratioPkg = null
                                toast("已设置 ${opt.label}")
                            },
                            onRemove = {
                                removeApp(dialogPkg)
                                ratioPkg = null
                                toast("已移除")
                            }
                        )
                    }
                }
            }
        }
    }

    private fun saveApps() {
        prefs.edit().putString("apps", apps.joinToString(",")).apply()
    }

    private fun ratioLabelFor(pkg: String): String = ratios[pkg] ?: DEFAULT_RATIO.label

    private fun saveRatio(pkg: String, label: String) {
        prefs.edit().putString(RATIO_KEY + pkg, label).apply()
        ratios = ratios + (pkg to label)
    }

    private fun ratioArgFor(pkg: String): String {
        val label = ratioLabelFor(pkg)
        return RATIO_OPTIONS.firstOrNull { it.label == label }?.arg ?: DEFAULT_RATIO.arg
    }

    private fun removeApp(pkg: String) {
        apps = apps - pkg
        saveApps()
        prefs.edit().remove(RATIO_KEY + pkg).apply()
        prefs.edit().remove(LOCK_KEY + pkg).apply()
        prefs.edit().remove(CLEAN_MM_KEY + pkg).apply()
        ratios = ratios - pkg
        locks = locks - pkg
        cleanMm = cleanMm - pkg
    }

    private fun launchPackage(pkg: String) {
        if (!pkg.matches(Regex("^[A-Za-z0-9_.]+$"))) {
            toast("包名不合法")
            return
        }
        val ratioArg = ratioArgFor(pkg)
        if (!ratioArg.matches(Regex("^([0-9]+x[0-9]+|3:2)$"))) {
            toast("比例参数异常")
            return
        }
        thread {
            val monitorArg = if (monitorEnabled) "1" else "0"
            val lockArg = if (locks[pkg] == true) "1" else "0"
            val cleanCmd = if (cleanMm[pkg] ?: true) "$CLEAN_MM_CMD; " else ""
            val ok = runRoot(cleanCmd + "sh $MODULE_ACTION $pkg $ratioArg $monitorArg $lockArg")
            runOnUiThread {
                toast(if (ok) "正在启动…" else "启动失败，请检查 KernelSU 模块和 root")
            }
        }
    }

    private fun cleanWechat() {
        thread {
            val ok = runRoot("$CLEAN_MM_CMD; :")
            runOnUiThread { toast(if (ok) "微信已清理" else "清理失败，请检查 root") }
        }
    }

    private fun restoreDisplay() {
        thread {
            val ok = runRoot("sh $RECOVER_SCRIPT")
            runOnUiThread { toast(if (ok) "已执行一键恢复" else "恢复失败，请检查 root") }
        }
    }

    private fun runRoot(command: String): Boolean {
        return try {
            // 输出丢弃，避免管道写满导致进程阻塞；加超时防止 su 卡住后台线程
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .redirectOutput(File("/dev/null"))
                .start()
            val finished = process.waitFor(25, TimeUnit.SECONDS)
            if (!finished) process.destroy()
            finished && process.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun toast(message: String) {
        runOnUiThread {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LauncherScreen(
    apps: List<String>,
    isGrid: Boolean,
    ratios: Map<String, String>,
    monitorEnabled: Boolean,
    locks: Map<String, Boolean>,
    onToggleMonitor: () -> Unit,
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onLongPress: (String) -> Unit,
    onOpenReports: () -> Unit,
    onOpenScheduler: () -> Unit,
    onCleanWechat: () -> Unit,
    onLaunch: (String) -> Unit,
    onRestore: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager

    Scaffold(
        containerColor = Color(0xFF070A12),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Flare",
                            style = TextStyle(
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFBFE2FF), Color(0xFF9B7BFF))
                                ),
                                fontSize = 18.sp
                            )
                        )
                        Text(
                            "点应用启动，退出自动恢复",
                            color = Color(0xFF8B97AC),
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    TopAction(
                        Icons.Rounded.CleaningServices,
                        "清微信",
                        onCleanWechat,
                        iconTint = Color(0xFF07C160),
                        labelTint = Color(0xFF07C160)
                    )
                    TopAction(Icons.Rounded.Insights, "战报", onOpenReports)
                    TopAction(
                        Icons.Rounded.Tune,
                        "调度",
                        onOpenScheduler,
                        iconTint = Color(0xFF9B7BFF),
                        labelTint = Color(0xFF9B7BFF)
                    )
                    TopAction(
                        Icons.Rounded.Speed,
                        if (monitorEnabled) "记录开" else "记录关",
                        onToggleMonitor,
                        iconTint = if (monitorEnabled) Color(0xFF7CC4FF) else Color(0xFF8B97AC),
                        labelTint = if (monitorEnabled) Color(0xFF7CC4FF) else Color(0xFF8B97AC)
                    )
                    TopAction(Icons.Rounded.Add, "添加", onAdd)
                    TopAction(
                        if (isGrid) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        if (isGrid) "列表" else "网格",
                        onToggleStyle
                    )
                    TopAction(Icons.Rounded.RestartAlt, "恢复", onRestore)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101725))
            )
        }
    ) { padding ->
        if (apps.isEmpty()) {
            EmptyState(
                modifier = Modifier.fillMaxSize().padding(padding),
                onAdd = onAdd
            )
        } else if (isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                gridItems(apps, key = { it }) { pkg ->
                    AppGridItem(
                        pm = pm,
                        pkg = pkg,
                        ratioLabel = ratios[pkg] ?: DEFAULT_RATIO.label,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                listItems(apps, key = { it }) { pkg ->
                    AppListItem(
                        pm = pm,
                        pkg = pkg,
                        ratioLabel = ratios[pkg] ?: DEFAULT_RATIO.label,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress
                    )
                    HorizontalDivider(color = Color(0xFF1D2739))
                }
            }
        }
    }
}

@Composable
private fun TopAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    iconTint: Color = Color(0xFFE8F0FB),
    labelTint: Color = Color(0xFF8B97AC)
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(label, color = labelTint, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun EmptyState(modifier: Modifier, onAdd: () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("还没有添加应用", color = Color(0xFFE8F0FB), fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "点右上角 +，把游戏或横屏应用加进来。\n添加时可以选择每个应用的显示比例，\n退出后自动恢复 3:2。",
            color = Color(0xFF8B97AC),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF7CC4FF),
                contentColor = Color(0xFF04101F)
            )
        ) {
            Text("添加应用")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
    pm: PackageManager,
    pkg: String,
    ratioLabel: String,
    onLaunch: (String) -> Unit,
    onLongPress: (String) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = { onLaunch(pkg) },
                onLongClick = { onLongPress(pkg) }
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(pm, pkg, 56.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            color = Color(0xFFE8F0FB),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        RatioBadge(ratioLabel, 56.dp) { onLongPress(pkg) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListItem(
    pm: PackageManager,
    pkg: String,
    ratioLabel: String,
    onLaunch: (String) -> Unit,
    onLongPress: (String) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onLaunch(pkg) },
                onLongClick = { onLongPress(pkg) }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(pm, pkg, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                color = Color(0xFFE8F0FB),
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RatioBadge(ratioLabel, 72.dp) { onLongPress(pkg) }
        }
        Text("启动", color = Color(0xFF8B97AC), fontSize = 12.sp)
    }
}

@Composable
private fun RatioBadge(label: String, width: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(top = 4.dp)
            .width(width)
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF16202F))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color(0xFF7CC4FF), fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun RatioDialog(
    appName: String,
    currentLabel: String,
    lockEnabled: Boolean,
    onLockChange: (Boolean) -> Unit,
    cleanWechat: Boolean,
    onCleanChange: (Boolean) -> Unit,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onPick: (RatioOption) -> Unit,
    onRemove: () -> Unit
) {
    var selected by remember(currentLabel) { mutableStateOf(currentLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF101725),
        titleContentColor = Color(0xFFE8F0FB),
        textContentColor = Color(0xFFE8F0FB),
        title = {
            Column {
                Text(if (isNew) "添加应用" else "应用设置", fontSize = 18.sp)
                Text(
                    appName,
                    color = Color(0xFF8B97AC),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column {
                RATIO_OPTIONS.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .selectable(
                                selected = opt.label == selected,
                                onClick = { selected = opt.label }
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = opt.label == selected,
                            onClick = { selected = opt.label }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(opt.label, fontSize = 14.sp)
                            Text(
                                if (opt.arg == "3:2") {
                                    "不修改分辨率，原生无黑边"
                                } else {
                                    "横屏 3048 × ${opt.arg.substringBefore('x')}"
                                },
                                color = Color(0xFF8B97AC),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                if (!isNew) {
                    HorizontalDivider(color = Color(0xFF1D2739), modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("锁最高频", fontSize = 14.sp)
                            Text(
                                "暂停 Uperf，三簇 performance，退出恢复",
                                color = Color(0xFF8B97AC),
                                fontSize = 11.sp
                            )
                        }
                        Switch(checked = lockEnabled, onCheckedChange = onLockChange)
                    }
                    HorizontalDivider(color = Color(0xFF1D2739), modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("启动前清理微信", fontSize = 14.sp)
                            Text(
                                "停止微信进程，避免改分辨率后掉平板模式",
                                color = Color(0xFF8B97AC),
                                fontSize = 11.sp
                            )
                        }
                        Switch(checked = cleanWechat, onCheckedChange = onCleanChange)
                    }
                    HorizontalDivider(color = Color(0xFF1D2739), modifier = Modifier.padding(vertical = 8.dp))
                    TextButton(onClick = onRemove) {
                        Text("移除应用", color = Color(0xFFFF6B6B))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val opt = RATIO_OPTIONS.firstOrNull { it.label == selected } ?: DEFAULT_RATIO
                onPick(opt)
            }) {
                Text("保存", color = Color(0xFF7CC4FF))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = Color(0xFF8B97AC))
            }
        }
    )
}

@Composable
internal fun AppIcon(pm: PackageManager, pkg: String, size: Dp) {
    val bitmap = remember(pkg, size) {
        runCatching {
            pm.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 4f)),
            contentScale = ContentScale.Fit
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 4f))
                .background(Color(0xFF1D2739))
        )
    }
}

internal fun labelOf(context: Context, pkg: String): String {
    return runCatching {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.ENGLISH)
        val enPm = context.createConfigurationContext(config).packageManager
        enPm.getApplicationLabel(enPm.getApplicationInfo(pkg, 0)).toString()
    }.recoverCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)
}
