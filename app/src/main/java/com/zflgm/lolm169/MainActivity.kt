package com.zflgm.lolm169

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val MODULE_ACTION = "/data/adb/modules/lolm_169_auto/action.sh"
private const val RECOVER_SCRIPT = "/data/adb/modules/lolm_169_auto/recover.sh"
private const val RATIO_KEY = "ratio_"
private const val MODE_KEY = "mode_"
private const val CLEAN_MM_KEY = "cleanmm_"
private const val RECORD_KEY = "record_"
private const val DEFAULT_MODE_KEY = "default_mode"
private const val APPEARANCE_KEY = "appearance"
private const val WECHAT_PKG = "com.tencent.mm"
private const val CLEAN_MM_CMD =
    "/system/bin/am force-stop --user 0 $WECHAT_PKG; " +
        "/system/bin/am force-stop --user 999 $WECHAT_PKG; " +
        "for id in \$(dumpsys activity recents | sed -n '/Recent tasks:/,\$p' | " +
        "grep -o 'Task{[^}]*$WECHAT_PKG[^}]*}' | grep -o '#[0-9]*' | tr -d '#'); do " +
        "/system/bin/am stack remove \$id >/dev/null 2>&1; done"

internal const val GLOBAL_MODE = "global"
internal const val DEFAULT_MODE = "performance"

internal data class RatioOption(val label: String, val arg: String)

// arg 为 wm size 的竖屏基准尺寸（宽x高），横屏时系统自动交换宽高
internal val RATIO_OPTIONS = listOf(
    RatioOption("3:2 原生", "3:2"),
    RatioOption("16:9", "1715x3048"),
    RatioOption("20:9", "1372x3048"),
    RatioOption("21:9", "1300x3048"),
    RatioOption("22:9", "1247x3048")
)
internal val DEFAULT_RATIO = RATIO_OPTIONS[3]

class MainActivity : ComponentActivity() {

    private val prefs by lazy { getSharedPreferences("launcher", MODE_PRIVATE) }
    private var apps by mutableStateOf<List<String>>(emptyList())
    private var isGrid by mutableStateOf(true)
    private var ratios by mutableStateOf<Map<String, String>>(emptyMap())
    private var modes by mutableStateOf<Map<String, String>>(emptyMap())
    private var cleanMm by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var records by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var defaultRecord by mutableStateOf(false)
    private var defaultMode by mutableStateOf(DEFAULT_MODE)
    private var appearance by mutableStateOf("dark")
    private var pendingRestore by mutableStateOf<PendingRestore?>(null)
    private var resumeTick by mutableStateOf(0)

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
        modes = modes + (pkg to GLOBAL_MODE)
        cleanMm = cleanMm + (pkg to true)
        records = records + (pkg to defaultRecord)
        saveApps()
        toast("已添加")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        apps = prefs.getString("apps", "")
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
        isGrid = prefs.getBoolean("grid", true)
        defaultRecord = prefs.getBoolean("monitor", false)
        defaultMode = prefs.getString(DEFAULT_MODE_KEY, DEFAULT_MODE) ?: DEFAULT_MODE
        appearance = prefs.getString(APPEARANCE_KEY, "dark") ?: "dark"
        ratios = apps.associateWith { pkg ->
            prefs.getString(RATIO_KEY + pkg, DEFAULT_RATIO.label) ?: DEFAULT_RATIO.label
        }
        modes = apps.associateWith { pkg ->
            prefs.getString(MODE_KEY + pkg, GLOBAL_MODE) ?: GLOBAL_MODE
        }
        cleanMm = apps.associateWith { pkg -> prefs.getBoolean(CLEAN_MM_KEY + pkg, true) }
        records = apps.associateWith { pkg -> prefs.getBoolean(RECORD_KEY + pkg, defaultRecord) }

        if (BuildConfig.PHONE) {
            setContent { PhoneRoot() }
            return
        }

        thread {
            UperfStore.saveDefaultMode(defaultMode)
            pendingRestore = UperfStore.pendingRestore()
        }

        setContent {
            val dark = when (appearance) {
                "light" -> false
                "system" -> isSystemInDarkTheme()
                else -> true
            }
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            FlareMaterialScheme(dark) {
                FlareTheme(dark) {
                FlareApp(
                    apps = apps,
                    isGrid = isGrid,
                    ratios = ratios,
                    modes = modes,
                    cleanMm = cleanMm,
                    records = records,
                    defaultRecord = defaultRecord,
                    defaultMode = defaultMode,
                    appearance = appearance,
                    pendingRestore = pendingRestore,
                    refreshTick = resumeTick,
                    onToggleDefaultRecord = {
                        defaultRecord = !defaultRecord
                        prefs.edit().putBoolean("monitor", defaultRecord).apply()
                        toast(if (defaultRecord) "新游戏默认记录已开启" else "新游戏默认记录已关闭")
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
                    onSaveApp = ::saveApp,
                    onLaunch = ::launchPackage,
                    onRemove = ::removeApp,
                    onDefaultModeChange = { mode ->
                        defaultMode = mode
                        prefs.edit().putString(DEFAULT_MODE_KEY, mode).apply()
                        thread { UperfStore.saveDefaultMode(mode) }
                    },
                    onAppearanceChange = { value ->
                        appearance = value
                        prefs.edit().putString(APPEARANCE_KEY, value).apply()
                    },
                    onUndoRestore = { pending ->
                        thread {
                            val ok = UperfStore.setMode(pending.gameMode)
                            UperfStore.clearPendingRestore()
                            runOnUiThread {
                                pendingRestore = null
                                toast(if (ok) "已切回${UperfStore.labelOf(pending.gameMode)}" else "切换失败")
                            }
                        }
                    },
                    onDismissRestore = {
                        thread {
                            UperfStore.clearPendingRestore()
                            runOnUiThread { pendingRestore = null }
                        }
                    },
                    onCleanWechat = ::cleanWechat,
                    onRestore = ::restoreDisplay
                )
                }
            }
        }
    }

