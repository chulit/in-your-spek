package id.yourspec.app.data.datasource

import android.content.Context
import id.yourspec.app.data.model.BenchmarkResult
import id.yourspec.app.data.model.BenchmarkStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.sqrt

class BenchmarkEngine(private val context: Context) {

    suspend fun runAll(onStage: (BenchmarkStage) -> Unit): BenchmarkResult = coroutineScope {
        val totalStart = System.nanoTime()

        onStage(BenchmarkStage.CPU_SINGLE)
        val cpuSingle = withContext(Dispatchers.Default) { runCpuWork(iterations = 180_000) }

        onStage(BenchmarkStage.CPU_MULTI)
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val cpuMulti = withContext(Dispatchers.Default) {
            val start = System.nanoTime()
            (0 until threads).map {
                async { runCpuRaw(iterations = 120_000) }
            }.awaitAll()
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000.0).coerceAtLeast(1.0)
            ((threads * 120_000.0) / elapsedMs).toInt()
        }

        onStage(BenchmarkStage.MEMORY)
        val memMbPerSec = withContext(Dispatchers.Default) { runMemoryBenchmark() }

        onStage(BenchmarkStage.STORAGE)
        val (writeMbPerSec, readMbPerSec) = withContext(Dispatchers.IO) { runStorageBenchmark() }

        onStage(BenchmarkStage.GPU)
        val gpuScore = withContext(Dispatchers.Default) { GpuBenchmarkEngine.runOffscreenShaderScore() }

        val totalDurationMs = (System.nanoTime() - totalStart) / 1_000_000L
        onStage(BenchmarkStage.DONE)

        BenchmarkResult(
            cpuSingleScore = cpuSingle,
            cpuMultiScore = cpuMulti,
            memoryScoreMbPerSec = memMbPerSec,
            storageWriteMbPerSec = writeMbPerSec,
            storageReadMbPerSec = readMbPerSec,
            totalDurationMs = totalDurationMs,
            gpuScore = gpuScore
        )
    }

    suspend fun runGpuOnly(): Int = withContext(Dispatchers.Default) {
        GpuBenchmarkEngine.runOffscreenShaderScore()
    }

    suspend fun runCpuSingleOnly(): Int = withContext(Dispatchers.Default) {
        runCpuWork(iterations = 180_000)
    }

    suspend fun runCpuMultiOnly(): Int = coroutineScope {
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        withContext(Dispatchers.Default) {
            val start = System.nanoTime()
            (0 until threads).map {
                async { runCpuRaw(iterations = 120_000) }
            }.awaitAll()
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000.0).coerceAtLeast(1.0)
            ((threads * 120_000.0) / elapsedMs).toInt()
        }
    }

    suspend fun runMemoryOnly(): Int = withContext(Dispatchers.Default) {
        runMemoryBenchmark()
    }

    suspend fun runStorageOnly(): Pair<Float, Float> = withContext(Dispatchers.IO) {
        runStorageBenchmark()
    }

    private fun runCpuWork(iterations: Int): Int {
        val start = System.nanoTime()
        runCpuRaw(iterations)
        val elapsedMs = ((System.nanoTime() - start) / 1_000_000.0).coerceAtLeast(1.0)
        return (iterations / elapsedMs).toInt()
    }

    private fun runCpuRaw(iterations: Int): Double {
        var acc = 0.0
        for (i in 1..iterations) {
            val x = i.toDouble()
            acc += sqrt(x) * 1.00001 + (x % 7.0)
        }
        return acc
    }

    private fun runMemoryBenchmark(): Int {
        val sizeBytes = 16 * 1024 * 1024 // 16 MB
        val src = ByteArray(sizeBytes) { (it % 127).toByte() }
        val dst = ByteArray(sizeBytes)
        val iterations = 8
        val start = System.nanoTime()
        repeat(iterations) {
            System.arraycopy(src, 0, dst, 0, sizeBytes)
        }
        val elapsedSec = ((System.nanoTime() - start) / 1_000_000_000.0).coerceAtLeast(0.001)
        val totalMb = (sizeBytes.toDouble() * iterations) / (1024.0 * 1024.0)
        return (totalMb / elapsedSec).toInt()
    }

    private fun runStorageBenchmark(): Pair<Float, Float> {
        val file = File(context.cacheDir, "yourspec_bench.tmp")
        val chunk = ByteArray(1024 * 1024) { 0x5A } // 1 MB chunk
        val chunks = 32 // 32 MB
        return try {
            val writeStart = System.nanoTime()
            FileOutputStream(file).use { out ->
                repeat(chunks) { out.write(chunk) }
                out.fd.sync()
            }
            val writeSec = ((System.nanoTime() - writeStart) / 1_000_000_000.0).coerceAtLeast(0.001)
            val writeMbPerSec = (chunks / writeSec).toFloat()

            val readBuffer = ByteArray(1024 * 1024)
            val readStart = System.nanoTime()
            FileInputStream(file).use { input ->
                while (input.read(readBuffer) != -1) {
                    // consume
                }
            }
            val readSec = ((System.nanoTime() - readStart) / 1_000_000_000.0).coerceAtLeast(0.001)
            val readMbPerSec = (chunks / readSec).toFloat()

            writeMbPerSec to readMbPerSec
        } finally {
            runCatching { file.delete() }
        }
    }
}
