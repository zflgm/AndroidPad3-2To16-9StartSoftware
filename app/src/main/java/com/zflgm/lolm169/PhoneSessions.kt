package com.zflgm.lolm169

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * 手机端的会话采样：不依赖 Flare 的 KernelSU 模块，也不改任何系统设置。
 * 只把采样脚本写到 /data/local/tmp/flare_phone，然后按 Uperf 模块的方式启动游戏。
 */
object PhoneSessions {

    private const val ROOT_DIR = "/data/local/tmp/lolm_sessions"
    private const val SCRIPT_DIR = "/data/local/tmp/flare_phone"
    private const val SCRIPT_PATH = "$SCRIPT_DIR/phone_sampler.sh"

    /** 启动游戏并开始记录战报；返回是否成功下发命令 */
    fun launch(context: Context, pkg: String): Boolean {
        if (!pkg.matches(Regex("^[A-Za-z0-9_.]+$"))) return false
        val script = runCatching {
            context.assets.open("phone_sampler.sh").use { it.readBytes() }
        }.getOrNull() ?: return false

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = "$ROOT_DIR/${stamp}_$pkg"
        val start = System.currentTimeMillis() / 1000

        if (!runRoot("mkdir -p $SCRIPT_DIR $dir")) return false
        if (!writeRoot("cat > $SCRIPT_PATH && chmod 755 $SCRIPT_PATH", script)) return false
        val meta = "printf 'pkg=$pkg" + "\\n" + "start=$start" + "\\n" +
            "monitor=1" + "\\n" + "mode=global" + "\\n" + "' > $dir/meta.txt"
        if (!runRoot(meta)) return false

        // 先拉起采样器，再启动游戏：采样器会等游戏真正进入前台后才开始计时
        val command = "nohup sh $SCRIPT_PATH $dir $pkg >/dev/null 2>&1 & " +
            "monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1"
        return runRoot(command)
    }

    private fun writeRoot(command: String, data: ByteArray): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .redirectOutput(java.io.File("/dev/null"))
                .start()
            process.outputStream.use { it.write(data) }
            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) process.destroy()
            finished && process.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun runRoot(command: String): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .redirectOutput(java.io.File("/dev/null"))
                .start()
            val finished = process.waitFor(25, TimeUnit.SECONDS)
            if (!finished) process.destroy()
            finished && process.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }
}