    /** 手机端：只保留调度、游戏、战报 */
    @Composable
    private fun PhoneRoot() {
        val dark = when (appearance) {
            "light" -> false
            "system" -> isSystemInDarkTheme()
            else -> true
        }
        LaunchedEffect(dark) {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
        FlareMaterialScheme(dark) {
            FlareTheme(dark) {
                PhoneApp(
                    apps = apps,
                    appearance = appearance,
                    onAppearanceChange = { value ->
                        appearance = value
                        prefs.edit().putString(APPEARANCE_KEY, value).apply()
                    },
                    onAdd = {
                        pickApp.launch(
                            Intent(Intent.ACTION_PICK_ACTIVITY).putExtra(
                                Intent.EXTRA_INTENT,
                                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            )
                        )
                    },
                    onRemove = ::removeApp,
                    onLaunch = { pkg ->
                        thread {
                            val ok = PhoneSessions.launch(this, pkg)
                            if (!ok) toast("启动失败，请检查 root 权限")
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick += 1
        thread {
            UperfStore.load()
            pendingRestore = UperfStore.pendingRestore()
        }
    }

    private fun saveApps() {
        prefs.edit().putString("apps", apps.joinToString(",")).apply()
    }

    private fun ratioLabelFor(pkg: String): String = ratios[pkg] ?: DEFAULT_RATIO.label

    private fun ratioArgFor(label: String): String =
        RATIO_OPTIONS.firstOrNull { it.label == label }?.arg ?: DEFAULT_RATIO.arg

    private fun saveApp(pkg: String, ratioLabel: String, mode: String, clean: Boolean, record: Boolean) {
        prefs.edit()
            .putString(RATIO_KEY + pkg, ratioLabel)
            .putString(MODE_KEY + pkg, mode)
            .putBoolean(CLEAN_MM_KEY + pkg, clean)
            .putBoolean(RECORD_KEY + pkg, record)
            .apply()
        ratios = ratios + (pkg to ratioLabel)
        modes = modes + (pkg to mode)
        cleanMm = cleanMm + (pkg to clean)
        records = records + (pkg to record)
    }

    private fun removeApp(pkg: String) {
        apps = apps - pkg
        saveApps()
        prefs.edit()
            .remove(RATIO_KEY + pkg)
            .remove(MODE_KEY + pkg)
            .remove(CLEAN_MM_KEY + pkg)
            .remove(RECORD_KEY + pkg)
            .apply()
        ratios = ratios - pkg
        modes = modes - pkg
        cleanMm = cleanMm - pkg
        records = records - pkg
    }

    private fun launchPackage(pkg: String, ratioLabel: String, mode: String, clean: Boolean, record: Boolean) {
        if (!pkg.matches(Regex("^[A-Za-z0-9_.]+$"))) {
            toast("包名不合法")
            return
        }
        val ratioArg = ratioArgFor(ratioLabel)
        if (!ratioArg.matches(Regex("^([0-9]+x[0-9]+|3:2)$"))) {
            toast("比例参数异常")
            return
        }
        saveApp(pkg, ratioLabel, mode, clean, record)
        thread {
            val monitorArg = if (record) "1" else "0"
            val schedulerAvailable = UperfStore.load().available
            val modeArg = if (!schedulerAvailable || mode == GLOBAL_MODE) "-" else mode
            val cleanCmd = if (clean) "$CLEAN_MM_CMD; " else ""
            val ok = runRoot(cleanCmd + "sh $MODULE_ACTION $pkg $ratioArg $monitorArg $modeArg")
            runOnUiThread {
                pendingRestore = null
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

@Composable
private fun FlareMaterialScheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = DarkFlarePalette.accent,
                background = DarkFlarePalette.bg,
                surface = DarkFlarePalette.card,
                onPrimary = DarkFlarePalette.onAccent,
                onBackground = DarkFlarePalette.text,
                onSurface = DarkFlarePalette.text
            )
        } else {
            lightColorScheme(
                primary = LightFlarePalette.accent,
                background = LightFlarePalette.bg,
                surface = LightFlarePalette.card,
                onPrimary = LightFlarePalette.onAccent,
                onBackground = LightFlarePalette.text,
                onSurface = LightFlarePalette.text
            )
        },
        content = content
    )
}

@androidx.compose.runtime.Composable
internal fun AppIcon(pm: PackageManager, pkg: String, size: Dp) {
    val bitmap = androidx.compose.runtime.remember(pkg, size) {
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
                .background(FlareLine)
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
