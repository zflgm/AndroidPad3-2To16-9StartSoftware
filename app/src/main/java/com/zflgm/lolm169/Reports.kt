package com.zflgm.lolm169

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val SESSIONS_DIR = "/data/local/tmp/lolm_sessions"
private const val MAX_SESSIONS = 30

data class SessionSummary(
    val id: String,
    val pkg: String,
    val startEpoch: Long,
    val durationSec: Int,
    val sampleCount: Int,
    val avgFps: Int,
    val low1Pct: Int,
    val minFps: Int,
    val jankPct: Int,
    val c7FullPct: Int,
    val maxTempC: Float,
    val avgTempC: Float,
    val steadyTempC: Float,
    val maxFps: Int,
    val spanSec: Int,
    val winStartSec: Int,
    val winEndSec: Int,
    val monitor: Boolean,
    val lock: Boolean
) {
    val timeText: String
        get() = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(startEpoch * 1000L))

    val durationText: String
        get() = if (durationSec >= 60) "${durationSec / 60}分${durationSec % 60}秒" else "${durationSec}秒"
}

data class SessionDetail(
    val summary: SessionSummary,
    val elapsedSec: List<Float>,
    val fps: List<Float>,
    val c7Ghz: List<Float>,
    val c7MaxGhz: List<Float>,
    val gpuBusy: List<Float>,
    val tempC: List<Float>,
    val rows: List<SampleRow>
)

data class SampleRow(
    val elapsed: Float,
    val fps: Float,
    val framegap: Float,
    val c7: Float,
    val c7max: Float,
    val gpuBusy: Float,
    val tempMax: Float
)

object ReportsStore {

