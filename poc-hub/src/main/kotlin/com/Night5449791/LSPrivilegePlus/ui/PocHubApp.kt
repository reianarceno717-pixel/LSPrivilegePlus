package com.Night5449791.LSPrivilegePlus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.Night5449791.LSPrivilegePlus.R
import com.Night5449791.LSPrivilegePlus.data.PoC
import com.Night5449791.LSPrivilegePlus.data.PocCatalog
import com.Night5449791.LSPrivilegePlus.data.Risk
import com.Night5449791.LSPrivilegePlus.shell.RootProvider
import com.Night5449791.LSPrivilegePlus.shell.ShizukuState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun PocHubApp(
    state: UiState,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onRun: (PoC, PoC.Preset) -> Unit,
    onCopyLogs: (String) -> Unit,
    onSelectManager: (String?) -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenUpdate: () -> Unit,
    onAutoJailChanged: (Boolean) -> Unit,
    languageTag: String,
    onLanguageSelected: (String) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    var logSheetVisible by remember { mutableStateOf(false) }
    var managerPickerVisible by remember { mutableStateOf(false) }
    var languagePickerVisible by remember { mutableStateOf(false) }
    var pendingPreset by remember { mutableStateOf<Pair<PoC, PoC.Preset>?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = stringResource(R.string.app_name),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxHeight()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .overScrollVertical()
                .scrollEndHaptic()
                .imePadding(),
            contentPadding = pageContentPadding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "status") {
                HubStatusCard(
                    state = state,
                    onAction = if (state.shizuku == ShizukuState.READY) onRefresh else onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "device") {
                DeviceInfoCard(state = state, modifier = Modifier.fillMaxWidth())
            }
            state.update?.let { release ->
                item(key = "update") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.tertiaryContainer,
                            contentColor = MiuixTheme.colorScheme.onTertiaryContainer,
                        ),
                        onClick = onOpenUpdate,
                    ) {
                        Text(
                            text = stringResource(R.string.update_available_title, release.tag),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.update_available_summary),
                            modifier = Modifier.padding(top = 4.dp),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
            item(key = "controls") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = stringResource(R.string.refresh_title),
                        summary = stringResource(R.string.refresh_summary),
                        onClick = onRefresh,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.log_title),
                        summary = stringResource(R.string.log_summary, state.logs.size),
                        onClick = { logSheetVisible = true },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.root_label),
                        summary = state.root?.selected?.let {
                            stringResource(
                                R.string.manager_summary_format,
                                providerLabel(it.provider),
                                it.packageName,
                            )
                        } ?: stringResource(R.string.root_auto),
                        onClick = { managerPickerVisible = true },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.language_title),
                        summary = when (languageTag) {
                            "en" -> stringResource(R.string.language_english)
                            "zh" -> stringResource(R.string.language_chinese)
                            else -> stringResource(R.string.language_system)
                        },
                        onClick = { languagePickerVisible = true },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.check_update_title),
                        summary = stringResource(R.string.check_update_summary),
                        onClick = onCheckUpdate,
                    )
                    SwitchPreference(
                        checked = state.autoJailEnabled,
                        onCheckedChange = onAutoJailChanged,
                        title = stringResource(R.string.auto_jail_title),
                        summary = if (state.autoJailStatus.isBlank()) {
                            stringResource(R.string.auto_jail_summary)
                        } else {
                            stringResource(R.string.auto_jail_status, state.autoJailStatus)
                        },
                    )
                }
            }
            item(key = "pocs-title") {
                SmallTitle(text = stringResource(R.string.poc_list_title))
            }
            items(PocCatalog.all, key = { it.id }) { poc ->
                PoCCard(
                    poc = poc,
                    state = state,
                    onRun = { preset ->
                        if (preset.danger) pendingPreset = poc to preset else onRun(poc, preset)
                    },
                    onRequestPermission = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "safety") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.errorContainer,
                        contentColor = MiuixTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.safety_notice),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        OverlayBottomSheet(
            show = logSheetVisible,
            title = stringResource(R.string.log_title),
            allowDismiss = true,
            onDismissRequest = { logSheetVisible = false },
            startAction = {
                IconButton(onClick = { onCopyLogs(state.logs.joinToString("\n")) }) {
                    Icon(
                        imageVector = MiuixIcons.Copy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            },
            endAction = {
                IconButton(onClick = { logSheetVisible = false }) {
                    Icon(
                        imageVector = MiuixIcons.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            },
            content = {
                LogPanel(
                    lines = state.logs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 520.dp)
                        .navigationBarsPadding(),
                )
            },
        )

        OverlayDialog(
            show = pendingPreset != null,
            title = stringResource(R.string.confirm_title),
            onDismissRequest = { pendingPreset = null },
            onDismissFinished = { pendingPreset = null },
            content = {
                Text(
                    text = stringResource(R.string.confirm_message),
                    modifier = Modifier.fillMaxWidth(),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.cancel),
                        onClick = { pendingPreset = null },
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    TextButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.action_confirm),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {
                            pendingPreset?.let { (poc, preset) -> onRun(poc, preset) }
                            pendingPreset = null
                        },
                    )
                }
            },
        )

        OverlayDialog(
            show = managerPickerVisible,
            title = stringResource(R.string.root_label),
            onDismissRequest = { managerPickerVisible = false },
            onDismissFinished = { managerPickerVisible = false },
            content = {
                TextButton(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    text = stringResource(R.string.root_auto),
                    onClick = {
                        onSelectManager(null)
                        managerPickerVisible = false
                    },
                )
                state.root?.candidates?.forEach { candidate ->
                    val label = providerLabel(candidate.provider)
                    val current = candidate.packageName == state.root.selectedPackage
                    TextButton(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        text = if (current) {
                            stringResource(R.string.manager_current_marker, label, candidate.packageName)
                        } else {
                            stringResource(R.string.manager_summary_format, label, candidate.packageName)
                        },
                        onClick = {
                            onSelectManager(candidate.packageName)
                            managerPickerVisible = false
                        },
                    )
                }
                if (state.root?.candidates.isNullOrEmpty()) {
                    Text(
                        text = stringResource(R.string.manager_picker_empty),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            },
        )

        OverlayDialog(
            show = languagePickerVisible,
            title = stringResource(R.string.language_title),
            onDismissRequest = { languagePickerVisible = false },
            onDismissFinished = { languagePickerVisible = false },
            content = {
                listOf("" to R.string.language_system).plus(
                    listOf("en" to R.string.language_english, "zh" to R.string.language_chinese),
                ).forEach { (tag, labelRes) ->
                    TextButton(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        text = stringResource(labelRes),
                        onClick = {
                            onLanguageSelected(tag)
                            languagePickerVisible = false
                        },
                    )
                }
            },
        )
    }
}

