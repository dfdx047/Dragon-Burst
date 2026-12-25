@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.dfdx047.dragonburst.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.data.GpuAdvice
import com.dfdx047.dragonburst.data.GraphicsPreset
import com.dfdx047.dragonburst.data.recommendedPreset
import com.dfdx047.dragonburst.data.withPreset
import com.dfdx047.dragonburst.ui.screens.ControlsScreen
import com.dfdx047.dragonburst.ui.screens.DriversScreen
import com.dfdx047.dragonburst.ui.screens.HomeScreen
import com.dfdx047.dragonburst.ui.screens.MoreScreen
import com.dfdx047.dragonburst.ui.screens.MoreSection
import com.dfdx047.dragonburst.ui.screens.PerformanceScreen
import com.dfdx047.dragonburst.ui.theme.DfColors
import com.dfdx047.dragonburst.ui.theme.LogoStyle
import com.dfdx047.dragonburst.ui.components.formatBytes
import com.dfdx047.dragonburst.ui.components.gradientText
import kotlin.math.roundToInt

enum class LauncherTab(@StringRes val title: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Icons.Filled.Home),
    PERFORMANCE(R.string.tab_performance, Icons.Filled.Speed),
    CONTROLS(R.string.tab_controls, Icons.Filled.Gamepad),
    DRIVERS(R.string.tab_drivers, Icons.Filled.Memory),
    MORE(R.string.tab_more, Icons.Filled.MoreHoriz),
}

@Composable
fun LauncherApp(vm: LauncherViewModel) {
    var tab by rememberSaveable { mutableStateOfTab() }
    var moreSection by rememberSaveable { androidx.compose.runtime.mutableStateOf<MoreSection?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    fun selectTab(next: LauncherTab) {
        if (next == LauncherTab.MORE && tab == LauncherTab.MORE) {
            moreSection = null
        } else {
            tab = next
        }
    }

    LaunchedEffect(vm.message) {
        val m = vm.message ?: return@LaunchedEffect
        snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
        vm.message = null
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { inner ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Barra enxuta de 5 abas em baixo, adaptada a retrato e paisagem sem texto cortado.
            val wide = maxWidth > maxHeight && maxWidth >= 600.dp
            Column(Modifier.fillMaxSize()) {
                if (!wide) Header()
                BusyBar(vm.busy)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    TabContent(
                        tab = tab,
                        moreSection = moreSection,
                        vm = vm,
                        onSelectMore = { moreSection = it },
                        goTo = ::selectTab,
                        openAchievements = {
                            moreSection = MoreSection.ACHIEVEMENTS
                            tab = LauncherTab.MORE
                        },
                    )
                }
                BottomTabs(tab, wide = wide, onSelect = ::selectTab)
            }
        }
    }

    if (vm.showGpuNotice) GpuNotice(vm, openTab = ::selectTab)
    else if (vm.showScreenResNotice) ScreenResNotice(vm)
    if (vm.showGpuLost) GpuLostDialog(vm, openTab = ::selectTab)
    else if (vm.renutCrashes > 0) RenutCrashDialog(vm, openTab = ::selectTab)
    if (vm.showUpdateDialog) UpdateDialog(vm)
}

private fun mutableStateOfTab() = androidx.compose.runtime.mutableStateOf(LauncherTab.HOME)

@Composable
private fun Header() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(DfColors.Night, DfColors.Royal, DfColors.Panel)),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_launcher_foreground),
            null,
            tint = androidx.compose.ui.graphics.Color.Unspecified,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                "DRAGON BURST",
                style = LogoStyle,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.gradientText(Brush.verticalGradient(listOf(DfColors.Gold, DfColors.Ember))),
            )
            Text(
                stringResource(R.string.header_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = DfColors.Cream,
            )
        }
    }
}

/**
 * Barra enxuta de 5 abas em baixo: cabe inteira na largura tanto em retrato quanto em paisagem,
 * sem rolagem horizontal e sem cortar os nomes.
 */
@Composable
private fun BottomTabs(selected: LauncherTab, wide: Boolean, onSelect: (LauncherTab) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainer, tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainer)))
                .padding(horizontal = 4.dp, vertical = if (wide) 4.dp else 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LauncherTab.entries.forEach { t ->
                BottomTab(t, t == selected, wide, Modifier.weight(1f)) { onSelect(t) }
            }
        }
    }
}

