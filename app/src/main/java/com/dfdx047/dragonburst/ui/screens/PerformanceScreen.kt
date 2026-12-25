package com.dfdx047.dragonburst.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.data.DisplayRates
import com.dfdx047.dragonburst.data.FrameMode
import com.dfdx047.dragonburst.data.GraphicsPreset
import com.dfdx047.dragonburst.data.InternalResolution
import com.dfdx047.dragonburst.data.ScreenFit
import com.dfdx047.dragonburst.data.frameMode
import com.dfdx047.dragonburst.data.matchingPreset
import com.dfdx047.dragonburst.data.recommendedPreset
import com.dfdx047.dragonburst.data.withFrameMode
import com.dfdx047.dragonburst.data.withPreset
import com.dfdx047.dragonburst.ui.LauncherViewModel
import com.dfdx047.dragonburst.ui.components.HelpButton
import com.dfdx047.dragonburst.ui.components.Level
import com.dfdx047.dragonburst.ui.components.Pill
import com.dfdx047.dragonburst.ui.components.SectionCard
import com.dfdx047.dragonburst.ui.components.SettingDropdown
import com.dfdx047.dragonburst.ui.components.SettingSegmented
import com.dfdx047.dragonburst.ui.components.SettingSlider
import com.dfdx047.dragonburst.ui.components.SettingSwitch
import com.dfdx047.dragonburst.ui.components.StatusLine
import com.dfdx047.dragonburst.ui.components.color
import kotlin.math.roundToInt

/**
 * Aba Desempenho / Graficos: presets, renderizador, FPS, ZeroFG v1.3.0, grade completa de
 * resolucoes (Tela, 360p-4K), proporcao (16:9 / Esticar / Ultrawide), efeitos e filtros.
 * Legendas enxutas + botao (?) com explicacao detalhada em cada opcao.
 */
