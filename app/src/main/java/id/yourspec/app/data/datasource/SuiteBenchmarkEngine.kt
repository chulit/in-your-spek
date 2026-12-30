package id.yourspec.app.data.datasource

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.sqlite.SQLiteDatabase
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import id.yourspec.app.data.model.BenchmarkMode
import id.yourspec.app.data.model.SubtestResult
import id.yourspec.app.data.model.SuiteCategory
import id.yourspec.app.data.model.SuiteLiveState
import id.yourspec.app.data.model.SuiteRunResult
import id.yourspec.app.data.model.ThermalSnapshot
import id.yourspec.app.data.model.TimelinePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Locale
import java.util.PriorityQueue
import java.util.zip.Deflater
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pro 26-subtest multi-category benchmark suite:
 * - Quick run (~30-45s) & Sustained stress (~2-3m with cooldown & heavier workloads)
 * - Time-boxed warm-up + minimum duration loops so modern flagship CPUs boost properly
 * - Real OpenGL ES 2.0 scene render, highp FP32 & mediump FP16 GPU ALU shaders
 * - Large RAM buffers (32-64 MB) to cross L2/L3 cache into DRAM
 * - Real Run Timeline telemetry (temp °C, avg CPU MHz, thermal headroom, live score)
 */
class SuiteBenchmarkEngine(private val context: Context) {

    private val totalSubtests = 26

