package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.BenchmarkStage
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
        BenchmarkStage.STORAGE
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Local Benchmark Suite") {
                Text(
                    text = "Measures CPU single/multi-thread throughput, memory copy bandwidth, and sequential storage read/write speed locally on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { viewModel.startBenchmark() },
                    enabled = !isRunning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRunning) "Running..." else "Run Benchmarks")
                }
                if (isRunning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (stage) {
                            BenchmarkStage.CPU_SINGLE -> "Stage 1/4: CPU Single-Thread"
                            BenchmarkStage.CPU_MULTI -> "Stage 2/4: CPU Multi-Thread"
                            BenchmarkStage.MEMORY -> "Stage 3/4: Memory Bandwidth"
                            BenchmarkStage.STORAGE -> "Stage 4/4: Storage Read/Write (32 MB)"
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

        result?.let { r ->
            item {
                SectionCard(title = "Latest Results", trailing = "${r.totalDurationMs} ms") {
                    SpecRow("CPU Single-Thread", "${r.cpuSingleScore} ops/ms", DevSpecTertiary)
                    SpecRow("CPU Multi-Thread", "${r.cpuMultiScore} ops/ms", DevSpecTertiary)
                    SpecRow("Memory Copy", "${r.memoryScoreMbPerSec} MB/s")
                    SpecRow("Storage Write", String.format(Locale.US, "%.1f MB/s", r.storageWriteMbPerSec))
                    SpecRow("Storage Read", String.format(Locale.US, "%.1f MB/s", r.storageReadMbPerSec), showDivider = false)
                }
            }
        }
    }
}
