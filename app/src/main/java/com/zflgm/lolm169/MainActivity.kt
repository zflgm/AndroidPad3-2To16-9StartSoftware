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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlin.concurrent.thread

private const val MODULE_ACTION = "/data/adb/modules/lolm_169_auto/action.sh"

class MainActivity : ComponentActivity() {

    private val prefs by lazy { getSharedPreferences("launcher", MODE_PRIVATE) }
    private var apps by mutableStateOf<List<String>>(emptyList())
    private var isGrid by mutableStateOf(true)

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
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        apps = prefs.getString("apps", "")
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
        isGrid = prefs.getBoolean("grid", true)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF5B9DFF),
                    background = Color(0xFF0E1116),
                    surface = Color(0xFF161A21),
                    onPrimary = Color(0xFF07101F),
                    onBackground = Color(0xFFE9EEF7),
                    onSurface = Color(0xFFE9EEF7)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E1116)) {
                    LauncherScreen(
                        apps = apps,
                        isGrid = isGrid,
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
                        onRemove = { pkg ->
                            apps = apps - pkg
                            saveApps()
                            toast("已移除")
                        },
                        onLaunch = ::launchPackage,
                        onRestore = ::restoreDisplay
                    )
                }
            }
        }
    }

    private fun saveApps() {
        prefs.edit().putString("apps", apps.joinToString(",")).apply()
    }

    private fun launchPackage(pkg: String) {
        if (!pkg.matches(Regex("^[A-Za-z0-9_.]+$"))) {
            toast("包名不合法")
            return
        }
        thread {
            val ok = runRoot("sh $MODULE_ACTION $pkg")
            runOnUiThread {
                toast(if (ok) "已请求启动：$pkg" else "启动失败，请检查 KernelSU 模块和 root")
            }
        }
    }

    private fun restoreDisplay() {
        thread {
            val ok = runRoot(
                "wm size reset; " +
                    "settings put system accelerometer_rotation 1; " +
                    "settings put system user_rotation 0"
            )
            runOnUiThread { toast(if (ok) "已恢复 3:2" else "恢复失败，请检查 root") }
        }
    }

    private fun runRoot(command: String): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            process.waitFor() == 0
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
    onToggleStyle: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onLaunch: (String) -> Unit,
    onRestore: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager

    Scaffold(
        containerColor = Color(0xFF0E1116),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("LoL 16:9", color = Color(0xFFE9EEF7), fontSize = 18.sp)
                        Text(
                            "点应用启动，退出自动恢复",
                            color = Color(0xFF8B93A3),
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = "添加应用", tint = Color(0xFFE9EEF7))
                    }
                    IconButton(onClick = onToggleStyle) {
                        Icon(
                            if (isGrid) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = if (isGrid) "切换列表" else "切换网格",
                            tint = Color(0xFFE9EEF7)
                        )
                    }
                    IconButton(onClick = onRestore) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "恢复 3:2", tint = Color(0xFFE9EEF7))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF161A21))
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
                        onLaunch = onLaunch,
                        onRemove = onRemove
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
                        onLaunch = onLaunch,
                        onRemove = onRemove
                    )
                    HorizontalDivider(color = Color(0xFF232936))
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier, onAdd: () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("还没有添加应用", color = Color(0xFFE9EEF7), fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "点右上角 +，把游戏或横屏应用加进来。\n竖屏应用不建议加，会被强制横屏。",
            color = Color(0xFF8B93A3),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF5B9DFF),
                contentColor = Color(0xFF07101F)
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
    onLaunch: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = { onLaunch(pkg) },
                onLongClick = { onRemove(pkg) }
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(pm, pkg, 56.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            color = Color(0xFFE9EEF7),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListItem(
    pm: PackageManager,
    pkg: String,
    onLaunch: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    val label = remember(pkg) { labelOf(context, pkg) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onLaunch(pkg) },
                onLongClick = { onRemove(pkg) }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(pm, pkg, 44.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            color = Color(0xFFE9EEF7),
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text("启动", color = Color(0xFF8B93A3), fontSize = 12.sp)
    }
}

@Composable
private fun AppIcon(pm: PackageManager, pkg: String, size: Dp) {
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
                .background(Color(0xFF232936))
        )
    }
}

private fun labelOf(context: Context, pkg: String): String {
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
