package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionHeader(title = "Benchmark suite")
            TonalGroup {
                androidx.compose.foundation.layout.Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Text(
                        text = "Runs local CPU single/multi-thread, memory copy, storage R/W (32 MB), and offscreen OpenGL ES 2.0 GPU shader tests.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.startBenchmark() },
                        enabled = !isRunning,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(if (isRunning) "Running…" else "Run all benchmarks")
                    }
                    if (isRunning) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (stage) {
                                BenchmarkStage.CPU_SINGLE -> "CPU single-thread"
                                BenchmarkStage.CPU_MULTI -> "CPU multi-thread"
                                BenchmarkStage.MEMORY -> "Memory bandwidth"
                                BenchmarkStage.STORAGE -> "Storage read/write"
                                BenchmarkStage.GPU -> "GPU shader"
                                else -> "Running"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    error?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Individual tests")
            TonalGroup {
                androidx.compose.foundation.layout.Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_SINGLE) },
                            enabled = !isRunning,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("CPU 1T", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_MULTI) },
                            enabled = !isRunning,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("CPU MT", maxLines = 1)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.runSingleBenchmark(BenchmarkStage.MEMORY) },
                            enabled = !isRunning,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("RAM", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.runSingleBenchmark(BenchmarkStage.STORAGE) },
                            enabled = !isRunning,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Storage", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.runSingleBenchmark(BenchmarkStage.GPU) },
                            enabled = !isRunning,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("GPU", maxLines = 1)
                        }
                    }
                }
            }
        }

        result?.let { r ->
            item {
                SectionHeader(title = "Results", trailing = "${r.totalDurationMs} ms")
                TonalGroup {
                    val accent = MaterialTheme.colorScheme.primary
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    val maxRef = (BenchmarkRankings.referenceTiers.maxOfOrNull { it.cpuMultiRef } ?: 1000)
                        .coerceAtLeast(r.cpuMultiScore).toFloat().coerceAtLeast(1f)
                    val scoreFrac = (r.cpuMultiScore.toFloat() / maxRef).coerceIn(0.03f, 1f)

                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = BenchmarkRankings.classifyCpuTier(r.cpuMultiScore),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = "${r.cpuMultiScore} ops/ms",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val rPx = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            drawRoundRect(color = track, cornerRadius = rPx)
                            drawRoundRect(
                                color = accent,
                                size = androidx.compose.ui.geometry.Size(size.width * scoreFrac, size.height),
                                cornerRadius = rPx
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    DataRow("CPU single-thread", "${r.cpuSingleScore} ops/ms")
                    DataRow("CPU multi-thread", "${r.cpuMultiScore} ops/ms")
                    DataRow("GPU shader (GLES2)", if (r.gpuScore > 0) "${r.gpuScore} pts" else "Unavailable")
                    DataRow("Memory copy", "${r.memoryScoreMbPerSec} MB/s")
                    DataRow("Storage write", String.format(Locale.US, "%.1f MB/s", r.storageWriteMbPerSec))
                    DataRow("Storage read", String.format(Locale.US, "%.1f MB/s", r.storageReadMbPerSec), showDivider = false)
                }
            }
        }

        item {
            SectionHeader(title = "Reference tiers", trailing = "Offline")
            TonalGroup {
                BenchmarkRankings.referenceTiers.forEachIndexed { idx, tier ->
                    DataRow(
                        label = tier.label,
                        value = "CPU ${tier.cpuMultiRef} · GPU ${tier.gpuRef}",
                        showDivider = idx < BenchmarkRankings.referenceTiers.lastIndex
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
