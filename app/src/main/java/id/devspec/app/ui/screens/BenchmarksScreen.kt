package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.BenchmarkStage
import id.devspec.app.data.util.BenchmarkRankings
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecError
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun BenchmarksScreen(viewModel: DeviceViewModel) {
    val stage by viewModel.benchmarkStage.collectAsStateWithLifecycle()
    val result by viewModel.benchmarkResult.collectAsStateWithLifecycle()
    val error by viewModel.benchmarkError.collectAsStateWithLifecycle()

    val isRunning = stage in listOf(
        BenchmarkStage.CPU_SINGLE,
        BenchmarkStage.CPU_MULTI,
        BenchmarkStage.MEMORY,
        BenchmarkStage.STORAGE,
        BenchmarkStage.GPU
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Local Benchmark Suite") {
                Text(
                    text = "Measures CPU single/multi-thread throughput, memory copy bandwidth, sequential storage R/W, and offscreen OpenGL ES 2.0 GPU shader score.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { viewModel.startBenchmark() },
                    enabled = !isRunning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRunning) "Running..." else "Run All Benchmarks")
                }
                if (isRunning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (stage) {
                            BenchmarkStage.CPU_SINGLE -> "Running: CPU Single-Thread"
                            BenchmarkStage.CPU_MULTI -> "Running: CPU Multi-Thread"
                            BenchmarkStage.MEMORY -> "Running: Memory Bandwidth"
                            BenchmarkStage.STORAGE -> "Running: Storage Read/Write (32 MB)"
                            BenchmarkStage.GPU -> "Running: GPU Shader (OpenGL ES 2.0)"
                            else -> "Running..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = it, color = DevSpecError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            SectionCard(title = "Benchmark Labs (Individual Tests)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_SINGLE) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f)
                    ) { Text("CPU 1T") }
                    OutlinedButton(
                        onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_MULTI) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f)
                    ) { Text("CPU MT") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.runSingleBenchmark(BenchmarkStage.MEMORY) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f)
                    ) { Text("RAM") }
                    OutlinedButton(
                        onClick = { viewModel.runSingleBenchmark(BenchmarkStage.STORAGE) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f)
                    ) { Text("Storage") }
                    OutlinedButton(
                        onClick = { viewModel.runSingleBenchmark(BenchmarkStage.GPU) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f)
                    ) { Text("GPU") }
                }
            }
        }

        result?.let { r ->
            item {
                SectionCard(title = "Latest Results", trailing = "${r.totalDurationMs} ms") {
                    SpecRow("CPU Single-Thread", "${r.cpuSingleScore} ops/ms", DevSpecTertiary)
                    SpecRow("CPU Multi-Thread", "${r.cpuMultiScore} ops/ms", DevSpecTertiary)
                    SpecRow("GPU Shader (GLES2)", if (r.gpuScore > 0) "${r.gpuScore} pts" else "Unavailable", DevSpecTertiary)
                    SpecRow("Memory Copy", "${r.memoryScoreMbPerSec} MB/s")
                    SpecRow("Storage Write", String.format(Locale.US, "%.1f MB/s", r.storageWriteMbPerSec))
                    SpecRow("Storage Read", String.format(Locale.US, "%.1f MB/s", r.storageReadMbPerSec))
                    SpecRow("Estimated Tier", BenchmarkRankings.classifyCpuTier(r.cpuMultiScore), showDivider = false)
                }
            }
        }

        item {
            SectionCard(title = "Reference Rankings (Offline)") {
                BenchmarkRankings.referenceTiers.forEachIndexed { idx, tier ->
                    SpecRow(
                        label = tier.label,
                        value = "CPU ${tier.cpuMultiRef} • GPU ${tier.gpuRef}",
                        showDivider = idx < BenchmarkRankings.referenceTiers.lastIndex
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Local reference tiers. Online global leaderboard sync requires connecting a backend service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