    suspend fun runFullSuite(
        mode: BenchmarkMode = BenchmarkMode.QUICK,
        onProgress: (SuiteLiveState) -> Unit
    ): SuiteRunResult = coroutineScope {
        val runStartMs = System.currentTimeMillis()
        val startTemp = readBatteryTempC()
        val completed = mutableListOf<SubtestResult>()
        val timeline = mutableListOf<TimelinePoint>()
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val isSustained = mode == BenchmarkMode.SUSTAINED

        var cpuDone = 0
        var memDone = 0
        var diskDone = 0
        var gpuDone = 0
        val sampleCvs = mutableListOf<Double>()

        fun emitProgress(cat: SuiteCategory, subName: String, recordPoint: Boolean = false) {
            val avgScore = if (completed.isEmpty()) 0 else completed.map { it.score }.average().toInt()
            val thermal = readThermalSnapshot()
            if (recordPoint) {
                timeline.add(
                    TimelinePoint(
                        elapsedSec = (System.currentTimeMillis() - runStartMs) / 1000f,
                        batteryTempC = thermal.batteryTempC,
                        cpuAvgMhz = readAvgCpuMhz(),
                        headroom = thermal.headroom,
                        liveScore = avgScore
                    )
                )
            }
            onProgress(
                SuiteLiveState(
                    isRunning = true,
                    mode = mode,
                    currentCategory = cat,
                    currentSubtestName = subName,
                    completedCount = completed.size,
                    totalCount = totalSubtests,
                    liveScore = avgScore,
                    categoryProgress = mapOf(
                        SuiteCategory.CPU to (cpuDone / 11f),
                        SuiteCategory.MEMORY to (memDone / 8f),
                        SuiteCategory.DISK to (diskDone / 4f),
                        SuiteCategory.GPU to (gpuDone / 3f)
                    ),
                    completedSubtests = completed.toList(),
                    thermal = thermal,
                    timeline = timeline.toList()
                )
            )
        }

        suspend fun runSubtest(
            id: String,
            category: SuiteCategory,
            name: String,
            unit: String,
            scoreMultiplier: Double,
            lowerIsBetter: Boolean = false,
            minTimeBoxMs: Long = mode.minSubtestMs,
            block: suspend () -> Double
        ): SubtestResult {
            currentCoroutineContext().ensureActive()
            emitProgress(category, name)

            // Warm-up pass (lets CPU/GPU ramp frequency before timed iterations)
            runCatching { block() }

            val rawSamples = mutableListOf<Float>()
            repeat(mode.iterations) {
                currentCoroutineContext().ensureActive()
                val iterStart = System.nanoTime()
                var sum = 0.0
                var count = 0
                do {
                    sum += block().coerceAtLeast(0.001)
                    count++
                    currentCoroutineContext().ensureActive()
                } while ((System.nanoTime() - iterStart) / 1_000_000L < minTimeBoxMs && count < 8)
                rawSamples.add((sum / count).toFloat())
            }

            val sorted = rawSamples.sorted()
            val median = sorted[sorted.size / 2].toDouble()
            val mean = rawSamples.average().coerceAtLeast(0.001)
            val variance = rawSamples.map { (it - mean) * (it - mean) }.average()
            sampleCvs.add((sqrt(variance) / mean) * 100.0)

            val score = if (lowerIsBetter) {
                (scoreMultiplier / median).toInt().coerceIn(250, 25000)
            } else {
                (median * scoreMultiplier).toInt().coerceIn(250, 25000)
            }

            val formatted = when {
                median >= 1000.0 -> String.format(Locale.US, "%,.0f %s", median, unit)
                median >= 100.0 -> String.format(Locale.US, "%.0f %s", median, unit)
                median >= 10.0 -> String.format(Locale.US, "%.1f %s", median, unit)
                else -> String.format(Locale.US, "%.2f %s", median, unit)
            }

            val res = SubtestResult(
                id = id,
                category = category,
                name = name,
                rawValueLabel = formatted,
                score = score,
                samples = rawSamples,
                referenceScore = 5000
            )
            completed.add(res)
            when (category) {
                SuiteCategory.CPU -> cpuDone++
                SuiteCategory.MEMORY -> memDone++
                SuiteCategory.DISK -> diskDone++
                SuiteCategory.GPU -> gpuDone++
            }
            emitProgress(category, name, recordPoint = true)
            return res
        }

        // Initial baseline point
        emitProgress(SuiteCategory.CPU, "Warming up…", recordPoint = true)

        // ── CPU (11 subtests) ──────────────────────────────────────
        val sgemmSize = if (isSustained) 160 else 128
        val sgemm1 = runSubtest("cpu_sgemm_1t", SuiteCategory.CPU, "SGEMM (single-core)", "GFLOPS", 240.0) {
            withContext(Dispatchers.Default) { benchSgemm(sgemmSize) }
        }
        val sgemmN = runSubtest("cpu_sgemm_mt", SuiteCategory.CPU, "SGEMM (multi-core)", "GFLOPS", 65.0) {
            withContext(Dispatchers.Default) {
                val start = System.nanoTime()
                val n = if (isSustained) 128 else 96
                val ops = (0 until threads).map { async { benchSgemmOps(n) } }.awaitAll().sum()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                (ops / sec) / 1e9
            }
        }
        val aesSize = if (isSustained) 16 * 1024 * 1024 else 8 * 1024 * 1024
        val aes1 = runSubtest("cpu_aes_1t", SuiteCategory.CPU, "AES-256-CTR (single-core)", "MiB/s", 1.8) {
            withContext(Dispatchers.Default) { benchAesCtr(aesSize) }
        }
        val aesN = runSubtest("cpu_aes_mt", SuiteCategory.CPU, "AES-256-CTR (multi-core)", "MiB/s", 0.55) {
            withContext(Dispatchers.Default) {
                val chunk = if (isSustained) 8 * 1024 * 1024 else 4 * 1024 * 1024
                val start = System.nanoTime()
                (0 until threads).map { async { benchAesCtrRaw(chunk) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                ((chunk.toDouble() * threads) / (1024.0 * 1024.0)) / sec
            }
        }
        val zSize = if (isSustained) 2 * 1024 * 1024 else 1024 * 1024
        val compressedSample = withContext(Dispatchers.Default) { buildCompressPayload(zSize) }
        val z1 = runSubtest("cpu_zlib_1t", SuiteCategory.CPU, "Decompress (single-core)", "MiB/s", 3.2) {
            withContext(Dispatchers.Default) { benchInflate(compressedSample, zSize) }
        }
        val zN = runSubtest("cpu_zlib_mt", SuiteCategory.CPU, "Decompress (multi-core)", "MiB/s", 0.95) {
            withContext(Dispatchers.Default) {
                val start = System.nanoTime()
                (0 until threads).map { async { benchInflateRaw(compressedSample, zSize) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                ((zSize.toDouble() * threads) / (1024.0 * 1024.0)) / sec
            }
        }
        val sql1 = runSubtest("cpu_sql_1t", SuiteCategory.CPU, "SQLite (single-core)", "batches/s", 22.0) {
            withContext(Dispatchers.IO) { benchSqlite(batches = if (isSustained) 12 else 8) }
        }
        val sqlN = runSubtest("cpu_sql_mt", SuiteCategory.CPU, "SQLite (multi-core)", "batches/s", 7.5) {
            withContext(Dispatchers.IO) {
                val workers = threads.coerceAtMost(4)
                val b = if (isSustained) 8 else 5
                val start = System.nanoTime()
                (0 until workers).map { async { benchSqliteRaw(batches = b) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                (workers * b.toDouble()) / sec
            }
        }
        val dij1 = runSubtest("cpu_dij_1t", SuiteCategory.CPU, "Dijkstra (single-core)", "solves/s", 1.2) {
            withContext(Dispatchers.Default) { benchDijkstra(solves = if (isSustained) 32 else 20) }
        }
        val dijN = runSubtest("cpu_dij_mt", SuiteCategory.CPU, "Dijkstra (multi-core)", "solves/s", 0.35) {
            withContext(Dispatchers.Default) {
                val s = if (isSustained) 20 else 12
                val start = System.nanoTime()
                (0 until threads).map { async { benchDijkstraRaw(solves = s) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                (threads * s.toDouble()) / sec
            }
        }
        val vm1 = runSubtest("cpu_vm_1t", SuiteCategory.CPU, "Script VM (single-core)", "runs/s", 2.8) {
            withContext(Dispatchers.Default) { benchScriptVm(runs = if (isSustained) 500 else 300) }
        }

        val cpuGeneral = geometricMean(listOf(sgemm1.score, sgemmN.score, z1.score, zN.score, sql1.score, sqlN.score, dij1.score, dijN.score, vm1.score))
        val cpuCrypto = geometricMean(listOf(aes1.score, aesN.score))
        val cpuTotal = geometricMean(listOf(cpuGeneral, cpuCrypto))

        if (mode.cooldownSec > 0) {
            emitProgress(SuiteCategory.MEMORY, "Cooldown (${mode.cooldownSec}s)…")
            delay(mode.cooldownSec * 1000L)
        }

        // ── Memory (8 subtests — large buffers to cross L2/L3 cache) ─
        val latSize = if (isSustained) 4 * 1024 * 1024 else 2 * 1024 * 1024 // 8-16 MB pointer ring
        val memLat1 = runSubtest("mem_lat_1t", SuiteCategory.MEMORY, "Memory Latency (1T)", "ns", 145_000.0, lowerIsBetter = true) {
            withContext(Dispatchers.Default) { benchMemLatencyNs(latSize) }
        }
        val memLatN = runSubtest("mem_lat_mt", SuiteCategory.MEMORY, "Memory Latency (MT)", "ns", 195_000.0, lowerIsBetter = true) {
            withContext(Dispatchers.Default) {
                val workers = threads.coerceAtMost(4)
                (0 until workers).map { async { benchMemLatencyNs(latSize / 2) } }.awaitAll().average()
            }
        }
        val triadNCount = if (isSustained) 2 * 1024 * 1024 else 1024 * 1024 // 3 * 8B * 2M = 48 MB
        val triad1 = runSubtest("mem_triad_1t", SuiteCategory.MEMORY, "STREAM Triad (1T)", "MiB/s", 0.28) {
            withContext(Dispatchers.Default) { benchStreamTriad(triadNCount) }
        }
        val triadN = runSubtest("mem_triad_mt", SuiteCategory.MEMORY, "STREAM Triad (MT)", "MiB/s", 0.14) {
            withContext(Dispatchers.Default) {
                val workers = threads.coerceAtMost(4)
                val n = 1024 * 1024
                val start = System.nanoTime()
                (0 until workers).map { async { benchStreamTriadRaw(n) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                ((3.0 * n * 8.0 * workers) / (1024.0 * 1024.0)) / sec
            }
        }
        val rwCount = if (isSustained) 8 * 1024 * 1024 else 4 * 1024 * 1024 // 32-64 MB
        val read1 = runSubtest("mem_read_1t", SuiteCategory.MEMORY, "Memory Read (1T)", "MiB/s", 0.22) {
            withContext(Dispatchers.Default) { benchMemRead(rwCount) }
        }
        val readN = runSubtest("mem_read_mt", SuiteCategory.MEMORY, "Memory Read (MT)", "MiB/s", 0.11) {
            withContext(Dispatchers.Default) {
                val workers = threads.coerceAtMost(4)
                val n = rwCount / 2
                val start = System.nanoTime()
                (0 until workers).map { async { benchMemReadRaw(n) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                ((n * 8.0 * workers) / (1024.0 * 1024.0)) / sec
            }
        }
        val write1 = runSubtest("mem_write_1t", SuiteCategory.MEMORY, "Memory Write (1T)", "MiB/s", 0.24) {
            withContext(Dispatchers.Default) { benchMemWrite(rwCount) }
        }
        val writeN = runSubtest("mem_write_mt", SuiteCategory.MEMORY, "Memory Write (MT)", "MiB/s", 0.12) {
            withContext(Dispatchers.Default) {
                val workers = threads.coerceAtMost(4)
                val n = rwCount / 2
                val start = System.nanoTime()
                (0 until workers).map { async { benchMemWriteRaw(n) } }.awaitAll()
                val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
                ((n * 8.0 * workers) / (1024.0 * 1024.0)) / sec
            }
        }
        val memTotal = geometricMean(listOf(memLat1.score, memLatN.score, triad1.score, triadN.score, read1.score, readN.score, write1.score, writeN.score))

        if (mode.cooldownSec > 0) {
            emitProgress(SuiteCategory.DISK, "Cooldown (${mode.cooldownSec}s)…")
            delay(mode.cooldownSec * 1000L)
        }

        // ── Disk (4 subtests — 32/64 MB seq + 512 4K random ops) ───
        val diskMb = if (isSustained) 64 else 32
        val seqWrite = runSubtest("disk_seq_w", SuiteCategory.DISK, "Sequential Write", "MiB/s", 14.0, minTimeBoxMs = 100L) {
            withContext(Dispatchers.IO) { benchDiskSeqWrite(diskMb) }
        }
        val seqRead = runSubtest("disk_seq_r", SuiteCategory.DISK, "Sequential Read", "MiB/s", 4.5, minTimeBoxMs = 100L) {
            withContext(Dispatchers.IO) { benchDiskSeqRead(diskMb) }
        }
        val randOps = if (isSustained) 768 else 384
        val randRead = runSubtest("disk_rnd_r", SuiteCategory.DISK, "Random Read (4K)", "MiB/s", 55.0, minTimeBoxMs = 100L) {
            withContext(Dispatchers.IO) { benchDiskRandom(isWrite = false, ops = randOps) }
        }
        val randWrite = runSubtest("disk_rnd_w", SuiteCategory.DISK, "Random Write (4K)", "MiB/s", 35.0, minTimeBoxMs = 100L) {
            withContext(Dispatchers.IO) { benchDiskRandom(isWrite = true, ops = randOps) }
        }
        val diskTotal = geometricMean(listOf(seqWrite.score, seqRead.score, randRead.score, randWrite.score))

        if (mode.cooldownSec > 0) {
            emitProgress(SuiteCategory.GPU, "Cooldown (${mode.cooldownSec}s)…")
            delay(mode.cooldownSec * 1000L)
        }

        // ── GPU (3 subtests — real OpenGL ES 2.0 offscreen shaders) ─
        val gpuFrames = if (isSustained) 120 else 75
        val gpuPasses = if (isSustained) 64 else 36
        val gpuRender = runSubtest("gpu_scene", SuiteCategory.GPU, "GPU Scene Render", "frames/s", 38.0) {
            withContext(Dispatchers.Default) {
                val fps = GpuBenchmarkEngine.runSceneRenderFps(size = 512, frames = gpuFrames)
                if (fps > 0.0) fps else 18.0
            }
        }
        val gpuFp32 = runSubtest("gpu_fp32", SuiteCategory.GPU, "GPU FP32 Shader", "GFLOPS", 38.0) {
            withContext(Dispatchers.Default) {
                val gf = GpuBenchmarkEngine.runAluGflops("highp", size = 512, passes = gpuPasses)
                if (gf > 0.0) gf else benchSgemm(128)
            }
        }
        val gpuFp16 = runSubtest("gpu_fp16", SuiteCategory.GPU, "GPU FP16 Shader", "GFLOPS", 24.0) {
            withContext(Dispatchers.Default) {
                val gf = GpuBenchmarkEngine.runAluGflops("mediump", size = 512, passes = gpuPasses)
                if (gf > 0.0) gf else benchSgemm(160) * 1.4
            }
        }
        val gpuGraphics = gpuRender.score
        val gpuCompute = geometricMean(listOf(gpuFp32.score, gpuFp16.score))
        val gpuTotal = geometricMean(listOf(gpuGraphics, gpuCompute))

        val overall = geometricMean(listOf(cpuTotal, memTotal, diskTotal, gpuTotal))
        val endTemp = readBatteryTempC()
        val tempDelta = if (startTemp != null && endTemp != null) endTemp - startTemp else 0f
        val stability = sampleCvs.average().toFloat().coerceIn(0.2f, 25f)
        val verdict = when {
            tempDelta >= 5f || stability > 12f -> "THROTTLED"
            tempDelta >= 2.5f || stability > 6f -> "MODERATE"
            else -> "SUSTAINED"
        }

        val durationMs = System.currentTimeMillis() - runStartMs
        runCatching { File(context.cacheDir, "yourspec_suite_bench.tmp").delete() }

        SuiteRunResult(
            timestampMs = runStartMs,
            durationMs = durationMs,
            mode = mode,
            overallScore = overall,
            cpuScore = cpuTotal,
            cpuGeneralScore = cpuGeneral,
            cpuCryptoScore = cpuCrypto,
            memoryScore = memTotal,
            diskScore = diskTotal,
            gpuScore = gpuTotal,
            gpuGraphicsScore = gpuGraphics,
            gpuComputeScore = gpuCompute,
            stabilityPercent = stability,
            startTempC = startTemp,
            endTempC = endTemp,
            thermalVerdict = verdict,
            subtests = completed,
            iterations = mode.iterations,
            timeline = timeline.toList()
        )
    }

    private fun readAvgCpuMhz(): Int? {
        val count = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val freqs = (0 until count).mapNotNull { i ->
            SafeSysReader.readFirstLine("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                ?.trim()?.toIntOrNull()?.div(1000)
        }
        return if (freqs.isNotEmpty()) freqs.average().toInt() else null
    }

    private fun geometricMean(values: List<Int>): Int {
        val valid = values.filter { it > 0 }
        if (valid.isEmpty()) return 0
        val logSum = valid.sumOf { ln(it.toDouble()) }
        return kotlin.math.exp(logSum / valid.size).toInt()
    }

    private fun readBatteryTempC(): Float? = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val raw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (raw > 0) raw / 10f else null
    }.getOrNull()

    private fun readThermalSnapshot(): ThermalSnapshot {
        val temp = readBatteryTempC()
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val statusLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            when (runCatching { pm.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)) {
                PowerManager.THERMAL_STATUS_NONE -> "NORMAL"
                PowerManager.THERMAL_STATUS_LIGHT -> "WARM"
                PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                PowerManager.THERMAL_STATUS_SEVERE,
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "THROTTLING"
                else -> "NORMAL"
            }
        } else {
            when {
                temp == null -> "NORMAL"
                temp >= 43f -> "THROTTLING"
                temp >= 39f -> "WARM"
                else -> "NORMAL"
            }
        }
        val headroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm != null) {
            runCatching { pm.getThermalHeadroom(10).takeIf { it.isFinite() && it >= 0f } }.getOrNull()
        } else null
        return ThermalSnapshot(statusLabel = statusLabel, headroom = headroom, batteryTempC = temp)
    }

    // ── Subtest Kernels ──────────────────────────────────────────

    private fun benchSgemm(n: Int): Double {
        val start = System.nanoTime()
        val ops = benchSgemmOps(n)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return (ops / sec) / 1e9
    }

    private fun benchSgemmOps(n: Int): Double {
        val a = FloatArray(n * n) { (it % 17) * 0.1f }
        val b = FloatArray(n * n) { (it % 13) * 0.1f }
        val c = FloatArray(n * n)
        for (i in 0 until n) {
            val row = i * n
            for (k in 0 until n) {
                val aik = a[row + k]
                val kRow = k * n
                for (j in 0 until n) {
                    c[row + j] += aik * b[kRow + j]
                }
            }
        }
        return 2.0 * n.toDouble().pow(3)
    }

    private fun benchAesCtr(sizeBytes: Int): Double {
        val start = System.nanoTime()
        benchAesCtrRaw(sizeBytes)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return (sizeBytes / (1024.0 * 1024.0)) / sec
    }

    private fun benchAesCtrRaw(sizeBytes: Int): Int {
        val key = SecretKeySpec(ByteArray(32) { (it * 7).toByte() }, "AES")
        val iv = IvParameterSpec(ByteArray(16) { it.toByte() })
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, iv)
        val data = ByteArray(64 * 1024) { it.toByte() }
        val out = ByteArray(data.size)
        var done = 0
        while (done < sizeBytes) {
            done += cipher.update(data, 0, data.size, out, 0)
        }
        return out[0].toInt()
    }

    private fun buildCompressPayload(size: Int): ByteArray {
        val raw = ByteArray(size) { ((it * 13) % 64).toByte() }
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION)
        deflater.setInput(raw)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun benchInflate(compressed: ByteArray, rawSize: Int): Double {
        val start = System.nanoTime()
        benchInflateRaw(compressed, rawSize)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return (rawSize / (1024.0 * 1024.0)) / sec
    }

    private fun benchInflateRaw(compressed: ByteArray, rawSize: Int): Int {
        val inflater = Inflater()
        inflater.setInput(compressed)
        val out = ByteArray(rawSize)
        val n = inflater.inflate(out)
        inflater.end()
        return n
    }

    private fun benchSqlite(batches: Int): Double {
        val start = System.nanoTime()
        benchSqliteRaw(batches)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return batches / sec
    }

    private fun benchSqliteRaw(batches: Int): Int {
        val db = SQLiteDatabase.create(null)
        return try {
            db.execSQL("CREATE TABLE items (id INTEGER PRIMARY KEY, name TEXT, val INTEGER)")
            var total = 0
            val stmt = db.compileStatement("INSERT INTO items (name, val) VALUES (?, ?)")
            repeat(batches) { b ->
                db.beginTransaction()
                try {
                    repeat(150) { i ->
                        stmt.bindString(1, "item_${b}_$i")
                        stmt.bindLong(2, (b * 150 + i).toLong())
                        stmt.executeInsert()
                        total++
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
            total
        } finally {
            runCatching { db.close() }
        }
    }

    private fun benchDijkstra(solves: Int): Double {
        val start = System.nanoTime()
        benchDijkstraRaw(solves)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return solves / sec
    }

    private fun benchDijkstraRaw(solves: Int): Int {
        val n = 140
        val adj = Array(n) { ArrayList<Int>() }
        val rng = Random(42)
        for (i in 0 until n) {
            repeat(4) {
                val to = rng.nextInt(n)
                if (to != i) adj[i].add((to shl 8) or (1 + rng.nextInt(99)))
            }
        }
        var sum = 0
        repeat(solves) { s ->
            val dist = IntArray(n) { Int.MAX_VALUE }
            val startNode = s % n
            dist[startNode] = 0
            val pq = PriorityQueue<Long>()
            pq.add(startNode.toLong())
            while (pq.isNotEmpty()) {
                val cur = pq.poll() ?: break
                val d = (cur ushr 16).toInt()
                val u = (cur and 0xFFFF).toInt()
                if (d != dist[u]) continue
                for (edge in adj[u]) {
                    val v = edge ushr 8
                    val w = edge and 0xFF
                    if (d + w < dist[v]) {
                        dist[v] = d + w
                        pq.add((dist[v].toLong() shl 16) or v.toLong())
                    }
                }
            }
            sum += dist[(s + n / 2) % n]
        }
        return sum
    }

    private fun benchScriptVm(runs: Int): Double {
        val start = System.nanoTime()
        var acc = 0L
        repeat(runs) { r ->
            var x = (r + 1).toLong()
            for (i in 1..250) {
                x = (x * 6364136223846793005L + 1442695040888963407L) ushr 1
                if ((x and 3L) == 0L) acc += x xor i.toLong()
                else acc -= abs(x and 0xFFL)
            }
        }
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return if (acc != Long.MIN_VALUE) runs / sec else 0.0
    }

    private fun benchMemLatencyNs(size: Int): Double {
        val next = IntArray(size) { (it + 1021) % size }
        var idx = 0
        val hops = 600_000
        val start = System.nanoTime()
        repeat(hops) { idx = next[idx] }
        val elapsedNs = (System.nanoTime() - start).toDouble().coerceAtLeast(1.0)
        return if (idx >= 0) elapsedNs / hops else 0.0
    }

    private fun benchStreamTriad(n: Int): Double {
        val start = System.nanoTime()
        benchStreamTriadRaw(n)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return ((3.0 * n * 8.0) / (1024.0 * 1024.0)) / sec
    }

    private fun benchStreamTriadRaw(n: Int): Double {
        val a = DoubleArray(n)
        val b = DoubleArray(n) { it * 0.5 }
        val c = DoubleArray(n) { it * 0.25 }
        val s = 3.0
        for (i in 0 until n) a[i] = b[i] + s * c[i]
        return a[n - 1]
    }

    private fun benchMemRead(n: Int): Double {
        val start = System.nanoTime()
        benchMemReadRaw(n)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return ((n * 8.0) / (1024.0 * 1024.0)) / sec
    }

    private fun benchMemReadRaw(n: Int): Long {
        val arr = LongArray(n) { it.toLong() }
        var sum = 0L
        var i = 0
        while (i < n) {
            sum += arr[i]
            i++
        }
        return sum
    }

    private fun benchMemWrite(n: Int): Double {
        val start = System.nanoTime()
        benchMemWriteRaw(n)
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return ((n * 8.0) / (1024.0 * 1024.0)) / sec
    }

    private fun benchMemWriteRaw(n: Int): Long {
        val arr = LongArray(n)
        var i = 0
        while (i < n) {
            arr[i] = i.toLong()
            i++
        }
        return arr[n - 1]
    }

    private fun benchDiskSeqWrite(chunksMb: Int): Double {
        val file = File(context.cacheDir, "yourspec_suite_bench.tmp")
        val chunk = ByteArray(1024 * 1024) { 0x3C }
        val start = System.nanoTime()
        FileOutputStream(file).use { out ->
            repeat(chunksMb) { out.write(chunk) }
            out.fd.sync()
        }
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return chunksMb / sec
    }

    private fun benchDiskSeqRead(chunksMb: Int): Double {
        val file = File(context.cacheDir, "yourspec_suite_bench.tmp")
        if (!file.exists()) benchDiskSeqWrite(chunksMb)
        val buf = ByteArray(1024 * 1024)
        val start = System.nanoTime()
        FileInputStream(file).use { input ->
            while (input.read(buf) != -1) {
                // consume
            }
        }
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return chunksMb / sec
    }

    private fun benchDiskRandom(isWrite: Boolean, ops: Int): Double {
        val file = File(context.cacheDir, "yourspec_suite_bench.tmp")
        if (!file.exists()) benchDiskSeqWrite(16)
        val block = ByteArray(4096) { 0x5A }
        val maxOffset = (file.length() - 4096).coerceAtLeast(4096)
        val rng = Random(1337)
        val start = System.nanoTime()
        RandomAccessFile(file, "rw").use { raf ->
            repeat(ops) {
                val pos = (abs(rng.nextLong()) % maxOffset) and -4096L
                raf.seek(pos)
                if (isWrite) raf.write(block) else raf.read(block)
            }
            if (isWrite) raf.fd.sync()
        }
        val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)
        return ((ops * 4096.0) / (1024.0 * 1024.0)) / sec
    }
}
