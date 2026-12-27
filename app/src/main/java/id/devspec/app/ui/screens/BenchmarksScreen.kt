package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.BenchmarkStage
import id.devspec.app.data.util.BenchmarkRankings
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.components.HeroGradientCard
import id.devspec.app.ui.components.MiniStatTile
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGradientCard(accentStart = DevSpecPalette.Rose, accentEnd = DevSpecPalette.Indigo) {
                Text(
                    text = "BENCHMARK SUITE",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = DevSpecPalette.Rose
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Measure Compute, Memory, Storage & GPU",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.startBenchmark() },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = DevSpecPalette.Cyan, contentColor = Color(0xFF041C2B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRunning) "Running..." else "Run Full Suite", fontWeight = FontWeight.Bold)
                }
                if (isRunning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = DevSpecPalette.Cyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (stage) {
                            BenchmarkStage.CPU_SINGLE -> "CPU Single-Thread..."
                            BenchmarkStage.CPU_MULTI -> "CPU Multi-Thread..."
                            BenchmarkStage.MEMORY -> "Memory Copy Bandwidth..."
                            BenchmarkStage.STORAGE -> "Storage Read/Write (32 MB)..."
                            BenchmarkStage.GPU -> "GPU Shader (OpenGL ES 2.0)..."
                            else -> "Running..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = DevSpecPalette.Cyan
                    )
                }
                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = it, color = DevSpecPalette.Rose, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            BentoCard(title = "Benchmark Labs", icon = Icons.Default.Science, accent = DevSpecPalette.Indigo, trailing = "INDIVIDUAL") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_SINGLE) }, enabled = !isRunning, modifier = Modifier.weight(1f)) {
                        Text("CPU 1T")
                    }
                    OutlinedButton(onClick = { viewModel.runSingleBenchmark(BenchmarkStage.CPU_MULTI) }, enabled = !isRunning, modifier = Modifier.weight(1f)) {
                        Text("CPU MT")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.runSingleBenchmark(BenchmarkStage.MEMORY) }, enabled = !isRunning, modifier = Modifier.weight(1f)) {
                        Text("RAM")
                    }
                    OutlinedButton(onClick = { viewModel.runSingleBenchmark(BenchmarkStage.STORAGE) }, enabled = !isRunning, modifier = Modifier.weight(1f)) {
                        Text("Storage")
                    }
                    OutlinedButton(onClick = { viewModel.runSingleBenchmark(BenchmarkStage.GPU) }, enabled = !isRunning, modifier = Modifier.weight(1f)) {
                        Text("GPU")
                    }
                }
            }
        }

        result?.let { r ->
            item {
                BentoCard(title = "Latest Scores", icon = Icons.Default.Speed, accent = DevSpecPalette.Emerald, trailing = "${r.totalDurationMs} ms") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatTile("CPU 1T", "${r.cpuSingleScore}", DevSpecPalette.Cyan, Modifier.weight(1f))
                        MiniStatTile("CPU MT", "${r.cpuMultiScore}", DevSpecPalette.Indigo, Modifier.weight(1f))
                        MiniStatTile("GPU", if (r.gpuScore > 0) "${r.gpuScore}" else "N/A", DevSpecPalette.Rose, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BentoInfoPair(
                        "Memory Copy",
                        "${r.memoryScoreMbPerSec} MB/s",
                        "Storage R / W",
                        String.format(Locale.US, "%.0f / %.0f MB/s", r.storageReadMbPerSec, r.storageWriteMbPerSec)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AccentPill(BenchmarkRankings.classifyCpuTier(r.cpuMultiScore), DevSpecPalette.Emerald)
                }
            }
        }

        item {
            BentoCard(title = "Reference Tiers", icon = Icons.Default.EmojiEvents, accent = DevSpecPalette.Amber, trailing = "OFFLINE") {
                BenchmarkRankings.referenceTiers.forEachIndexed { idx, tier ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tier.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(
                            "CPU ${tier.cpuMultiRef} • GPU ${tier.gpuRef}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = DevSpecPalette.Amber
                        )
                    }
                    if (idx < BenchmarkRankings.referenceTiers.lastIndex) Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