@Composable
private fun providerLabel(provider: RootProvider): String = stringResource(
    when (provider) {
        RootProvider.KERNELSU -> R.string.provider_kernelsu
        RootProvider.KERNELSU_NEXT -> R.string.provider_kernelsu_next
        RootProvider.APATCH -> R.string.provider_apatch
        RootProvider.MAGISK -> R.string.provider_magisk
    },
)

/** Same layout, padding and palette as LSPrivilegeUI.ActivationStatusCard. */
@Composable
private fun HubStatusCard(
    state: UiState,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = state.shizuku == ShizukuState.READY && state.runningId == null
    val permission = state.shizuku == ShizukuState.PERMISSION_REQUIRED
    val running = state.runningId != null
    val (backgroundColor, title, summary, icon) = when {
        running -> Quad(
            when {
                MiuixTheme.isDynamicColor -> MiuixTheme.colorScheme.tertiaryContainer
                isSystemInDarkTheme() -> Color(0xFF3E2F1B)
                else -> Color(0xFFFFF0DB)
            },
            stringResource(R.string.status_running_title),
            stringResource(R.string.running_format, state.runningPreset.orEmpty()),
            Icons.Rounded.ErrorOutline,
        )

        ready -> Quad(
            when {
                MiuixTheme.isDynamicColor -> MiuixTheme.colorScheme.secondaryContainer
                isSystemInDarkTheme() -> Color(0xFF1A3825)
                else -> Color(0xFFDFFAE4)
            },
            stringResource(R.string.status_ready_title),
            stringResource(R.string.status_ready_summary),
            Icons.Rounded.CheckCircleOutline,
        )

        permission -> Quad(
            when {
                MiuixTheme.isDynamicColor -> MiuixTheme.colorScheme.tertiaryContainer
                isSystemInDarkTheme() -> Color(0xFF3E2F1B)
                else -> Color(0xFFFFF0DB)
            },
            stringResource(R.string.status_permission_title),
            stringResource(R.string.shizuku_status_permission_required),
            Icons.Rounded.ErrorOutline,
        )

        else -> Quad(
            MiuixTheme.colorScheme.errorContainer,
            stringResource(R.string.status_missing_title),
            stringResource(R.string.shizuku_status_not_running),
            Icons.Rounded.RemoveCircleOutline,
        )
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = backgroundColor),
        onClick = onAction,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (MiuixTheme.isDynamicColor) {
                    MiuixTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                } else {
                    when (icon) {
                        Icons.Rounded.CheckCircleOutline -> Color(0xFF36D167)
                        Icons.Rounded.RemoveCircleOutline -> Color(0xFFF5A623)
                        else -> Color(0xFFF72727)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 27.dp, y = 31.dp)
                    .size(110.dp),
            )
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = 14.dp,
                    end = 120.dp,
                    bottom = 14.dp,
                ),
            ) {
                Text(text = title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(1.dp))
                Text(text = summary, fontSize = 15.sp)
            }
        }
    }
}