@Composable
private fun BottomTab(tab: LauncherTab, selected: Boolean, wide: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    if (wide) {
        Row(
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) scheme.secondaryContainer else Color.Transparent)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(tab.icon, null, tint = if (selected) DfColors.Gold else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(tab.title),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.sp),
                color = if (selected) DfColors.Gold else scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    } else {
        Column(
            modifier
                .clip(RoundedCornerShape(14.dp))
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) scheme.secondaryContainer else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Icon(tab.icon, null, tint = if (selected) DfColors.Gold else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            Text(
                stringResource(tab.title),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.sp),
                color = if (selected) DfColors.Gold else scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun BusyBar(busy: Busy?) {
    if (busy == null) return
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(busy.label) + if (busy.detail.isNotEmpty()) " · ${busy.detail}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.heightIn(min = 4.dp))
        if (busy.progress != null) {
            LinearProgressIndicator(progress = { busy.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TabContent(
    tab: LauncherTab,
    moreSection: MoreSection?,
    vm: LauncherViewModel,
    onSelectMore: (MoreSection?) -> Unit,
    goTo: (LauncherTab) -> Unit,
    openAchievements: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            LauncherTab.HOME -> HomeScreen(vm, goTo, openAchievements)
            LauncherTab.PERFORMANCE -> PerformanceScreen(vm)
            LauncherTab.CONTROLS -> ControlsScreen(vm)
            LauncherTab.DRIVERS -> DriversScreen(vm)
            LauncherTab.MORE -> MoreScreen(vm, moreSection, onSelectMore)
        }
    }
}

/**
 * Primeiro arranque (e pelo Sobre): a GPU deste aparelho, a predefinicao sugerida e o driver
 * pelo que o do sistema tem (GpuAdvice). Aceitar aplica a predefinicao; Escolher eu mesmo abre
 * a aba Desempenho. Fechar marca-o como visto.
 */
@Composable
private fun GpuNotice(vm: LauncherViewModel, openTab: (LauncherTab) -> Unit) {
    val context = LocalContext.current
    val preset = remember { recommendedPreset() }
    val device = remember { GpuAdvice.deviceLabel() }
    val driver = remember { GpuAdvice.driver(context) }
    val vulkan = remember { GpuAdvice.vulkanLabel(GpuAdvice.systemVulkanVersion(context)) }
    val presetName = stringResource(
        when (preset) {
            GraphicsPreset.MINIMUM -> R.string.preset_minimum
            GraphicsPreset.LIGHT -> R.string.preset_light
            GraphicsPreset.BALANCED -> R.string.preset_balanced
            GraphicsPreset.HIGH -> R.string.preset_high
            GraphicsPreset.ULTRA -> R.string.preset_ultra
        },
    )
    val presetDesc = stringResource(
        when (preset) {
            GraphicsPreset.MINIMUM -> R.string.preset_minimum_desc
            GraphicsPreset.LIGHT -> R.string.preset_light_desc
            GraphicsPreset.BALANCED -> R.string.preset_balanced_desc
            GraphicsPreset.HIGH -> R.string.preset_high_desc
            GraphicsPreset.ULTRA -> R.string.preset_ultra_desc
        },
    )
    val driverText = when (driver) {
        GpuAdvice.Driver.SYSTEM -> stringResource(R.string.gpu_first_driver_system, vulkan)
        GpuAdvice.Driver.TURNIP_NEEDED -> stringResource(R.string.gpu_first_driver_turnip, vulkan)
        GpuAdvice.Driver.NOT_ADRENO -> stringResource(R.string.gpu_first_driver_other)
    }
    AlertDialog(
        onDismissRequest = { vm.dismissGpuNotice() },
        icon = { Icon(Icons.Filled.Memory, null) },
        title = { Text(stringResource(R.string.gpu_notice_title)) },
        text = {
            Text(
                listOf(
                    stringResource(R.string.gpu_first_device, device),
                    stringResource(R.string.gpu_first_suggest, presetName, presetDesc),
                    driverText,
                    stringResource(R.string.gpu_first_footer),
                ).joinToString("\n\n"),
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                vm.updateConfig { it.withPreset(preset) }
                vm.dismissGpuNotice()
                if (driver == GpuAdvice.Driver.TURNIP_NEEDED) openTab(LauncherTab.DRIVERS)
            }) { Text(stringResource(R.string.gpu_first_accept)) }
        },
        dismissButton = {
            TextButton(onClick = {
                vm.dismissGpuNotice()
                openTab(LauncherTab.PERFORMANCE)
            }) { Text(stringResource(R.string.gpu_first_choose)) }
        },
    )
}

/** Tela pequena: desenhar na altura que a imagem ocupa (LauncherViewModel.showScreenResNotice). */
@Composable
private fun ScreenResNotice(vm: LauncherViewModel) {
    val fit = com.dfdx047.dragonburst.data.ScreenFit
    val h = fit.height(vm.config.fitLetterbox)
    // A altura em que fica desenhado: a do Renut e a mais perto das suas (405 -> 360), o Xenia faz a exata.
    val drawn = if (vm.config.useRenut) fit.renutHeight(vm.config.fitLetterbox) else h
    AlertDialog(
        onDismissRequest = { vm.answerScreenResNotice(false) },
        icon = { Icon(Icons.Filled.Memory, null) },
        title = { Text(stringResource(R.string.screen_res_title)) },
        text = { Text(stringResource(R.string.screen_res_text, h, drawn)) },
        confirmButton = {
            TextButton(onClick = { vm.answerScreenResNotice(true) }) { Text(stringResource(R.string.screen_res_use, drawn)) }
        },
        dismissButton = {
            TextButton(onClick = { vm.answerScreenResNotice(false) }) { Text(stringResource(R.string.screen_res_keep)) }
        },
    )
}

/**
 * O Renut fechou o jogo (RenutCrash): pede os logs (Exportar logs, issues) e, do 2.o crash seguido em diante, pergunta se
 * o jogador quer o Xenia por agora. Nunca troca sozinho.
 */
@Composable
private fun RenutCrashDialog(vm: LauncherViewModel, openTab: (LauncherTab) -> Unit) {
    val context = LocalContext.current
    val reason = vm.renutCrashReason
    val turnipFailed = "turnip-load-failed" in reason
    val cleanReason = reason.replace("turnip-load-failed", "").trim()
    val unsupported = reason.isNotEmpty()
    val ask = vm.renutCrashes >= 2 || unsupported
    val issues = com.dfdx047.dragonburst.DragonBurstApp.GITHUB_URL + "/issues"
    AlertDialog(
        onDismissRequest = { vm.answerRenutCrash(false) },
        icon = { Icon(Icons.Filled.Memory, null) },
        title = { Text(stringResource(R.string.renut_crash_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.renut_crash_text))
                if (turnipFailed) {
                    Text(
                        stringResource(R.string.renut_crash_turnip_failed),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (cleanReason.isNotEmpty()) Text(stringResource(R.string.renut_crash_reason, cleanReason))
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(issues, style = MaterialTheme.typography.bodySmall)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (turnipFailed || (unsupported && vm.isAdreno)) {
                        androidx.compose.material3.OutlinedButton(onClick = {
                            vm.answerRenutCrash(false)
                            openTab(LauncherTab.DRIVERS)
                        }) { Text(stringResource(R.string.renut_crash_open_drivers)) }
                    }
                    androidx.compose.material3.OutlinedButton(onClick = { vm.exportLogs(context) }, enabled = vm.busy == null) {
                        Text(stringResource(R.string.export_logs))
                    }
                    androidx.compose.material3.OutlinedButton(onClick = {
                        try {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(issues)),
                            )
                        } catch (_: Exception) {
                        }
                    }) { Text(stringResource(R.string.renut_crash_issues)) }
                }
                if (ask) {
                    Text(
                        if (unsupported && vm.renutCrashes < 2) stringResource(R.string.renut_crash_ask_unsupported)
                        else stringResource(R.string.renut_crash_ask, vm.renutCrashes),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            if (ask) TextButton(onClick = { vm.answerRenutCrash(true) }) { Text(stringResource(R.string.renut_crash_use_xenia)) }
            else TextButton(onClick = { vm.answerRenutCrash(false) }) { Text(stringResource(R.string.renut_crash_close)) }
        },
        dismissButton = {
            if (ask) TextButton(onClick = { vm.answerRenutCrash(false) }) { Text(stringResource(R.string.renut_crash_keep)) }
        },
    )
}

/** O jogo perdeu a GPU (SDK 0188) e voltou aqui em vez de fechar. */
@Composable
private fun GpuLostDialog(vm: LauncherViewModel, openTab: (LauncherTab) -> Unit) {
    // Trocar de driver so e conselho nas Adreno (Turnip); nas outras GPUs o que ha para mexer sao os graficos.
    val adreno = vm.isAdreno
    AlertDialog(
        onDismissRequest = { vm.dismissGpuLost() },
        icon = { Icon(Icons.Filled.Memory, null) },
        title = { Text(stringResource(R.string.gpu_lost_title)) },
        text = { Text(stringResource(if (adreno) R.string.gpu_lost_text else R.string.gpu_lost_text_other)) },
        confirmButton = {
            TextButton(onClick = { vm.dismissGpuLost() }) { Text(stringResource(R.string.gpu_lost_ok)) }
        },
        dismissButton = {
            TextButton(onClick = {
                vm.dismissGpuLost()
                openTab(if (adreno) LauncherTab.DRIVERS else LauncherTab.PERFORMANCE)
            }) { Text(stringResource(if (adreno) R.string.tab_drivers else R.string.tab_performance)) }
        },
    )
}

@Composable
private fun UpdateDialog(vm: LauncherViewModel) {
    val info = vm.updateInfo ?: return
    val context = LocalContext.current
    val initialLang = remember(info.version) {
        when (context.resources.configuration.locales[0].language.lowercase()) {
            "pt" -> "pt"
            "es" -> "es"
            else -> "en"
        }
    }
    var selectedLang by remember(info.version) { androidx.compose.runtime.mutableStateOf(initialLang) }
    val downloading = vm.updateDownloading

    AlertDialog(
        onDismissRequest = { vm.dismissUpdateDialog() },
        icon = { Icon(Icons.Filled.SystemUpdate, null, tint = DfColors.Gold) },
        title = { Text(stringResource(R.string.update_title, info.version)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val sizePart = if (info.apkSize > 0) " · ${formatBytes(info.apkSize)}" else ""
                Text(
                    stringResource(
                        R.string.update_version_transition,
                        com.dfdx047.dragonburst.BuildConfig.VERSION_NAME,
                        info.version,
                    ) + sizePart,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                // Seletores rapidos de idioma (PT · EN · ES) para ler o changelog nos 3 idiomas.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(R.string.update_changelog),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 6.dp),
                    )
                    listOf("pt" to "PT", "en" to "EN", "es" to "ES").forEach { (code, label) ->
                        FilterChip(
                            selected = selectedLang == code,
                            onClick = { selectedLang = code },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                ) {
                    Text(
                        info.changelog(selectedLang).ifBlank { stringResource(R.string.update_no_changelog) },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
                if (downloading) {
                    val prog = vm.updateDownloadProgress
                    val pctText = if (prog != null) "${(prog * 100).roundToInt()}%" else ""
                    val bytesText = if (vm.updateTotalBytes > 0) {
                        "${formatBytes(vm.updateDownloadedBytes)} / ${formatBytes(vm.updateTotalBytes)}"
                    } else {
                        formatBytes(vm.updateDownloadedBytes)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.update_downloading_progress, bytesText, pctText),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (prog != null) {
                            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                vm.updateDownloadError?.let { err ->
                    Text(
                        stringResource(R.string.err_network, err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.downloadUpdate(context) },
                enabled = !downloading,
            ) {
                Text(stringResource(if (info.apkUrl != null) R.string.update_download_install else R.string.update_open_page))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { vm.skipUpdate() }, enabled = !downloading) {
                    Text(stringResource(R.string.update_skip))
                }
                TextButton(onClick = { vm.dismissUpdateDialog() }, enabled = !downloading) {
                    Text(stringResource(R.string.later))
                }
            }
        },
    )
}
