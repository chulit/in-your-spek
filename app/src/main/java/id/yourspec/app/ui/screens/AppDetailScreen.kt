package id.yourspec.app.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import id.yourspec.app.data.datasource.AppComponentInfo
import id.yourspec.app.data.datasource.AppDetailDataSource
import id.yourspec.app.data.datasource.AppDetailInfo
import id.yourspec.app.data.datasource.PermStatus
import id.yourspec.app.data.util.BrandInfo
import id.yourspec.app.data.util.DeviceFormatters
import id.yourspec.app.ui.components.AppIcon
import id.yourspec.app.ui.components.DataRow
import id.yourspec.app.ui.components.StateTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppDetailSubView { OVERVIEW, COMPONENTS, MANIFEST }

@Composable
fun AppDetailScreen(
    packageName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var subView by remember { mutableStateOf(AppDetailSubView.OVERVIEW) }

    BackHandler(enabled = subView != AppDetailSubView.OVERVIEW) {
        subView = AppDetailSubView.OVERVIEW
    }

    val detail by produceState<AppDetailInfo?>(initialValue = null, key1 = packageName) {
        value = withContext(Dispatchers.IO) {
            AppDetailDataSource(context).loadDetail(packageName)
        }
    }

    val info = detail
    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.5.dp)
        }
        return
    }

    when (subView) {
        AppDetailSubView.OVERVIEW -> AppDetailOverview(
            info = info,
            onBack = onBack,
            onOpenComponents = { subView = AppDetailSubView.COMPONENTS },
            onOpenManifest = { subView = AppDetailSubView.MANIFEST }
        )
        AppDetailSubView.COMPONENTS -> AppComponentsView(
            info = info,
            onBack = { subView = AppDetailSubView.OVERVIEW }
        )
        AppDetailSubView.MANIFEST -> AppManifestView(
            info = info,
            onBack = { subView = AppDetailSubView.OVERVIEW }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppDetailOverview(
    info: AppDetailInfo,
    onBack: () -> Unit,
    onOpenComponents: () -> Unit,
    onOpenManifest: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var permFilter by remember { mutableStateOf<PermStatus?>(null) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()) }
    val installedStr = remember(info.installedAtMs) { dateFormat.format(Date(info.installedAtMs)) }
    val updatedStr = remember(info.updatedAtMs) { dateFormat.format(Date(info.updatedAtMs)) }

    val filteredPerms = remember(info.permissions, permFilter) {
        if (permFilter == null) info.permissions else info.permissions.filter { it.status == permFilter }
    }

    val totalBytes = (info.appBytes + info.dataBytes + info.cacheBytes).coerceAtLeast(1L)
    val appFrac = (info.appBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    val dataFrac = (info.dataBytes.toFloat() / totalBytes).coerceIn(0f, 1f - appFrac)

    Column(modifier = Modifier.fillMaxSize()) {
        // Inline header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            AppIcon(packageName = info.packageName, appLabel = info.label, size = 40.dp, shape = RoundedCornerShape(12.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = info.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", info.packageName, null)
                            }
                        )
                    }
                }
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "App info settings")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Action Pills (creative FlowRow!)
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val launchIntent = remember(info.packageName) {
                        context.packageManager.getLaunchIntentForPackage(info.packageName)
                    }
                    if (launchIntent != null) {
                        Button(
                            onClick = { runCatching { context.startActivity(launchIntent) } },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open")
                        }
                    }
                    DetailActionChip("Market", Icons.Rounded.Storefront) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${info.packageName}"))
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${info.packageName}"))
                                )
                            }
                        }
                    }
                    DetailActionChip("Manifest", Icons.Rounded.Code, onOpenManifest)
                    DetailActionChip(
                        "Components",
                        Icons.Rounded.Extension,
                        onOpenComponents
                    )
                    DetailActionChip("Extract APK", Icons.Rounded.Download) {
                        extractAndShareApk(context, info)
                    }
                    if (!info.isSystemApp) {
                        DetailActionChip("Uninstall", Icons.Rounded.DeleteOutline) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_DELETE, Uri.parse("package:${info.packageName}"))
                                )
                            }
                        }
                    }
                }
            }

            // Metadata card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DataRow("Version", "${info.versionName} (${info.versionCode})")
                        DataRow("Target SDK", "${info.targetSdk} (Android ${BrandInfo.androidCodename(info.targetSdk)})")
                        DataRow("Minimum SDK", "${info.minSdk} (Android ${BrandInfo.androidCodename(info.minSdk)})")
                        DataRow("Installer type", info.installerType)
                        DataRow("Installer", info.installerLabel)
                        DataRow("Installed", installedStr)
                        DataRow("Updated", updatedStr)
                        DataRow("UID", info.uid.toString(), monospace = true)
                        DataRow(
                            "Battery optimization",
                            if (info.batteryOptimized) "Yes" else "Unrestricted",
                            showDivider = false
                        )
                    }
                }
            }

            // Storage breakdown 3-segment card
            item {
                val dataColor = accent.copy(alpha = 0.58f)
                val cacheColor = MaterialTheme.colorScheme.surfaceVariant
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Storage",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = DeviceFormatters.formatBytes(totalBytes),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            drawRect(color = cacheColor, size = size)
                            val appW = size.width * appFrac
                            val dataW = size.width * dataFrac
                            if (appW > 0f) drawRect(color = accent, topLeft = Offset.Zero, size = Size(appW, size.height))
                            if (dataW > 0f) drawRect(color = dataColor, topLeft = Offset(appW, 0f), size = Size(dataW, size.height))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AppStorageDotRow(accent, "App", DeviceFormatters.formatBytes(info.appBytes))
                        AppStorageDotRow(dataColor, "Data", DeviceFormatters.formatBytes(info.dataBytes))
                        AppStorageDotRow(cacheColor, "Cache", DeviceFormatters.formatBytes(info.cacheBytes))
                    }
                }
            }

            // Permissions card with status filter chips
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Permissions (${info.permissions.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "✓ Allowed   ✕ Not allowed   ★ Special access",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = permFilter == null,
                                onClick = { permFilter = null },
                                label = { Text("All (${info.permissions.size})") }
                            )
                            FilterChip(
                                selected = permFilter == PermStatus.ALLOWED,
                                onClick = { permFilter = PermStatus.ALLOWED },
                                label = { Text("Allowed") }
                            )
                            FilterChip(
                                selected = permFilter == PermStatus.DENIED,
                                onClick = { permFilter = PermStatus.DENIED },
                                label = { Text("Denied") }
                            )
                            FilterChip(
                                selected = permFilter == PermStatus.SPECIAL,
                                onClick = { permFilter = PermStatus.SPECIAL },
                                label = { Text("Special") }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (filteredPerms.isEmpty()) {
                            Text(
                                text = "No permissions in this category.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                filteredPerms.forEach { perm ->
                                    val (icon, tint) = when (perm.status) {
                                        PermStatus.ALLOWED -> Icons.Rounded.Check to accent
                                        PermStatus.DENIED -> Icons.Rounded.Close to MaterialTheme.colorScheme.error
                                        PermStatus.SPECIAL -> Icons.Rounded.Star to Color(0xFFD97706)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = perm.status.name,
                                            tint = tint,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = perm.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = if (perm.status == PermStatus.SPECIAL) Color(0xFFD97706)
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = perm.rawName.substringAfterLast('.'),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AppComponentsView(info: AppDetailInfo, onBack: () -> Unit) {
    val context = LocalContext.current
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Activities (${info.activities.size})" to info.activities,
        "Services (${info.services.size})" to info.services,
        "Receivers (${info.receivers.size})" to info.receivers,
        "Providers (${info.providers.size})" to info.providers
    )
    val currentItems = tabs[tabIdx].second

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = info.label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        TabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, (label, _) ->
                Tab(
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx },
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = currentItems,
                key = { it.fullName },
                contentType = { "component" }
            ) { comp ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = comp.shortName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = comp.fullName,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (comp.isLauncher) {
                                    StateTag(
                                        text = "Launcher",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (comp.isExported) {
                                    StateTag(
                                        text = "Exported",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (tabIdx == 0 && comp.isExported) {
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent().apply {
                                                component = ComponentName(info.packageName, comp.fullName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(context, "Cannot launch activity", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppManifestView(info: AppDetailInfo, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val lines = remember(info.manifestXml, query) {
        val all = info.manifestXml.lines()
        if (query.isBlank()) all else all.filter { it.contains(query, ignoreCase = true) }
    }
    val tagColor = MaterialTheme.colorScheme.primary
    val attrColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search manifest") },
                leadingIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                },
                shape = RoundedCornerShape(50),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(
                items = lines,
                key = { idx, _ -> idx },
                contentType = { _, _ -> "manifest_line" }
            ) { _, line ->
                val styled = remember(line, tagColor, attrColor) {
                    buildAnnotatedString {
                        val trimmed = line.trimStart()
                        val indent = line.substringBefore(trimmed)
                        append(indent)
                        when {
                            trimmed.startsWith("<") -> {
                                val spaceIdx = trimmed.indexOf(' ')
                                if (spaceIdx > 0) {
                                    withStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold)) {
                                        append(trimmed.substring(0, spaceIdx))
                                    }
                                    withStyle(SpanStyle(color = attrColor)) {
                                        append(trimmed.substring(spaceIdx))
                                    }
                                } else {
                                    withStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold)) {
                                        append(trimmed)
                                    }
                                }
                            }
                            else -> withStyle(SpanStyle(color = attrColor)) { append(trimmed) }
                        }
                    }
                }
                Text(
                    text = styled,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun DetailActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, maxLines = 1)
    }
}

@Composable
private fun AppStorageDotRow(color: Color, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun extractAndShareApk(context: Context, info: AppDetailInfo) {
    val srcPath = info.sourceDir ?: run {
        Toast.makeText(context, "APK path unavailable", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val src = File(srcPath)
        val outDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
        val safeName = info.label.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dst = File(outDir, "${safeName}-${info.versionName}.apk")
        src.copyTo(dst, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dst)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export ${info.label} APK"))
    }.onFailure {
        Toast.makeText(context, "Failed to extract APK: ${it.message}", Toast.LENGTH_SHORT).show()
    }
}