@Composable
fun PerformanceScreen(vm: LauncherViewModel) {
    val c = vm.config
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ------------------------------------------------------- predefinicoes
        val recommended = remember { recommendedPreset() }
        val current = c.matchingPreset()
        val presetNames = mapOf(
            GraphicsPreset.MINIMUM to stringResource(R.string.preset_minimum),
            GraphicsPreset.LIGHT to stringResource(R.string.preset_light),
            GraphicsPreset.BALANCED to stringResource(R.string.preset_balanced),
            GraphicsPreset.HIGH to stringResource(R.string.preset_high),
            GraphicsPreset.ULTRA to stringResource(R.string.preset_ultra),
        )
        val presetDescs = mapOf(
            GraphicsPreset.MINIMUM to stringResource(R.string.preset_minimum_desc),
            GraphicsPreset.LIGHT to stringResource(R.string.preset_light_desc),
            GraphicsPreset.BALANCED to stringResource(R.string.preset_balanced_desc),
            GraphicsPreset.HIGH to stringResource(R.string.preset_high_desc),
            GraphicsPreset.ULTRA to stringResource(R.string.preset_ultra_desc),
        )
        val presetSocs = mapOf(
            GraphicsPreset.MINIMUM to stringResource(R.string.preset_minimum_socs),
            GraphicsPreset.LIGHT to stringResource(R.string.preset_light_socs),
            GraphicsPreset.BALANCED to stringResource(R.string.preset_balanced_socs),
            GraphicsPreset.HIGH to stringResource(R.string.preset_high_socs),
            GraphicsPreset.ULTRA to stringResource(R.string.preset_ultra_socs),
        )
        val presetHelps = mapOf(
            GraphicsPreset.MINIMUM to stringResource(R.string.preset_minimum_help),
            GraphicsPreset.LIGHT to stringResource(R.string.preset_light_help),
            GraphicsPreset.BALANCED to stringResource(R.string.preset_balanced_help),
            GraphicsPreset.HIGH to stringResource(R.string.preset_high_help),
            GraphicsPreset.ULTRA to stringResource(R.string.preset_ultra_help),
        )
        SectionCard(
            title = stringResource(R.string.preset_title),
            icon = Icons.Filled.Tune,
            helpLong = stringResource(R.string.preset_sub) + "\n\n" + stringResource(R.string.settings_saved_note),
        ) {
            GraphicsPreset.entries.forEach { p ->
                PresetCard(
                    name = presetNames.getValue(p),
                    desc = presetDescs.getValue(p),
                    socs = stringResource(R.string.preset_for, presetSocs.getValue(p)),
                    helpLong = presetHelps.getValue(p),
                    selected = current == p,
                    recommended = recommended == p,
                ) { vm.updateConfig { it.withPreset(p) } }
            }
            if (current != recommended) {
                OutlinedButton(onClick = { vm.updateConfig { it.withPreset(recommended) } }) {
                    Text(stringResource(R.string.preset_apply_recommended, presetNames.getValue(recommended)))
                }
            }
        }

        // ------------------------------------------------------------ desempenho
        SectionCard(stringResource(R.string.settings_performance), Icons.Filled.Speed) {
            SettingSegmented(
                title = stringResource(R.string.perf_renderer),
                subtitle = stringResource(R.string.perf_renderer_short),
                helpLong = stringResource(R.string.perf_renderer_sub) + "\n\n" +
                    stringResource(if (c.useRenut) R.string.perf_renderer_uses_renut else R.string.perf_renderer_uses_xenia),
                options = listOf(
                    "auto" to stringResource(R.string.perf_renderer_auto),
                    "renut" to "Renut",
                    "xenos" to "Xenia",
                ),
                selected = c.renderer,
                onSelect = { v -> vm.updateConfig { it.copy(renderer = v) } },
            )
            HorizontalDivider()

            val maxHz = remember { DisplayRates.maxRefreshHz(context) }
            val has120 = maxHz >= DisplayRates.MIN_120_HZ
            val modes = buildList {
                add(FrameMode.FPS30 to "30 FPS")
                add(FrameMode.FPS60 to "60 FPS")
                if (has120) {
                    add(FrameMode.FPS120_NATIVE to stringResource(R.string.perf_fps_120_native))
                }
            }
            SettingSegmented(
                title = stringResource(R.string.perf_frame_rate),
                subtitle = stringResource(R.string.perf_fps_short),
                helpLong = stringResource(R.string.perf_frame_rate_sub) +
                    if (!has120) "\n\n" + stringResource(R.string.perf_fps_120_unavailable, maxHz.roundToInt()) else "",
                options = modes,
                selected = c.frameMode,
                onSelect = { v -> vm.updateConfig { it.withFrameMode(v) } },
            )
            if (c.frameRate == 60) {
                SettingSwitch(
                    title = stringResource(R.string.perf_frameskip),
                    helpLong = stringResource(R.string.perf_frameskip_sub),
                    checked = c.frameskip,
                ) { on -> vm.updateConfig { it.copy(frameskip = on) } }
            }
            HorizontalDivider()

            // ZeroFG v1.3.0 (Frame Generation)
            SettingSegmented(
                title = stringResource(R.string.perf_zerofg),
                subtitle = stringResource(R.string.perf_zerofg_short),
                helpLong = stringResource(R.string.perf_zerofg_long),
                options = listOf(
                    "off" to stringResource(R.string.off),
                    "reallyzero" to stringResource(R.string.perf_zerofg_fast),
                    "zero" to stringResource(R.string.perf_zerofg_quality),
                ),
                selected = if (c.useRenut) c.zeroFgMode else "off",
                enabled = c.useRenut,
                onSelect = { v -> vm.updateConfig { it.copy(zeroFgMode = v) } },
            )
            if (!c.useRenut) {
                StatusLine(stringResource(R.string.perf_zerofg_renut_only), Level.INFO)
            } else if (c.zeroFgOn) {
                StatusLine(stringResource(R.string.perf_zerofg_active_note), Level.OK)
            }
            HorizontalDivider()

            // Grade completa de resolucoes: Tela, 360p, 480p, 540p, 720p, 900p, 1080p, 2K, 4K.
            val screenH = if (c.useRenut) ScreenFit.renutHeight(c.fitLetterbox) else ScreenFit.height(c.fitLetterbox)
            SettingSegmented(
                title = stringResource(R.string.settings_resolution),
                subtitle = stringResource(R.string.perf_res_short),
                helpLong = stringResource(R.string.perf_resolution_sub) + "\n\n" +
                    stringResource(if (c.useRenut) R.string.perf_resolution_renut else R.string.perf_resolution_no_1080) + "\n\n" +
                    stringResource(R.string.perf_resolution_mem),
                options = InternalResolution.entries.map { r ->
                    r to if (r == InternalResolution.SCREEN) stringResource(R.string.res_screen, screenH) else r.label
                },
                selected = c.resolution,
                onSelect = { v -> vm.updateConfig { it.copy(resolution = v) } },
            )
            when {
                c.resolution != InternalResolution.SCREEN && c.resolution.height < 720 -> StatusLine(
                    stringResource(R.string.perf_resolution_low, (c.resolution.pixelFactor * 100).roundToInt()),
                    Level.INFO,
                )
                c.resolution.height >= 1440 -> StatusLine(
                    stringResource(R.string.perf_resolution_high, c.resolution.scale * c.resolution.scale),
                    Level.WARN,
                )
            }
            if (c.resolution == InternalResolution.P2160) {
                StatusLine(stringResource(R.string.settings_resolution_warn), Level.WARN)
            }
            SettingSwitch(
                title = stringResource(R.string.settings_show_fps),
                checked = c.showFps,
            ) { on -> vm.updateConfig { it.copy(showFps = on) } }
        }

        // ------------------------------------------------------------- proporcao
        SectionCard(stringResource(R.string.settings_aspect), Icons.Filled.PhotoSizeSelectLarge) {
            val wide = DisplayRates.isWiderThan16x9(context) && c.useRenut
            SettingSegmented(
                title = stringResource(R.string.settings_aspect_mode),
                subtitle = stringResource(R.string.perf_aspect_short),
                helpLong = stringResource(R.string.perf_aspect_long),
                options = buildList {
                    add("original" to stringResource(R.string.aspect_original))
                    add("stretch" to stringResource(R.string.aspect_stretch))
                    if (wide) add("wide" to stringResource(R.string.aspect_widescreen))
                },
                selected = if (wide && c.widescreen) "wide" else if (c.letterbox) "original" else "stretch",
                onSelect = { v ->
                    vm.updateConfig {
                        if (v == "wide") it.copy(widescreen = true) else it.copy(letterbox = v == "original", widescreen = false)
                    }
                },
            )
        }

        // ------------------------------------------------------- efeitos do jogo
        SectionCard(
            title = stringResource(R.string.perf_effects_title),
            icon = Icons.Filled.BlurOn,
            subtitle = stringResource(R.string.perf_effects_short),
            helpLong = stringResource(R.string.perf_effects_sub),
        ) {
            SettingSwitch(
                title = stringResource(R.string.fx_dof),
                helpLong = stringResource(R.string.fx_dof_sub),
                checked = c.depthOfField,
            ) { on -> vm.updateConfig { it.copy(depthOfField = on) } }
            SettingSwitch(
                title = stringResource(R.string.fx_glow),
                helpLong = stringResource(R.string.fx_glow_sub),
                checked = c.glowBlur,
            ) { on -> vm.updateConfig { it.copy(glowBlur = on) } }
            SettingSwitch(
                title = stringResource(R.string.fx_motion_blur),
                helpLong = stringResource(R.string.fx_motion_blur_sub),
                checked = c.motionBlur,
            ) { on -> vm.updateConfig { it.copy(motionBlur = on) } }
            SettingSwitch(
                title = stringResource(R.string.fx_soft_filter),
                helpLong = stringResource(R.string.fx_soft_filter_sub),
                checked = c.softFilter,
            ) { on -> vm.updateConfig { it.copy(softFilter = on) } }
        }

        // ---------------------------------------------------------------- imagem
        SectionCard(stringResource(R.string.settings_image), Icons.Filled.Wallpaper) {
            SettingSegmented(
                title = stringResource(R.string.settings_filter),
                subtitle = stringResource(R.string.perf_filter_short),
                helpLong = stringResource(R.string.settings_filter_sub),
                options = listOf("bilinear" to "Bilinear", "cas" to "AMD CAS", "fsr" to "AMD FSR 1"),
                selected = c.presentEffect,
                onSelect = { v -> vm.updateConfig { it.copy(presentEffect = v) } },
            )
            if (c.presentEffect == "fsr") {
                SettingDropdown(
                    title = stringResource(R.string.settings_fsr_mode),
                    helpLong = stringResource(R.string.settings_fsr_mode_sub),
                    options = listOf(
                        "auto" to stringResource(R.string.fsr_native),
                        "quality" to stringResource(R.string.fsr_quality),
                        "balanced" to stringResource(R.string.fsr_balanced),
                        "performance" to stringResource(R.string.fsr_performance),
                        "ultra_performance" to stringResource(R.string.fsr_ultra),
                    ),
                    selected = c.fsrQuality,
                    onSelect = { v -> vm.updateConfig { it.copy(fsrQuality = v) } },
                )
                if (c.fsrQuality != "auto" && c.resolutionScale < 2) {
                    StatusLine(stringResource(R.string.settings_fsr_mode_no_effect), Level.INFO)
                }
                SettingSlider(
                    title = stringResource(R.string.settings_fsr_sharpness),
                    value = (2.0 - c.fsrSharpness).toFloat(),
                    range = 0f..2f,
                    label = { v -> "${(v / 2f * 100).roundToInt()}%" },
                ) { v -> vm.updateConfig { it.copy(fsrSharpness = (2.0 - v).coerceIn(0.0, 2.0)) } }
            }
            if (c.presentEffect == "cas") {
                SettingSlider(
                    title = stringResource(R.string.settings_cas_sharpness),
                    value = c.casSharpness.toFloat(),
                    range = 0f..1f,
                    label = { v -> "${(v * 100).roundToInt()}%" },
                ) { v -> vm.updateConfig { it.copy(casSharpness = v.toDouble()) } }
            }
            HorizontalDivider()
            SettingDropdown(
                title = stringResource(R.string.settings_aa),
                options = listOf(
                    "none" to stringResource(R.string.off),
                    "fxaa" to "FXAA",
                    "fxaa_extreme" to "FXAA Extreme",
                ),
                selected = c.fxaa,
                onSelect = { v -> vm.updateConfig { it.copy(fxaa = v) } },
            )
            SettingDropdown(
                title = stringResource(R.string.settings_aniso),
                options = listOf(-1 to stringResource(R.string.aniso_game), 1 to "1x", 2 to "2x", 3 to "4x", 4 to "8x", 5 to "16x"),
                selected = c.anisotropic,
                onSelect = { v -> vm.updateConfig { it.copy(anisotropic = v) } },
            )
        }
    }
}

@Composable
private fun PresetCard(
    name: String,
    desc: String,
    socs: String,
    helpLong: String,
    selected: Boolean,
    recommended: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (recommended) Pill(stringResource(R.string.preset_badge_recommended), Level.OK.color())
                HelpButton(name, helpLong)
            }
            Text(desc, style = MaterialTheme.typography.bodySmall)
            Text(socs, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}