    private fun readRoot(command: String): String? {
        return try {
            val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            // su 卡在授权弹窗时读流会永久阻塞，用看门狗超时销毁进程
            val watchdog = Thread {
                try {
                    Thread.sleep(20_000L)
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

    /** 删除一条战报；返回是否成功 */
    fun delete(id: String): Boolean {
        if (!id.matches(Regex("^[A-Za-z0-9_.]+$"))) return false
        readRoot("rm -rf $SESSIONS_DIR/$id") ?: return false
        val check = readRoot("test -d $SESSIONS_DIR/$id && echo yes || echo no") ?: return false
        return check.trim() == "no"
    }

    /** null 表示 root 读取失败；空列表表示还没有任何会话 */
    fun loadSummaries(): List<SessionSummary>? {        val listing = readRoot("ls -1 $SESSIONS_DIR 2>/dev/null") ?: return null
        val ids = listing.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.matches(Regex("^[A-Za-z0-9_.]+$")) }
            .sortedDescending()
            .take(MAX_SESSIONS)
            .toList()
        return ids.mapNotNull { id -> loadSession(id)?.first }
    }

    fun loadDetail(id: String, windowStart: Int? = null, windowEnd: Int? = null): SessionDetail? {
        if (!id.matches(Regex("^[A-Za-z0-9_.]+$"))) return null
        val window = if (windowStart != null && windowEnd != null) windowStart to windowEnd else null
        val (summary, rows) = loadSession(id, window) ?: return null
        return SessionDetail(
            summary = summary,
            elapsedSec = rows.map { it.elapsed },
            fps = rows.map { it.fps },
            c7Ghz = rows.map { it.c7 / 1_000_000f },
            c7MaxGhz = rows.map { it.c7max / 1_000_000f },
            gpuBusy = rows.map { it.gpuBusy },
            tempC = rows.map { it.tempMax / 1000f },
            rows = rows
        )
    }

    private fun loadSession(id: String, window: Pair<Int, Int>? = null): Pair<SessionSummary, List<SampleRow>>? {
        val raw = readRoot(
            "cat $SESSIONS_DIR/$id/meta.txt 2>/dev/null; echo '###CUT###'; " +
                "cat $SESSIONS_DIR/$id/samples.csv 2>/dev/null"
        ) ?: return null
        val split = raw.split("###CUT###")
        if (split.size < 2) return null
        val metaText = split[0]
        val csv = split[1]
        if (metaText.isBlank()) return null

        val meta = metaText.lineSequence()
            .mapNotNull { line ->
                val i = line.indexOf('=')
                if (i <= 0) null else line.substring(0, i) to line.substring(i + 1).trim()
            }
            .toMap()
        val pkg = meta["pkg"] ?: id.substringAfterLast('_', id)
        val start = meta["start"]?.toLongOrNull() ?: parseIdStart(id) ?: 0L

        var end = 0L
        val rows = ArrayList<SampleRow>()
        var firstClock: Long? = null
        var lastClock: Long? = null
        var dayOffset = 0L
        var index = 0
        for (line in csv.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("time ")) continue
            if (trimmed.startsWith("END ")) {
                end = trimmed.removePrefix("END ").trim().toLongOrNull() ?: 0L
                continue
            }
            val t = trimmed.split(' ')
            // 列不完整说明采样行有空字段，跳过以免统计错位
            if (t.size < 17) continue
            val clock = parseClock(t[0])
            val elapsed = if (clock == null) {
                index * 2f
            } else {
                var adjusted = clock + dayOffset
                val prev = lastClock
                if (prev != null && adjusted < prev - 43200) {
                    dayOffset += 86400
                    adjusted += 86400
                }
                val first = firstClock ?: adjusted.also { firstClock = it }
                lastClock = adjusted
                (adjusted - first).toFloat()
            }
            index++
            rows.add(
                SampleRow(
                    elapsed = elapsed,
                    fps = t[1].toFloatOrNull() ?: 0f,
                    framegap = t[2].toFloatOrNull() ?: 0f,
                    c7 = t[5].toFloatOrNull() ?: 0f,
                    c7max = t[6].toFloatOrNull() ?: 0f,
                    gpuBusy = t[8].toFloatOrNull() ?: 0f,
                    tempMax = listOf(9, 10, 11, 12)
                        .mapNotNull { t.getOrNull(it)?.toFloatOrNull() }
                        .maxOrNull() ?: 0f
                )
            )
        }
        if (rows.isEmpty()) return null

        val span = rows.last().elapsed.takeIf { it > 0f } ?: (rows.size * 2f)
        val (autoStart, autoEnd) = effectiveWindow(span)
        var winStart = autoStart
        var winEnd = autoEnd
        if (window != null) {
            val limit = span.roundToInt()
            val ws = window.first.coerceIn(0, limit).toFloat()
            val we = window.second.coerceIn(0, limit).toFloat()
            // 区间太短（不足 5 秒）没有统计意义，退回自动区间
            if (we - ws >= 5f) {
                winStart = ws
                winEnd = we
            }
        }
        val duration = if (end > start) (end - start).toInt() else rows.size * 2
        val summary = buildSummary(
            id = id,
            pkg = pkg,
            startEpoch = start,
            durationSec = duration,
            rows = rows,
            monitor = meta["monitor"] == "1",
            lock = meta["lock"] == "1",
            winStart = winStart,
            winEnd = winEnd
        )
        return summary to rows
    }

    /** 用已经加载到内存的采样行，按任意区间重算统计；拖动滑杆时不再读 root */
    fun summarizeWindow(d: SessionDetail, startSec: Int, endSec: Int): SessionSummary {
        val span = d.summary.spanSec.coerceAtLeast(1)
        val ws = startSec.coerceIn(0, span)
        val we = endSec.coerceIn(ws, span)
        return buildSummary(
            id = d.summary.id,
            pkg = d.summary.pkg,
            startEpoch = d.summary.startEpoch,
            durationSec = d.summary.durationSec,
            rows = d.rows,
            monitor = d.summary.monitor,
            lock = d.summary.lock,
            winStart = ws.toFloat(),
            winEnd = we.toFloat()
        )
    }

    private fun buildSummary(
        id: String,
        pkg: String,
        startEpoch: Long,
        durationSec: Int,
        rows: List<SampleRow>,
        monitor: Boolean,
        lock: Boolean,
        winStart: Float,
        winEnd: Float
    ): SessionSummary {
        val span = rows.last().elapsed.takeIf { it > 0f } ?: (rows.size * 2f)
        var windowRows = rows.filter { it.elapsed >= winStart && it.elapsed <= winEnd }
        if (windowRows.isEmpty()) windowRows = rows

        val validFps = windowRows.filter { it.fps > 0f }
        val avgFps = if (validFps.isEmpty()) 0
        else validFps.sumOf { it.fps.toDouble() }.div(validFps.size).roundToInt()
        val fpsSorted = validFps.map { it.fps }.sorted()
        val lowCount = if (fpsSorted.isEmpty()) 0
        else ceil(fpsSorted.size * 0.01f).toInt().coerceAtLeast(1)
        val low1Pct = if (fpsSorted.isEmpty()) 0
        else fpsSorted.take(lowCount).average().roundToInt()
        val minFps = (fpsSorted.firstOrNull() ?: 0f).toInt()
        val jankPct = if (validFps.isEmpty()) 0
        else validFps.count { it.framegap > 50f } * 100 / validFps.size
        val c7Rows = windowRows.filter { it.c7max > 0f }
        val c7FullPct = if (c7Rows.isEmpty()) 0
        else c7Rows.count { it.c7 >= it.c7max - 1f } * 100 / c7Rows.size
        val maxTemp = windowRows.maxOfOrNull { it.tempMax } ?: 0f
        val tempRows = windowRows.filter { it.tempMax > 0f }
        val avgTemp = if (tempRows.isEmpty()) 0f
        else tempRows.map { it.tempMax }.average().toFloat()
        val steadyFrom = winStart + (winEnd - winStart) * 2f / 3f
        val steadyRows = tempRows.filter { it.elapsed >= steadyFrom }
        val steadyTemp = if (steadyRows.isEmpty()) avgTemp
        else steadyRows.map { it.tempMax }.average().toFloat()
        // 峰值取整局（含被剔除的头部），开局未发热时最容易摸到游戏帧率上限，用于推断目标帧档位
        val maxFps = (rows.maxOfOrNull { it.fps } ?: 0f).roundToInt()

        return SessionSummary(
            id = id,
            pkg = pkg,
            startEpoch = startEpoch,
            durationSec = durationSec,
            sampleCount = rows.size,
            avgFps = avgFps,
            low1Pct = low1Pct,
            minFps = minFps,
            jankPct = jankPct,
            c7FullPct = c7FullPct,
            maxTempC = maxTemp / 1000f,
            avgTempC = avgTemp / 1000f,
            steadyTempC = steadyTemp / 1000f,
            maxFps = maxFps,
            spanSec = span.roundToInt(),
            winStartSec = winStart.roundToInt(),
            winEndSec = winEnd.roundToInt(),
            monitor = monitor,
            lock = lock
        )
    }

    /** 自动有效段，供界面展示和“恢复自动”使用 */
    fun autoWindow(spanSec: Int): Pair<Int, Int> {
        val (start, end) = effectiveWindow(spanSec.toFloat().coerceAtLeast(1f))
        return start.roundToInt() to end.roundToInt()
    }

    /** 剔除开头 3 分钟、结尾 2 分钟；短局按比例收缩，至少保留 60 秒 */
    private fun effectiveWindow(span: Float): Pair<Float, Float> {
        if (span < 120f) return 0f to span
        val trimStart: Float
        val trimEnd: Float
        if (span >= 480f) {
            trimStart = 180f
            trimEnd = 120f
        } else {
            trimStart = span * 0.25f
            trimEnd = span * 0.15f
        }
        val start = trimStart.coerceAtMost((span - 60f).coerceAtLeast(0f))
        val end = (span - trimEnd).coerceAtLeast(start + 60f).coerceAtMost(span)
        return if (end - start < 60f) 0f to span else start to end
    }

    private fun parseClock(text: String): Long? {
        val parts = text.split(':')
        if (parts.size != 3) return null
        val h = parts[0].toLongOrNull() ?: return null
        val m = parts[1].toLongOrNull() ?: return null
        val s = parts[2].toLongOrNull() ?: return null
        return h * 3600 + m * 60 + s
    }

    private fun parseIdStart(id: String): Long? {
        return try {
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse(id.take(15))?.time?.div(1000L)
        } catch (_: Exception) {
            null
        }
    }
}

data class SessionScore(
    val total: Int,
    val smooth: Int,
    val stable: Int,
    val jank: Int,
    val thermal: Int
) {
    val grade: String
        get() = when {
            total >= 90 -> "优秀"
            total >= 80 -> "良好"
            total >= 70 -> "一般"
            total >= 60 -> "偏弱"
            else -> "较差"
        }
}

/**
 * 目标帧率：把整局峰值吸附到游戏常见的几档上限（60/90/120/144），
 * 这样游戏里开 90 帧就按 90 评，不会被 120 的标准拖着扣分。
 */
fun targetFpsOf(s: SessionSummary): Int = when {
    s.maxFps <= 63 -> 60
    s.maxFps <= 93 -> 90
    s.maxFps <= 126 -> 120
    else -> 144
}

/** 综合评分：流畅度 35%、稳定性 25%、卡顿 25%、温控 15% */
fun scoreOf(s: SessionSummary): SessionScore {
    val target = targetFpsOf(s).toFloat()
    val smooth = (s.avgFps / target * 100f).coerceIn(0f, 100f).roundToInt()
    val stable = if (s.avgFps <= 0) 0
    else (s.low1Pct.toFloat() / s.avgFps * 100f).coerceIn(0f, 100f).roundToInt()
    val jank = (100 - s.jankPct * 2).coerceIn(0, 100)
    val t = s.steadyTempC
    val thermal = when {
        t <= 0f -> 0
        t <= 70f -> 100
        t <= 80f -> (100f - (t - 70f)).roundToInt()
        t <= 90f -> (90f - (t - 80f) * 2f).roundToInt()
        t <= 100f -> (70f - (t - 90f) * 4f).roundToInt().coerceAtLeast(20)
        else -> 20
    }
    val total = (smooth * 0.35f + stable * 0.25f + jank * 0.25f + thermal * 0.15f).roundToInt()
    return SessionScore(total, smooth, stable, jank, thermal)
}
