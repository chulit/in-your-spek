package id.devspec.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.DrmSchemeInfo
import id.devspec.app.data.model.SystemInfo
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DeviceNameResolver
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.StateTag
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.viewmodel.DeviceViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SystemScreen(viewModel: DeviceViewModel) {
    val info by viewModel.system.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.5.dp)
        }
        return
    }

    val sys = info!!
    val codename = remember(sys.sdkInt) { BrandInfo.androidCodename(sys.sdkInt) }
    val brandStyle = remember(sys.brand, sys.manufacturer, sys.model) {
        val marketModel = DeviceNameResolver.resolveMarketName(context)
        BrandInfo.resolve(sys.brand, sys.manufacturer, marketModel)
    }
    val bitnessLabel = remember(sys.instructionSets) {
        if (sys.instructionSets.contains("64")) "64-bit" else "32-bit"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Device Identity Card with dynamic brand logo badge
        item {
            SectionHeader(title = "Device")
            DeviceIdentityCard(
                sys = sys,
                badgeText = brandStyle.badgeText,
                badgeBg = Color(brandStyle.badgeBgColor),
                badgeFg = Color(brandStyle.badgeTextColor),
                displayTitle = brandStyle.displayTitle
            )
        }

        // 2. Operating System Hero Card with custom Android Seal Logo
        item {
            SectionHeader(title = "Operating system")
            OperatingSystemCard(
                sys = sys,
                codename = codename,
                bitnessLabel = bitnessLabel
            )
        }

        // 3. Overview Card (Treble, Mainline, Dynamic Partitions, Seamless Updates, Active Slot)
        item {
            SectionHeader(title = "Overview")
            OverviewCard(sys = sys, codename = codename)
        }

        // 4. Security Card
        item {
            SectionHeader(title = "Security")
            SecurityCard(sys = sys)
        }

        // 5. Runtime & Features Card
        item {
            SectionHeader(title = "Runtime & features")
            RuntimeFeaturesCard(sys = sys)
        }

        // 6. Security Chip Card (StrongBox Keymaster)
        if (sys.hasStrongBox) {
            item {
                SectionHeader(title = "Security chip")
                SecurityChipCard()
            }
        }

        // 7. DRM Card (ClearKey CDM & Widevine)
        if (sys.drmSchemes.isNotEmpty()) {
            item {
                SectionHeader(title = "DRM")
                DrmCard(schemes = sys.drmSchemes)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun DeviceIdentityCard(
    sys: SystemInfo,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    displayTitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${sys.brand.replaceFirstChar { it.uppercaseChar() }} · ${sys.deviceCodename}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            SpecGridRow("Model", sys.model, "Product", sys.product, monoLeft = true, monoRight = true)
            Spacer(modifier = Modifier.height(12.dp))
            SpecGridRow(
                "Device",
                sys.deviceCodename,
                "Board",
                sys.board.ifBlank { sys.hardware.ifBlank { "Unknown" } },
                monoLeft = true,
                monoRight = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            SpecGridRow(
                "Manufacturer",
                sys.manufacturer.replaceFirstChar { it.uppercaseChar() },
                "Brand",
                sys.brand.replaceFirstChar { it.uppercaseChar() }
            )

            Spacer(modifier = Modifier.height(14.dp))
            MonospaceBox(label = "Radio / baseband", value = sys.radioVersion)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperatingSystemCard(
    sys: SystemInfo,
    codename: String,
    bitnessLabel: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AndroidSealBadge(
                    releaseNumber = sys.androidVersion,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Android ${sys.androidVersion}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = codename,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StateTag(
                            text = "API ${sys.sdkInt}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StateTag(
                            text = bitnessLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StateTag(
                            text = sys.buildType,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            if (!sys.osSkinName.isNullOrBlank()) {
                SpecGridRow(
                    "OS skin",
                    sys.osSkinName,
                    "Security patch",
                    sys.securityPatch
                )
            } else {
                SpecGridRow(
                    "Security patch",
                    sys.securityPatch,
                    "Build date",
                    sys.buildDate.ifBlank { "Unknown" }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            SpecGridRow(
                "Build ID",
                sys.buildId,
                "Build date",
                sys.buildDate.ifBlank { "Unknown" },
                monoLeft = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            SpecGridRow(
                "Architecture",
                sys.architecture.ifBlank { "Unknown" },
                "Instruction sets",
                sys.instructionSets.ifBlank { "Unknown" },
                monoLeft = true,
                monoRight = true
            )

            Spacer(modifier = Modifier.height(14.dp))
            MonospaceBox(label = "Fingerprint", value = sys.fingerprint)
            Spacer(modifier = Modifier.height(10.dp))
            MonospaceBox(label = "Kernel", value = sys.kernelVersion)
        }
    }
}

/**
 * Custom scalloped Android seal emblem inspired by classic Android release badges,
 * styled strictly with the active Material 3 accent palette.
 */
@Composable
private fun AndroidSealBadge(
    releaseNumber: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val outerR = minOf(w, h) * 0.48f
            val innerR = outerR * 0.87f
            val teeth = 14

            val path = Path()
            val steps = teeth * 2
            for (i in 0 until steps) {
                val angle = (2.0 * PI * i / steps) - (PI / 2.0)
                val r = if (i % 2 == 0) outerR else innerR
                val x = center.x + (r * cos(angle)).toFloat()
                val y = center.y + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()

            // Outer scalloped seal
            drawPath(path = path, color = primaryContainer.copy(alpha = 0.72f))
            drawPath(
                path = path,
                color = primary.copy(alpha = 0.55f),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Inner instrument ring
            val coreR = outerR * 0.68f
            drawCircle(
                color = primary.copy(alpha = 0.14f),
                radius = coreR,
                center = center
            )

            // Subtle Android robot head silhouette centered in upper half
            val headW = coreR * 1.15f
            val headH = coreR * 0.9f
            val headLeft = center.x - headW / 2f
            val headTop = center.y - coreR * 0.58f

            // Antennae
            val antStroke = 1.8.dp.toPx()
            drawLine(
                color = primary,
                start = Offset(center.x - headW * 0.24f, headTop + headH * 0.14f),
                end = Offset(center.x - headW * 0.40f, headTop - headH * 0.16f),
                strokeWidth = antStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primary,
                start = Offset(center.x + headW * 0.24f, headTop + headH * 0.14f),
                end = Offset(center.x + headW * 0.40f, headTop - headH * 0.16f),
                strokeWidth = antStroke,
                cap = StrokeCap.Round
            )

            // Dome head arc
            drawArc(
                color = primary,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(headLeft, headTop),
                size = Size(headW, headH)
            )
        }

        Column(
            modifier = Modifier.padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = releaseNumber,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 16.sp
                ),
                fontWeight = FontWeight.Bold,
                color = onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OverviewCard(sys: SystemInfo, codename: String) {
    val initialLabel = remember(sys.firstApiLevel) {
        val api = sys.firstApiLevel ?: return@remember "Unknown"
        val ver = when (api) {
            24 -> "7.0"
            25 -> "7.1"
            26 -> "8.0"
            27 -> "8.1"
            28 -> "9"
            29 -> "10"
            30 -> "11"
            31 -> "12"
            32 -> "12L"
            33 -> "13"
            34 -> "14"
            35 -> "15"
            36 -> "16"
            37 -> "17"
            else -> "API $api"
        }
        "Android $ver (${BrandInfo.androidCodename(api)})"
    }

    TonalGroup {
        DataRow("Current release", "Android ${sys.androidVersion} ($codename)")
        DataRow("Initial release", initialLabel)
        DataRow(
            "Google Play system",
            sys.playSystemUpdate ?: "Unavailable",
            showDivider = true
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureStatusTile("Project Treble", sys.projectTreble, Modifier.weight(1f))
            FeatureStatusTile("Project Mainline", sys.projectMainline, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureStatusTile("Dynamic partitions", sys.dynamicPartitions, Modifier.weight(1f))
            FeatureStatusTile("Seamless updates", sys.seamlessUpdates, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (!sys.activeSlot.isNullOrBlank()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active slot",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StateTag(
                    text = "Slot ${sys.activeSlot}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun FeatureStatusTile(
    label: String,
    supported: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (supported) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val tint = if (supported) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
            contentDescription = if (supported) "Supported" else "Not supported",
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SecurityCard(sys: SystemInfo) {
    val bootColor = when (sys.verifiedBootState.lowercase()) {
        "green" -> MaterialTheme.colorScheme.primary
        "orange", "yellow" -> Color(0xFFD97706)
        "red" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val lockColor = when (sys.bootloaderLocked.lowercase()) {
        "locked" -> MaterialTheme.colorScheme.primary
        "unlocked" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SpecGridRow(
                "Verified boot",
                sys.verifiedBootState,
                "Bootloader",
                sys.bootloaderLocked,
                leftColor = bootColor,
                rightColor = lockColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            SpecGridRow(
                "SELinux",
                sys.seLinuxMode,
                "Encryption",
                sys.encryptionStatus
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (sys.rootDetected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sys.rootReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StateTag(
                    text = if (sys.rootDetected) "Rooted" else "Unrooted",
                    containerColor = if (sys.rootDetected) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    },
                    contentColor = if (sys.rootDetected) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@Composable
private fun RuntimeFeaturesCard(sys: SystemInfo) {
    TonalGroup {
        DataRow("Java VM", sys.javaVmVersion)
        DataRow("SSL / TLS", sys.sslVersion)
        DataRow("Emulator", if (sys.isEmulator) "Yes" else "No")
        DataRow("Language", sys.locale)
        DataRow("Time zone", sys.timeZone)
        DataRow(
            "USB debugging",
            if (sys.usbDebugging) "Enabled" else "Disabled",
            valueColor = if (sys.usbDebugging) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface
        )
        DataRow(
            "Developer options",
            if (sys.developerOptions) "Enabled" else "Disabled",
            valueColor = if (sys.developerOptions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        DataRow("Uptime", DeviceFormatters.formatDuration(sys.uptimeMs + sys.deepSleepMs))
        DataRow("Deep sleep", DeviceFormatters.formatDuration(sys.deepSleepMs), showDivider = false)
    }
}

@Composable
private fun SecurityChipCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "StrongBox Keymaster",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Dedicated hardware security chip present",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StateTag(
                text = "Hardware",
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun DrmCard(schemes: List<DrmSchemeInfo>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            schemes.forEachIndexed { index, scheme ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                DrmSchemeBlock(scheme = scheme)
            }
        }
    }
}

@Composable
private fun DrmSchemeBlock(scheme: DrmSchemeInfo) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (scheme.name == "Widevine") Icons.Rounded.Lock else Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = scheme.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!scheme.securityLevel.isNullOrBlank()) {
                val isL1 = scheme.securityLevel.equals("L1", ignoreCase = true)
                StateTag(
                    text = "Level ${scheme.securityLevel}",
                    containerColor = if (isL1) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (isL1) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SpecGridRow("Vendor", scheme.vendor, "Version", scheme.version)
        if (!scheme.algorithm.isNullOrBlank() || !scheme.systemId.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            SpecGridRow(
                "Algorithms",
                scheme.algorithm ?: "—",
                "System ID",
                scheme.systemId ?: "—",
                monoRight = true
            )
        }
        if (!scheme.maxHdcpLevel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Max HDCP level",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = scheme.maxHdcpLevel,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SpecGridRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
    monoLeft: Boolean = false,
    monoRight: Boolean = false,
    leftColor: Color = MaterialTheme.colorScheme.onSurface,
    rightColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = leftValue,
                style = if (monoLeft) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                },
                fontWeight = FontWeight.Medium,
                color = leftColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = rightValue,
                style = if (monoRight) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                },
                fontWeight = FontWeight.Medium,
                color = rightColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonospaceBox(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}