/** Same layout as LSPrivilegeUI.DeviceInfoCard. */
@Composable
private fun DeviceInfoCard(state: UiState, modifier: Modifier = Modifier) {
    val rootValue = state.root?.selected?.let {
        stringResource(R.string.manager_summary_format, providerLabel(it.provider), it.packageName)
    } ?: stringResource(R.string.root_missing)
    Card(modifier = modifier, insideMargin = PaddingValues(16.dp)) {
        SelectionContainer {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                DeviceInfoItem(stringResource(R.string.device_label), deviceDisplayName())
                DeviceInfoItem(stringResource(R.string.soc_label), socDisplayName())
                DeviceInfoItem(
                    stringResource(R.string.kernel_label),
                    System.getProperty("os.version").orEmpty(),
                )
                DeviceInfoItem(stringResource(R.string.root_label), rootValue)
            }
        }
    }
}

@Composable
private fun DeviceInfoItem(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.68f),
        )
    }
}

@Composable
private fun PoCCard(
    poc: PoC,
    state: UiState,
    onRun: (PoC.Preset) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier, insideMargin = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = poc.cve,
                modifier = Modifier.weight(1f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(8.dp))
            RiskTag(poc.risk)
        }
        Text(
            text = poc.title,
            modifier = Modifier.padding(top = 2.dp),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = poc.summary,
            modifier = Modifier.padding(top = 8.dp),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (poc.note.isNotBlank()) {
            Text(
                text = poc.note,
                modifier = Modifier.padding(top = 8.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = OverrideHighlight,
            )
        }
        val provider = state.root?.selected?.provider
        if (provider != null && !provider.supportsKsudLateLoad &&
            poc.presets.any { it.writesManagerFiles }
        ) {
            Text(
                text = stringResource(R.string.provider_unsupported_warning, providerLabel(provider)),
                modifier = Modifier.padding(top = 8.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onErrorContainer,
            )
        }
        poc.presets.firstOrNull()?.let { preset ->
            val running = state.runningId == poc.id && state.runningPreset == preset.key
            val enabled = state.runningId == null && state.shizuku == ShizukuState.READY
            Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                TextButton(
                    text = if (running) {
                        stringResource(R.string.action_running)
                    } else {
                        stringResource(R.string.action_exploit_root)
                    },
                    enabled = enabled && !running,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = { onRun(preset) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!enabled) {
                    Box(modifier = Modifier.matchParentSize().clickable { onRequestPermission() })
                }
            }
        }
        val results = state.results.filterKeys { it.startsWith(poc.cve) }
        if (results.isNotEmpty()) {
            val context = LocalContext.current
            Text(
                text = results.entries.joinToString("\n") { (key, value) ->
                    context.getString(R.string.poc_result_format, key.substringAfterLast('/'), value)
                },
                modifier = Modifier.padding(top = 12.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun RiskTag(risk: Risk) {
    val (container, content, label) = when (risk) {
        Risk.LOW -> Triple(
            MiuixTheme.colorScheme.secondaryContainer,
            MiuixTheme.colorScheme.onSecondaryContainer,
            R.string.risk_low,
        )

        Risk.MEDIUM -> Triple(
            MiuixTheme.colorScheme.tertiaryContainer,
            MiuixTheme.colorScheme.onTertiaryContainer,
            R.string.risk_medium,
        )

        Risk.HIGH -> Triple(
            MiuixTheme.colorScheme.tertiaryContainer,
            MiuixTheme.colorScheme.onTertiaryContainer,
            R.string.risk_high,
        )

        Risk.DANGEROUS -> Triple(
            MiuixTheme.colorScheme.errorContainer,
            MiuixTheme.colorScheme.onErrorContainer,
            R.string.risk_dangerous,
        )
    }
    Card(
        colors = CardDefaults.defaultColors(color = container, contentColor = content),
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = stringResource(label),
            style = MiuixTheme.textStyles.footnote1,
            color = content,
        )
    }
}

/** Same log panel as LSPrivilegeUI.LogPanel. */
@Composable
private fun LogPanel(lines: List<String>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.scrollToItem(lines.lastIndex)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B1220))
            .padding(12.dp),
    ) {
        SelectionContainer {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
            ) {
                items(lines.takeLast(120)) { line ->
                    Text(
                        text = line.trimEnd('\r', '\n'),
                        color = logColor(line),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

/** Same resolution as LSPrivilege's AndroidLSPrivilegeRepository.resolveDeviceName(). */
private fun deviceDisplayName(): String {
    val manufacturer = android.os.Build.MANUFACTURER.orEmpty()
    val marketName = when (manufacturer.lowercase(Locale.ROOT)) {
        "xiaomi" -> firstValidProperty("ro.product.marketname")
        "oppo", "oneplus", "realme", "oplus" -> firstValidProperty(
            "ro.vendor.oplus.market.name",
            "ro.vendor.oplus.market.enname",
        )

        "vivo" -> firstValidProperty("ro.vivo.market.name")
        "honor", "huawei" -> firstValidProperty("ro.config.marketing_name")
        "zte", "nubia" -> firstValidProperty("ro.vendor.product.ztename")
        else -> null
    }
    return marketName ?: listOfNotNull(
        manufacturer,
        android.os.Build.BRAND.orEmpty().takeIf { !it.equals(manufacturer, true) },
        android.os.Build.MODEL.orEmpty(),
    ).filter { it.isNotBlank() }.joinToString(" ")
}

/** Same resolution as LSPrivilege's AndroidLSPrivilegeRepository.resolveSocName(). */
private fun socDisplayName(): String = listOf(
    systemProperty("ro.soc.manufacturer"),
    systemProperty("ro.soc.model"),
).mapNotNull(::validName).joinToString(" ").ifBlank { "unknown" }

private fun firstValidProperty(vararg keys: String): String? =
    keys.asSequence().firstNotNullOfOrNull { validName(systemProperty(it)) }

private fun validName(value: String?): String? = value?.trim()?.takeIf {
    it.isNotEmpty() && !it.contains("unknown", true) && !it.contains("null", true)
}

@Suppress("PrivateApi")
private fun systemProperty(key: String): String = try {
    val properties = Class.forName("android.os.SystemProperties")
    properties.getMethod("get", String::class.java).invoke(null, key) as? String ?: ""
} catch (_: Throwable) {
    ""
}

private fun logColor(line: String): Color {
    val trimmed = line.trimStart()
    return when {
        trimmed.startsWith("[!]") || trimmed.startsWith("[hub]") -> Color(0xFFFF6B6B)
        trimmed.startsWith("[+]") || "OK" in line -> Color(0xFF5FD68A)
        "[*]" in trimmed -> Color(0xFFFFC94D)
        trimmed.startsWith("[i]") -> Color(0xFF60A5FA)
        else -> Color(0xFFD1D5DB)
    }
}

private val OverrideHighlight = Color(0xFFF5A623)

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/** Copied from LSPrivilegeUI.pageContentPadding: same margins and max width. */
@Composable
internal fun pageContentPadding(
    scaffoldPadding: PaddingValues,
    top: Dp = 8.dp,
    bottom: Dp = 12.dp,
    horizontalMin: Dp = 12.dp,
): PaddingValues {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val horizontal = ((windowWidth - 800.dp) / 2).coerceAtLeast(horizontalMin)
    return PaddingValues(
        start = horizontal,
        end = horizontal,
        top = scaffoldPadding.calculateTopPadding() + top,
        bottom = scaffoldPadding.calculateBottomPadding() + bottom,
    )
}
