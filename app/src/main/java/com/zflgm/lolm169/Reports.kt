package com.zflgm.lolm169

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val minFps: Int,
    val jankPct: Int,
    val c7FullPct: Int,
    val maxTempC: Float,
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
    val fps: List<Float>,
    val c7Ghz: List<Float>,
    val c7MaxGhz: List<Float>,
    val gpuBusy: List<Float>,
    val tempC: List<Float>
)

private data class Row(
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
            val text = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            text
        } catch (_: Exception) {
            null
        }
    }

    /** null 表示 root 读取失败；空列表表示还没有任何会话 */
    fun loadSummaries(): List<SessionSummary>? {
        val listing = readRoot("ls -1 $SESSIONS_DIR 2>/dev/null") ?: return null
        val ids = listing.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.matches(Regex("^[A-Za-z0-9_.]+$")) }
            .sortedDescending()
            .take(MAX_SESSIONS)
            .toList()
        return ids.mapNotNull { id -> loadSession(id)?.first }
    }

    fun loadDetail(id: String): SessionDetail? {
        if (!id.matches(Regex("^[A-Za-z0-9_.]+$"))) return null
        val (summary, rows) = loadSession(id) ?: return null
        return SessionDetail(
            summary = summary,
            fps = rows.map { it.fps },
            c7Ghz = rows.map { it.c7 / 1_000_000f },
            c7MaxGhz = rows.map { it.c7max / 1_000_000f },
            gpuBusy = rows.map { it.gpuBusy },
            tempC = rows.map { it.tempMax / 1000f }
        )
    }

    private fun loadSession(id: String): Pair<SessionSummary, List<Row>>? {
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
        val rows = ArrayList<Row>()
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
            rows.add(
                Row(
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

        val validFps = rows.filter { it.fps > 0f }
        val avgFps = if (validFps.isEmpty()) 0
        else validFps.sumOf { it.fps.toDouble() }.div(validFps.size).roundToInt()
        val minFps = (validFps.minOfOrNull { it.fps } ?: 0f).toInt()
        val jankPct = if (validFps.isEmpty()) 0
        else validFps.count { it.framegap > 50f } * 100 / validFps.size
        val c7Rows = rows.filter { it.c7max > 0f }
        val c7FullPct = if (c7Rows.isEmpty()) 0
        else c7Rows.count { it.c7 >= it.c7max - 1f } * 100 / c7Rows.size
        val maxTemp = rows.maxOfOrNull { it.tempMax } ?: 0f
        val duration = if (end > start) (end - start).toInt() else rows.size * 2

        val summary = SessionSummary(
            id = id,
            pkg = pkg,
            startEpoch = start,
            durationSec = duration,
            sampleCount = rows.size,
            avgFps = avgFps,
            minFps = minFps,
            jankPct = jankPct,
            c7FullPct = c7FullPct,
            maxTempC = maxTemp / 1000f,
            monitor = meta["monitor"] == "1",
            lock = meta["lock"] == "1"
        )
        return summary to rows
    }

    private fun parseIdStart(id: String): Long? {
        return try {
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse(id.take(15))?.time?.div(1000L)
        } catch (_: Exception) {
            null
        }
    }
}
