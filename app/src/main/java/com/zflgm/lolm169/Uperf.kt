package com.zflgm.lolm169

import java.io.File
import java.util.concurrent.TimeUnit

data class UperfMode(
    val value: String,
    val label: String,
    val desc: String,
    val action: String = value
)

data class SchedulerSnapshot(
    val mode: String,
    val available: Boolean,
    val running: Boolean,
    val version: String,
    val perappExists: Boolean = false,
    val perappBackedUp: Boolean = false,
    val perappManaged: Boolean = false
)

data class PendingRestore(
    val gameMode: String,
    val restoredTo: String
)

/**
 * Uperf Game Turbo 的对外接口：
 * - 切换模式：sh /data/powercfg.sh <mode>
 * - 当前模式：/sdcard/Android/yc/uperf/cur_powermode.txt
 * Uperf 守护进程通过 inotify 监听该文件，写入后立即生效，并在重启后保持。
 *
 * Uperf 默认还有 perapp_powermode.txt（游戏固定 performance、'*' 默认 performance）。
 * Flare 切换模式时会先备份原文件，再改写为：
 *   - powersave
 *   * <当前模式>
 * 让五档全局模式真正生效；页面可一键恢复原规则。
 */
object UperfStore {

    @Volatile
    private var moduleAvailable = true

    fun isModuleAvailable(): Boolean = moduleAvailable

    private const val MODE_FILE = "/sdcard/Android/yc/uperf/cur_powermode.txt"
    private const val PERAPP_FILE = "/sdcard/Android/yc/uperf/perapp_powermode.txt"
    private const val PERAPP_BACKUP = "$PERAPP_FILE.flare-backup"
    private const val ENTRY_SCRIPT = "/data/powercfg.sh"
    private const val MODULE_PROP = "/data/adb/modules/uperf/module.prop"
    private const val DEFAULT_MODE_FILE = "/data/local/tmp/lolm_169_default_mode"
    private const val PENDING_FILE = "/data/local/tmp/lolm_169_pending_restore"
    private const val MANAGED_HEADER = "# Managed by Flare"

    val modes = listOf(
        UperfMode("powersave", "省电", "限制频率，优先续航"),
        UperfMode("balance", "均衡", "性能与功耗平衡"),
        UperfMode("performance", "性能", "提高响应，适合大多数游戏"),
        UperfMode("fast", "极速", "激进调度，帧率优先"),
        UperfMode("crazy", "疯狂", "彩蛋模式，频率拉满（发热/耗电明显）", action = "pedestal")
    )

    fun labelOf(value: String): String =
        modes.firstOrNull { it.value == value }?.label ?: value.ifBlank { "未知" }

    fun load(): SchedulerSnapshot {
        val raw = readRoot(
            "cat $MODE_FILE 2>/dev/null; echo '###A###'; " +
                "cat $MODULE_PROP 2>/dev/null; echo '###B###'; " +
                "pidof uperf 2>/dev/null; echo '###C###'; " +
                "test -f $PERAPP_FILE && echo yes; echo '###D###'; " +
                "test -f $PERAPP_BACKUP && echo yes; echo '###E###'; " +
                "head -n 1 $PERAPP_FILE 2>/dev/null; echo '###F###'; " +
                "test -f /data/adb/modules/uperf/disable && echo disabled; " +
                "test -f /data/adb/modules/uperf/remove && echo removed"
        ) ?: return SchedulerSnapshot("", false, false, "")

        val parts = raw.split("###A###", "###B###", "###C###", "###D###", "###E###", "###F###")
        val mode = parts.getOrNull(0)?.trim().orEmpty()
        val prop = parts.getOrNull(1).orEmpty()
        val pid = parts.getOrNull(2)?.trim().orEmpty()
        val version = prop.lineSequence()
            .firstOrNull { it.startsWith("version=") }
            ?.removePrefix("version=")
            ?.trim()
            .orEmpty()
        val flags = parts.getOrNull(6).orEmpty()
        val disabled = flags.contains("disabled") || flags.contains("removed")
        val available = prop.contains("id=uperf") && !disabled
        moduleAvailable = available
        return SchedulerSnapshot(
            mode = mode,
            available = available,
            running = available && pid.isNotEmpty(),
            version = version,
            perappExists = parts.getOrNull(3)?.trim() == "yes",
            perappBackedUp = parts.getOrNull(4)?.trim() == "yes",
            perappManaged = parts.getOrNull(5)?.trim() == MANAGED_HEADER
        )
    }

    fun setMode(mode: String): Boolean {
        val option = modes.firstOrNull { it.value == mode } ?: return false
        val state = load()
        if (!state.available) return false

        // 只在当前还是 Uperf 原规则时备份，避免把 Flare 托管文件覆盖进备份
        if (state.perappExists && !state.perappManaged) {
            if (!runRoot("cp -f $PERAPP_FILE $PERAPP_BACKUP")) return false
        }
        if (!writeManagedPerapp(option.value)) return false
        if (!runRoot("sh $ENTRY_SCRIPT ${option.action}")) return false
        Thread.sleep(250)
        return load().mode == option.value
    }

    /**
     * 手机端用：只调用 Uperf 作者的入口脚本切全局模式，
     * 不改写 perapp_powermode.txt，按应用规则完全交给模块自己管理。
     */
    fun applyGlobalMode(mode: String): Boolean {
        val option = modes.firstOrNull { it.value == mode } ?: return false
        if (!load().available) return false
        if (!runRoot("sh $ENTRY_SCRIPT ${option.action}")) return false
        Thread.sleep(250)
        return load().mode == option.value
    }

    fun restorePerapp(): Boolean {
        val state = load()
        if (!state.perappBackedUp) return false
        val mode = state.mode
        if (!runRoot("cp -f $PERAPP_BACKUP $PERAPP_FILE")) return false
        if (mode.isNotBlank()) runRoot("sh $ENTRY_SCRIPT $mode")
        Thread.sleep(250)
        return !load().perappManaged
    }

    fun saveDefaultMode(mode: String) {
        if (modes.none { it.value == mode }) return
        runRoot("echo $mode > $DEFAULT_MODE_FILE")
    }

    fun pendingRestore(): PendingRestore? {
        val raw = readRoot("cat $PENDING_FILE 2>/dev/null") ?: return null
        if (raw.isBlank()) return null
        val map = raw.lineSequence()
            .mapNotNull { line ->
                val i = line.indexOf('=')
                if (i <= 0) null else line.substring(0, i) to line.substring(i + 1).trim()
            }
            .toMap()
        val gameMode = map["game_mode"].orEmpty()
        val restoredTo = map["restored_to"].orEmpty()
        if (gameMode.isBlank() || restoredTo.isBlank()) return null
        return PendingRestore(gameMode, restoredTo)
    }

    fun clearPendingRestore() {
        runRoot("rm -f $PENDING_FILE")
    }

    private fun writeManagedPerapp(mode: String): Boolean {
        return runRoot(
            "echo '$MANAGED_HEADER' > $PERAPP_FILE; " +
                "echo '- powersave' >> $PERAPP_FILE; " +
                "echo '* $mode' >> $PERAPP_FILE"
        )
    }

    private fun readRoot(command: String): String? {
        return try {
            val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            val watchdog = Thread {
                try {
                    Thread.sleep(10_000L)
                    process.destroy()
                } catch (_: InterruptedException) {
                }
            }
            watchdog.isDaemon = true
            watchdog.start()
            val text = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            watchdog.interrupt()
            text
        } catch (_: Exception) {
            null
        }
    }

    private fun runRoot(command: String): Boolean {
        return try {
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
}
