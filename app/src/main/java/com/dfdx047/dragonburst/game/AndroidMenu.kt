package com.dfdx047.dragonburst.game

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.achievements.AchievementEntry
import com.dfdx047.dragonburst.achievements.AchievementIconBox
import com.dfdx047.dragonburst.achievements.AchievementRepository
import com.dfdx047.dragonburst.achievements.AchievementSummary
import com.dfdx047.dragonburst.achievements.accentColor
import com.dfdx047.dragonburst.data.AppPaths
import com.dfdx047.dragonburst.data.ButtonBadge
import com.dfdx047.dragonburst.data.ControlStyle
import com.dfdx047.dragonburst.data.Directional
import com.dfdx047.dragonburst.data.DisplayRates
import com.dfdx047.dragonburst.data.FrameMode
import com.dfdx047.dragonburst.data.GameConfig
import com.dfdx047.dragonburst.data.InternalResolution
import com.dfdx047.dragonburst.data.ScreenFit
import com.dfdx047.dragonburst.data.LauncherPrefs
import com.dfdx047.dragonburst.data.TouchMode
import com.dfdx047.dragonburst.data.cvars
import com.dfdx047.dragonburst.data.frameMode
import com.dfdx047.dragonburst.data.withFrameMode
import com.dfdx047.dragonburst.ui.components.gradientText
import com.dfdx047.dragonburst.ui.theme.DfColors
import com.dfdx047.dragonburst.ui.theme.LogoStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Menu do jogo do Dragon Burst (Android): substitui o menu do PC (Back + Start / F1, que
 * no Android ja nao existe - patches/game/0004). Abre-se com Back + Start no comando, com
 * o botao de pausa ou com a engrenagem por cima do jogo, e usa-se igual por toque e por
 * comando: LB/RB mudam de aba, cima/baixo escolhem a linha, esquerda/direita mudam o
 * valor, A escolhe, B fecha. Cada mudanca vai logo para o jogo (cvars ao vivo) e fica no
 * burstlimit.toml; as que so valem depois de reiniciar dizem-no.
 */

// ------------------------------------------------------------------ linhas

sealed class MenuItem {
    abstract val label: String
    open val help: String? = null
    open val restart: Boolean = false
    val selectable: Boolean get() = this !is MHeader && this !is MInfo && this !is MAchievementProgress
}

class MHeader(override val label: String) : MenuItem()
class MInfo(override val label: String) : MenuItem()

class MAchievementProgress(
    override val label: String,
    val progress: Float,
) : MenuItem()

class MAchievementRow(
    val entry: AchievementEntry,
) : MenuItem() {
    override val label: String get() = entry.label
    override val help: String? get() = entry.description.ifBlank { null }
}

class MToggle(
    override val label: String,
    override val help: String?,
    val value: Boolean,
    override val restart: Boolean = false,
    val onSet: (Boolean) -> Unit,
) : MenuItem()

class MChoice(
    override val label: String,
    override val help: String?,
    val options: List<String>,
    val index: Int,
    override val restart: Boolean = false,
    val onSet: (Int) -> Unit,
) : MenuItem()

/** Valor numerico em passos (esquerda/direita), mostrado ja formatado. */
class MStep(
    override val label: String,
    override val help: String?,
    val text: String,
    val onStep: (Int) -> Unit,
) : MenuItem()

class MAction(
    override val label: String,
    override val help: String?,
    val actionText: String,
    val danger: Boolean = false,
    val run: () -> Unit,
) : MenuItem()

// --------------------------------------------------------------- navegacao

/** Estado da navegacao (aba, linha) e o que fazem as teclas do comando. */
class MenuController {
    var tab by mutableIntStateOf(0)
    var row by mutableIntStateOf(-1)
    var tabCount = 1
    var items: List<MenuItem> = emptyList()
    var onClose: () -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private var heldDir = 0
    private val repeat = object : Runnable {
        override fun run() {
            if (heldDir == 0) return
            direction(heldDir)
            main.postDelayed(this, REPEAT_MS)
        }
    }

    fun sound(s: Int) = NativeGameState.menuSound(s)

    fun open(tabIndex: Int) {
        tab = tabIndex.coerceIn(0, (tabCount - 1).coerceAtLeast(0))
        row = -1
        sound(NativeGameState.SOUND_OPEN)
    }

    fun ensureRow() {
        if (items.getOrNull(row)?.selectable != true) {
            row = items.indexOfFirst { it.selectable }
        }
    }

    fun selectTab(i: Int) {
        if (i == tab) return
        tab = i
        row = -1
        sound(NativeGameState.SOUND_MOVE)
    }

    private fun changeTab(d: Int) = selectTab((tab + d + tabCount) % tabCount)

    private fun move(d: Int) {
        var i = row
        while (true) {
            i += d
            if (i < 0 || i >= items.size) return
            if (items[i].selectable) {
                row = i
                sound(NativeGameState.SOUND_MOVE)
                return
            }
        }
    }

    fun adjust(d: Int) {
        when (val it = items.getOrNull(row)) {
            is MToggle -> it.onSet(!it.value)
            is MChoice -> if (it.options.isNotEmpty()) it.onSet((it.index + d + it.options.size) % it.options.size)
            is MStep -> it.onStep(d)
            else -> return
        }
        sound(NativeGameState.SOUND_CONFIRM)
    }

    fun activate() {
        when (val it = items.getOrNull(row)) {
            is MAction -> {
                sound(NativeGameState.SOUND_CONFIRM)
                it.run()
            }
            is MToggle, is MChoice -> adjust(1)
            else -> Unit
        }
    }

    private fun direction(d: Int) {
        when (d) {
            DIR_UP -> move(-1)
            DIR_DOWN -> move(1)
            DIR_LEFT -> adjust(-1)
            DIR_RIGHT -> adjust(1)
        }
    }

    /** Tecla premida com o menu aberto. Devolve true se a consumiu. */
    fun onKeyDown(code: Int): Boolean {
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> direction(DIR_UP)
            KeyEvent.KEYCODE_DPAD_DOWN -> direction(DIR_DOWN)
            KeyEvent.KEYCODE_DPAD_LEFT -> direction(DIR_LEFT)
            KeyEvent.KEYCODE_DPAD_RIGHT -> direction(DIR_RIGHT)
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2 -> changeTab(-1)
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2 -> changeTab(1)
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> activate()
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_START -> close()
            else -> return KeyEvent.isGamepadButton(code)
        }
        return true
    }

    fun close() {
        stopRepeat()
        sound(NativeGameState.SOUND_CLOSE)
        onClose()
    }

    /** Analogico esquerdo / cruz (eixos HAT): com repeticao enquanto se segura. */
    fun onMotion(ev: MotionEvent) {
        val hx = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hy = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val sx = ev.getAxisValue(MotionEvent.AXIS_X)
        val sy = ev.getAxisValue(MotionEvent.AXIS_Y)
        val x = if (abs(hx) > 0.5f) hx else sx
        val y = if (abs(hy) > 0.5f) hy else sy
        val d = when {
            abs(y) >= 0.6f && abs(y) >= abs(x) -> if (y < 0) DIR_UP else DIR_DOWN
            abs(x) >= 0.6f -> if (x < 0) DIR_LEFT else DIR_RIGHT
            else -> 0
        }
        if (d == heldDir) return
        stopRepeat()
        heldDir = d
        if (d != 0) {
            direction(d)
            main.postDelayed(repeat, FIRST_REPEAT_MS)
        }
    }

    fun stopRepeat() {
        heldDir = 0
        main.removeCallbacks(repeat)
    }

    private companion object {
        const val DIR_UP = 1
        const val DIR_DOWN = 2
        const val DIR_LEFT = 3
        const val DIR_RIGHT = 4
        const val FIRST_REPEAT_MS = 380L
        const val REPEAT_MS = 120L
    }
}

// ------------------------------------------------------------------ opcoes

/** O que o menu mostra e muda: as opcoes do jogo (cvars) e as dos controles por toque. */
class MenuModel(private val context: Context, private val prefs: LauncherPrefs, private val actions: InGameActions) {
    private var cfg by mutableStateOf(GameConfig.load())
    /** Cvars ao vivo que o launcher nao guarda (camara livre, FOV...). */
    private val live = mutableStateMapOf<String, String>()
    private var touchMode by mutableStateOf(prefs.touchMode)
    private var directional by mutableStateOf(prefs.directional)
    private var style by mutableStateOf(prefs.controlStyle)
    private var badge by mutableStateOf(prefs.buttonBadge)
    private var opacity by mutableFloatStateOf(prefs.touchOpacity)
    private var haptics by mutableStateOf(prefs.touchHaptics)
    private var pauseMenus by mutableStateOf(prefs.pauseOnMenus)
    private var saves by mutableStateOf<List<String>>(emptyList())
    private var savePick by mutableIntStateOf(0)
    private var saveStatus by mutableStateOf<String?>(null)
    private var achievements by mutableStateOf(AchievementSummary(emptyList(), gameInstalled = true))
    private var confirmExit by mutableStateOf(false)

    private fun s(id: Int) = context.getString(id)
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    /** Ao abrir: le o que esta no jogo agora. */
    fun refresh() {
        cfg = GameConfig.load()
        for (k in LIVE_CVARS) live[k] = NativeGameState.getCvar(k)
        touchMode = prefs.touchMode
        directional = prefs.directional
        style = prefs.controlStyle
        badge = prefs.buttonBadge
        opacity = prefs.touchOpacity
        haptics = prefs.touchHaptics
        pauseMenus = prefs.pauseOnMenus
        refreshSaves()
        refreshAchievements()
        saveStatus = null
        confirmExit = false
        selfTestRefused = false
    }

    fun refreshAchievements() {
        val lang = context.resources.configuration.locales[0].language
        val snap = NativeGameState.achievementsSnapshot()
        achievements = AchievementRepository.loadLive(snap, lang)
    }

    private fun refreshSaves() {
        saves = (AppPaths.savesDir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".zip", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map { it.name }
        savePick = savePick.coerceIn(0, (saves.size - 1).coerceAtLeast(0))
    }

    private fun set(next: GameConfig, cvars: Map<String, String>) {
        cfg = next
        if (cvars.isNotEmpty()) NativeGameState.setCvars(cvars)
        try {
            GameConfig.save(next)
        } catch (_: Exception) {
        }
    }

    private fun setLive(name: String, value: String) {
        live[name] = value
        NativeGameState.setCvars(mapOf(name to value))
    }

    private fun appearance() = actions.applyAppearance()

    val tabs: List<String>
        get() = listOf(
            s(R.string.menu_tab_pause),
            s(R.string.settings_image),
            s(R.string.perf_effects_title),
            s(R.string.tab_game),
            s(R.string.tab_controls),
            s(R.string.saves_title),
            s(R.string.tab_achievements),
            s(R.string.menu_tab_system),
        )

    /** Indice da aba dos controles (a engrenagem abre nela). */
    val controlsTab = 4

    fun items(tab: Int): List<MenuItem> = when (tab) {
        0 -> pauseItems()
        1 -> imageItems()
        2 -> effectItems()
        3 -> gameItems()
        4 -> controlItems()
        5 -> saveItems()
        6 -> achievementItems()
        else -> systemItems()
    }

    private fun <T> choice(
        label: String, help: String?, options: List<Pair<T, String>>, current: T,
        restart: Boolean = false, onSet: (T) -> Unit,
    ): MChoice {
        val i = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
        return MChoice(label, help, options.map { it.second }, i, restart) { k -> onSet(options[k].first) }
    }

    private fun exitItem() = MAction(
        s(R.string.ingame_exit),
        s(R.string.menu_exit_help),
        if (confirmExit) s(R.string.menu_exit_confirm_action) else s(R.string.menu_exit_action),
        danger = true,
    ) {
        if (confirmExit) actions.exitToLauncher() else confirmExit = true
    }

    private fun pauseItems(): List<MenuItem> = listOf(
        MAction(s(R.string.ingame_resume), null, s(R.string.menu_go)) { actions.resume() },
        MHeader(s(R.string.menu_camera)),
        MToggle(s(R.string.menu_free_camera), s(R.string.menu_free_camera_help), live["free_camera"] == "true") { v ->
            setLive("free_camera", v.toString())
        },
        MToggle(s(R.string.menu_freeze), s(R.string.menu_freeze_help), live["freeze_game"] == "true") { v ->
            setLive("freeze_game", v.toString())
        },
        MHeader(s(R.string.menu_session)),
        exitItem(),
    )

    private fun pct(x: Double) = "${(x * 100).roundToInt()}%"

    /** O jogo desta sessao corre no Renut (pedido e o driver tinha o que ele precisa: renut_support.txt "ok"). */
    private val renutActive: Boolean
        get() = NativeGameState.getCvar("swordman_renderer") == "renut" && try {
            java.io.File(AppPaths.appDir, "renut_support.txt").readLines().firstOrNull()?.trim() == "ok"
        } catch (e: Exception) {
            false
        }

    private fun imageItems(): List<MenuItem> {
        val c = cfg
        val list = ArrayList<MenuItem>()
        // Renderizador (28/10): a escolha vale no proximo arranque; o Renut muda a resolucao ao vivo.
        val renut = renutActive
        list += choice(
            s(R.string.perf_renderer), s(if (renut) R.string.perf_renderer_now_renut else R.string.perf_renderer_now_xenia),
            listOf(
                "auto" to s(R.string.perf_renderer_auto),
                "renut" to "Renut",
                "xenos" to "Xenia",
            ),
            c.renderer, restart = true,
        ) { v -> set(c.copy(renderer = v), emptyMap()) }
        list += choice(
            s(R.string.settings_resolution), s(R.string.perf_res_short),
            InternalResolution.entries.map {
                it to if (it == InternalResolution.SCREEN) s(R.string.res_screen, if (renut) ScreenFit.renutHeight(c.fitLetterbox) else ScreenFit.height(c.fitLetterbox)) else it.label
            },
            c.resolution, restart = !renut,
        ) { v ->
            val n = c.copy(resolution = v)
            set(
                n,
                mapOf(
                    "draw_resolution_scale_x" to "${v.scale}",
                    "draw_resolution_scale_y" to "${v.scale}",
                    "draw_resolution_percent" to "${n.drawPercent}",
                    "sa2_render_height_handheld" to "${n.renutHeight}",
                ),
            )
        }
        // ZeroFG v1.3.0 (geracao de quadros por fluxo optico, ao vivo no Renut).
        if (renut) {
            list += choice(
                s(R.string.perf_zerofg), s(R.string.perf_zerofg_short),
                listOf(
                    "off" to s(R.string.off),
                    "reallyzero" to s(R.string.perf_zerofg_fast),
                    "zero" to s(R.string.perf_zerofg_quality),
                ),
                c.zeroFgMode,
            ) { v ->
                val n = c.copy(zeroFgMode = v)
                set(n, mapOf("swordman_zerofg_mode" to v))
                val wantedHz = if (n.frameMode.outputHz >= 120 || (n.zeroFgOn && n.frameRate >= 60 && DisplayRates.supports120(context))) 120 else 60
                actions.setDisplayRate(wantedHz)
            }
        }
        // 120 FPS nativo so aparece em telas de 120 Hz; a tela muda de modo ao vivo (GameActivity).
        val has120 = DisplayRates.supports120(context)
        val modes = buildList {
            add(FrameMode.FPS30 to "30 FPS")
            add(FrameMode.FPS60 to "60 FPS")
            if (has120) {
                add(FrameMode.FPS120_NATIVE to s(R.string.perf_fps_120_native))
            }
        }
        list += choice(
            s(R.string.perf_frame_rate), s(R.string.perf_fps_short), modes, c.frameMode,
        ) { v ->
            val n = c.withFrameMode(v)
            set(n, v.cvars())
            val wantedHz = if (v.outputHz >= 120 || (n.zeroFgOn && n.frameRate >= 60 && has120)) 120 else 60
            actions.setDisplayRate(wantedHz)
        }
        when {
            !has120 -> list += MInfo(s(R.string.perf_fps_120_unavailable, DisplayRates.maxRefreshHz(context).roundToInt()))
            c.frameMode == FrameMode.FPS120_NATIVE -> list += MInfo(s(R.string.perf_fps_120_native_note))
        }
        list += MToggle(s(R.string.settings_show_fps), null, c.showFps) { v ->
            set(c.copy(showFps = v), mapOf("debug_overlay" to v.toString()))
        }
        if (c.showFps) {
            list += choice(
                s(R.string.menu_fps_position), null,
                listOf(
                    "top-left" to s(R.string.menu_pos_top_left),
                    "top-right" to s(R.string.menu_pos_top_right),
                    "bottom-left" to s(R.string.menu_pos_bottom_left),
                    "bottom-right" to s(R.string.menu_pos_bottom_right),
                ),
                c.fpsPosition,
            ) { v -> set(c.copy(fpsPosition = v), mapOf("debug_overlay_position" to v)) }
            // SDK 0185: Jogo / Tela / tempo de frame / GPU / CPU / 1% low / grafico, ou so o FPS do jogo.
            list += choice(
                s(R.string.menu_fps_detail), s(R.string.menu_fps_detail_sub),
                listOf("simple" to s(R.string.menu_fps_detail_simple), "full" to s(R.string.menu_fps_detail_full)),
                c.fpsDetail,
            ) { v -> set(c.copy(fpsDetail = v), mapOf("debug_overlay_detail" to v)) }
        }
        // Widescreen (29/10): a terceira opcao nas telas mais largas que 16:9 com o Renut (renut/0118 repoe o HUD).
        val wideScreen = DisplayRates.isWiderThan16x9(context)
        val aspects = buildList {
            add("original" to s(R.string.aspect_original))
            add("stretch" to s(R.string.aspect_stretch))
            if (wideScreen && renut) add("wide" to s(R.string.aspect_widescreen))
        }
        list += choice(
            s(R.string.settings_aspect_mode), if (wideScreen && renut) s(R.string.aspect_widescreen_sub) else null,
            aspects, if (c.wideOn && renut) "wide" else if (c.letterbox) "original" else "stretch",
        ) { v ->
            val n = if (v == "wide") c.copy(widescreen = true) else c.copy(letterbox = v == "original", widescreen = false)
            set(
                n,
                mapOf(
                    "present_letterbox" to n.letterbox.toString(),
                    "swordman_aspect" to if (n.letterbox || n.wideOn) "original" else "stretch",
                    "aspect_ratio" to if (n.wideOn) "auto" else "16:9",
                    "sa2_render_height_handheld" to n.renutHeight.toString(),
                ),
            )
        }
        // Sem widescreen: o motivo.
        if (!wideScreen || !renut) list += MInfo(s(R.string.aspect_widescreen_off, s(
            if (wideScreen) R.string.aspect_widescreen_why_renderer else R.string.aspect_widescreen_why_screen,
        )))
        list += MHeader(s(R.string.settings_filter))
        list += choice(
            s(R.string.settings_filter), s(R.string.settings_filter_sub),
            listOf("bilinear" to s(R.string.off), "cas" to "AMD CAS", "fsr" to "AMD FSR 1"), c.presentEffect,
        ) { v -> set(c.copy(presentEffect = v), mapOf("present_effect" to v)) }
        if (c.presentEffect == "fsr") {
            list += choice(
                s(R.string.settings_fsr_mode), s(R.string.settings_fsr_mode_sub),
                listOf(
                    "auto" to s(R.string.fsr_native),
                    "quality" to s(R.string.fsr_quality),
                    "balanced" to s(R.string.fsr_balanced),
                    "performance" to s(R.string.fsr_performance),
                    "ultra_performance" to s(R.string.fsr_ultra),
                ),
                c.fsrQuality,
            ) { v -> set(c.copy(fsrQuality = v), mapOf("present_fsr_quality_mode" to v)) }
            val sharp = ((2.0 - c.fsrSharpness) / 2.0).coerceIn(0.0, 1.0)
            list += MStep(s(R.string.settings_fsr_sharpness), null, pct(sharp)) { d ->
                val next = (sharp + d * 0.1).coerceIn(0.0, 1.0)
                val red = 2.0 - next * 2.0
                set(c.copy(fsrSharpness = red), mapOf("present_fsr_sharpness_reduction" to num(red)))
            }
        }
        if (c.presentEffect == "cas") {
            list += MStep(s(R.string.settings_cas_sharpness), null, pct(c.casSharpness)) { d ->
                val next = (c.casSharpness + d * 0.1).coerceIn(0.0, 1.0)
                set(c.copy(casSharpness = next), mapOf("present_cas_additional_sharpness" to num(next)))
            }
        }
        list += choice(
            s(R.string.settings_aa), null,
            listOf("none" to s(R.string.off), "fxaa" to "FXAA", "fxaa_extreme" to "FXAA Extreme"), c.fxaa,
        ) { v -> set(c.copy(fxaa = v), mapOf("swap_post_effect" to v)) }
        list += choice(
            s(R.string.settings_aniso), null,
            listOf(-1 to s(R.string.aniso_game), 1 to "1x", 2 to "2x", 3 to "4x", 4 to "8x", 5 to "16x"), c.anisotropic,
        ) { v -> set(c.copy(anisotropic = v), mapOf("anisotropic_override" to "$v")) }
        list += MToggle(s(R.string.textures_enabled), null, c.texturePack) { v ->
            set(c.copy(texturePack = v), mapOf("texture_replace_enabled" to v.toString()))
        }
        return list
    }

    private fun effectItems(): List<MenuItem> {
        val c = cfg
        val fov = live["field_of_view"]?.toDoubleOrNull() ?: 100.0
        return listOf(
            MStep(s(R.string.menu_fov), s(R.string.menu_fov_help), "${fov.roundToInt()}%") { d ->
                setLive("field_of_view", num((fov + d * 5.0).coerceIn(50.0, 200.0)))
            },
            MToggle(s(R.string.fx_dof), s(R.string.fx_dof_sub), c.depthOfField) { v ->
                set(c.copy(depthOfField = v), mapOf("depth_of_field" to v.toString()))
            },
            MToggle(s(R.string.fx_glow), s(R.string.fx_glow_sub), c.glowBlur) { v ->
                set(c.copy(glowBlur = v), mapOf("glow_blur" to v.toString()))
            },
            MToggle(s(R.string.fx_motion_blur), s(R.string.fx_motion_blur_sub), c.motionBlur) { v ->
                set(c.copy(motionBlur = v), mapOf("motion_blur" to v.toString()))
            },
            MToggle(s(R.string.fx_soft_filter), s(R.string.fx_soft_filter_sub), c.softFilter) { v ->
                set(c.copy(softFilter = v), mapOf("soft_filter" to v.toString()))
            },
        )
    }

    private fun gameItems(): List<MenuItem> {
        val c = cfg
        val list = ArrayList<MenuItem>()
        list += MToggle(s(R.string.settings_ki_charge), s(R.string.settings_ki_charge_sub), c.kiCharge) { v ->
            set(c.copy(kiCharge = v), mapOf("ki_charge" to v.toString()))
            appearance()
        }
        if (c.kiCharge) {
            list += choice(
                s(R.string.settings_ki_charge_rate), null,
                listOf(10 to s(R.string.speed_slow), 16 to s(R.string.speed_normal), 25 to s(R.string.speed_fast)),
                c.kiChargeRate,
            ) { v -> set(c.copy(kiChargeRate = v), mapOf("ki_charge_rate" to "$v")) }
        }
        list += MToggle(s(R.string.settings_vibration), null, c.vibration) { v ->
            set(c.copy(vibration = v), mapOf("vibration" to v.toString()))
        }
        list += choice(
            s(R.string.settings_button_icons), s(R.string.settings_button_icons_sub),
            listOf(
                "auto" to s(R.string.icons_auto),
                "xbox" to "Xbox",
                "playstation" to "PlayStation",
                "switch" to "Nintendo Switch",
            ),
            c.buttonIcons,
        ) { v -> set(c.copy(buttonIcons = v), mapOf("button_icons" to v)) }
        list += MToggle(s(R.string.settings_form_select), s(R.string.settings_form_select_sub), c.startForms) { v ->
            set(c.copy(startForms = v), mapOf("start_forms" to v.toString()))
        }
        list += MToggle(s(R.string.settings_menu_sounds), s(R.string.settings_menu_sounds_sub), c.menuSounds) { v ->
            set(c.copy(menuSounds = v), mapOf("menu_sounds" to v.toString()))
        }
        // BL v7.3: o atraso de 3 frames do jogo nas lutas offline, e as cenas curtas a meio da luta.
        list += choice(
            s(R.string.settings_offline_delay), s(R.string.settings_offline_delay_sub),
            listOf("reduced" to s(R.string.input_delay_reduced), "original" to s(R.string.input_delay_original)),
            c.inputDelay,
        ) { v -> set(c.copy(inputDelay = v), mapOf("input_delay" to v)) }
        list += MToggle(s(R.string.settings_drama), s(R.string.settings_drama_sub), c.dramaPieces) { v ->
            set(c.copy(dramaPieces = v), mapOf("drama_pieces" to v.toString()))
        }
        list += MInfo(s(R.string.menu_game_more))
        return list
    }

    private fun controlItems(): List<MenuItem> {
        val list = ArrayList<MenuItem>()
        list += choice(
            s(R.string.settings_touch), s(R.string.settings_touch_mode_sub),
            listOf(
                TouchMode.AUTO to s(R.string.touch_mode_auto),
                TouchMode.ON to s(R.string.touch_mode_on),
                TouchMode.OFF to s(R.string.touch_mode_off),
            ),
            touchMode,
        ) { v ->
            touchMode = v
            prefs.touchMode = v
            appearance()
        }
        list += choice(
            s(R.string.ingame_directional), s(R.string.settings_directional_sub),
            listOf(Directional.DPAD to s(R.string.directional_dpad), Directional.STICK to s(R.string.directional_stick)),
            directional,
        ) { v ->
            directional = v
            prefs.directional = v
            appearance()
        }
        list += choice(
            s(R.string.settings_touch_style), null,
            listOf(ControlStyle.DRAGON to "Dragon Burst", ControlStyle.XBOX to "Xbox", ControlStyle.PLAYSTATION to "PlayStation"),
            style,
        ) { v ->
            style = v
            prefs.controlStyle = v
            appearance()
        }
        if (style == ControlStyle.DRAGON) {
            list += choice(
                s(R.string.ingame_badge), null,
                listOf(ButtonBadge.XBOX to "Xbox", ButtonBadge.PLAYSTATION to "PlayStation", ButtonBadge.NONE to s(R.string.badge_none)),
                badge,
            ) { v ->
                badge = v
                prefs.buttonBadge = v
                appearance()
            }
        }
        list += MStep(s(R.string.settings_touch_opacity), null, "${(opacity * 100).roundToInt()}%") { d ->
            val next = ((opacity * 10).roundToInt() + d).coerceIn(1, 10) / 10f
            opacity = next
            prefs.touchOpacity = next
            appearance()
        }
        list += MToggle(s(R.string.settings_touch_haptics), null, haptics) { v ->
            haptics = v
            prefs.touchHaptics = v
            appearance()
        }
        list += MToggle(s(R.string.settings_pause_menus), s(R.string.settings_pause_menus_sub), pauseMenus) { v ->
            pauseMenus = v
            prefs.pauseOnMenus = v
            appearance()
        }
        list += MAction(s(R.string.settings_touch_edit), s(R.string.menu_edit_help), s(R.string.menu_open)) { actions.openEditor() }
        return list
    }

    private fun saveItems(): List<MenuItem> {
        val list = ArrayList<MenuItem>()
        list += MInfo(s(R.string.menu_save_info))
        list += MAction(s(R.string.menu_save_export), s(R.string.menu_save_export_help), s(R.string.menu_save_export_action)) {
            val ok = NativeGameState.invokeCommand("save_export")
            // O jogo escreve o .zip na hora; a lista mostra-o logo.
            refreshSaves()
            savePick = 0
            saveStatus = if (ok) s(R.string.menu_save_exported) else s(R.string.menu_save_failed)
        }
        if (saves.isEmpty()) {
            list += MInfo(s(R.string.saves_empty))
        } else {
            list += MChoice(s(R.string.menu_save_pick), null, saves, savePick.coerceIn(0, saves.size - 1)) { i -> savePick = i }
            list += MAction(s(R.string.menu_save_import), s(R.string.menu_save_import_help), s(R.string.menu_save_import_action)) {
                val name = saves.getOrNull(savePick) ?: return@MAction
                val ok = NativeGameState.invokeCommand("save_import", name)
                refreshSaves()
                saveStatus = if (ok) s(R.string.menu_save_imported, name) else s(R.string.menu_save_failed)
            }
        }
        saveStatus?.let { list += MInfo(it) }
        return list
    }

    private fun achievementItems(): List<MenuItem> {
        val sum = achievements
        val list = ArrayList<MenuItem>()
        if (sum.totalCount == 0) {
            list += MInfo(s(R.string.ach_empty))
            return list
        }
        list += MAchievementProgress(
            label = s(
                R.string.ach_progress_line,
                sum.unlockedCount,
                sum.totalCount,
                sum.percent,
                sum.unlockedGamerscore,
                sum.totalGamerscore,
            ),
            progress = sum.progress,
        )
        val unlocked = sum.entries.filter { it.unlocked }
        val locked = sum.entries.filter { !it.unlocked }
        if (unlocked.isNotEmpty()) {
            list += MHeader(s(R.string.ach_filter_unlocked, unlocked.size))
            unlocked.forEach { list += MAchievementRow(it) }
        }
        if (locked.isNotEmpty()) {
            list += MHeader(s(R.string.ach_filter_locked, locked.size))
            locked.forEach { list += MAchievementRow(it) }
        }
        return list
    }

    private var selfTestRefused by mutableStateOf(false)
    private var exportStatus by mutableStateOf<String?>(null)

    private fun systemItems(): List<MenuItem> = listOfNotNull(
        MAction(s(R.string.menu_selftest), s(R.string.menu_selftest_help), s(R.string.menu_go)) {
            selfTestRefused = !actions.startSelfTest()
        },
        if (selfTestRefused) MInfo(s(R.string.menu_selftest_refused)) else null,
        MAction(s(R.string.export_logs), s(R.string.menu_export_logs_help), s(R.string.menu_go)) {
            exportStatus = s(R.string.menu_exporting)
            Thread {
                val name = try {
                    com.dfdx047.dragonburst.data.LogExporter.export(context)
                } catch (e: Exception) {
                    null
                }
                exportStatus = if (name != null) "Download/$name" else s(R.string.menu_save_failed)
            }.start()
        },
        exportStatus?.let { MInfo(it) },
        MAction(s(R.string.ingame_capture), s(R.string.menu_capture_help), s(R.string.menu_go)) {
            actions.captureFrames()
            actions.resume()
        },
        choice(
            s(R.string.settings_input_delay), s(R.string.settings_input_delay_sub),
            listOf("2", "3", "4", "5", "6", "8").map { it to s(R.string.frames_n, it.toInt()) } +
                ("off" to s(R.string.input_delay_game)),
            cfg.onlineInputDelay,
        ) { v -> set(cfg.copy(onlineInputDelay = v), mapOf("online_input_delay" to v)) },
        MInfo(s(R.string.port_menu_restart_note)),
        exitItem(),
    )

    private fun num(x: Double): String = String.format(java.util.Locale.ROOT, "%.4f", x)

    private companion object {
        val LIVE_CVARS = listOf("free_camera", "freeze_game", "field_of_view")
    }
}

// --------------------------------------------------------------------- ecra
// Menu lateral compacto e translucido: desliza pela esquerda deixando ver o jogo ao vivo a direita.

@Composable
fun AndroidGameMenu(model: MenuModel, controller: MenuController) {
    val tabs = model.tabs
    controller.tabCount = tabs.size
    val items = model.items(controller.tab)
    SideEffect {
        controller.items = items
        controller.ensureRow()
    }
    val shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
    val listState = rememberLazyListState()
    val tabListState = rememberLazyListState()
    LaunchedEffect(controller.tab) {
        tabListState.animateScrollToItem(controller.tab.coerceAtLeast(0))
    }
    LaunchedEffect(controller.tab, controller.row) {
        if (controller.row >= 0) listState.animateScrollToItem((controller.row - 2).coerceAtLeast(0))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val panelWidth = if (landscape) (maxWidth * 0.48f).coerceIn(330.dp, 470.dp) else maxWidth * 0.88f

        // Fundo translucido a direita: tocar fora fecha o menu e mostra o jogo ao vivo.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.28f)),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { controller.close() },
        )

        Column(
            Modifier
                .align(Alignment.CenterStart)
                .width(panelWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DfColors.Royal.copy(alpha = 0.94f),
                            DfColors.Panel.copy(alpha = 0.92f),
                            DfColors.Night.copy(alpha = 0.95f),
                        ),
                    ),
                )
                .border(1.5.dp, DfColors.Cream.copy(alpha = 0.55f), shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
        ) {
            // Cabecalho compacto
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "DRAGON BURST",
                        style = LogoStyle.copy(fontSize = 18.sp),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.gradientText(Brush.verticalGradient(listOf(DfColors.Gold, DfColors.Ember))),
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.ingame_paused),
                        style = MaterialTheme.typography.labelSmall,
                        color = DfColors.Cream.copy(alpha = 0.85f),
                    )
                }
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, DfColors.Cream.copy(alpha = 0.35f), CircleShape)
                        .clickable { controller.close() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", color = DfColors.Cream, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Abas compactas (toque + LB/RB, com rolagem automatica para a aba ativa)
            LazyRow(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                state = tabListState,
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                itemsIndexed(tabs) { i, t ->
                    val on = i == controller.tab
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) DfColors.Lavender else Color.Black.copy(alpha = 0.25f))
                            .border(
                                1.dp,
                                if (on) DfColors.Gold.copy(alpha = 0.85f) else DfColors.Cream.copy(alpha = 0.18f),
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { controller.selectTab(i) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            t,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (on) Color.White else DfColors.Cream.copy(alpha = 0.85f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            ) {
                itemsIndexed(items) { i, item ->
                    MenuRow(
                        item,
                        selected = i == controller.row,
                        onClick = {
                            controller.row = i
                            controller.activate()
                        },
                        onAdjust = { d ->
                            controller.row = i
                            controller.adjust(d)
                        },
                    )
                }
            }

            // Rodape compacto: ajuda da linha atual + dica de controle + Retomar
            val selected = items.getOrNull(controller.row)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val help = listOfNotNull(
                    selected?.help,
                    if (selected?.restart == true) androidx.compose.ui.res.stringResource(R.string.menu_restart_needed) else null,
                ).joinToString(" ")
                if (help.isNotBlank()) {
                    Text(
                        help,
                        style = MaterialTheme.typography.bodySmall,
                        color = DfColors.Cream.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.menu_hints),
                        style = MaterialTheme.typography.labelSmall,
                        color = DfColors.Lavender,
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(DfColors.Gold)
                            .clickable { controller.close() }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.ingame_resume),
                            style = MaterialTheme.typography.labelMedium,
                            color = DfColors.Panel,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(item: MenuItem, selected: Boolean, onClick: () -> Unit, onAdjust: (Int) -> Unit) {
    when (item) {
        is MHeader -> Text(
            item.label,
            style = MaterialTheme.typography.labelLarge,
            color = DfColors.Gold,
            modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 3.dp),
        )
        is MInfo -> Text(
            item.label,
            style = MaterialTheme.typography.bodySmall,
            color = DfColors.Cream.copy(alpha = 0.8f),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        )
        is MAchievementProgress -> Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                item.label,
                style = MaterialTheme.typography.labelMedium,
                color = DfColors.Gold,
            )
            LinearProgressIndicator(
                progress = { item.progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = DfColors.Gold,
                trackColor = Color.White.copy(alpha = 0.16f),
            )
        }
        is MAchievementRow -> {
            val ach = item.entry
            val accent = ach.tier.accentColor()
            val bg = if (selected) {
                Brush.horizontalGradient(listOf(DfColors.Lavender.copy(alpha = 0.85f), DfColors.Lavender.copy(alpha = 0.18f)))
            } else {
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = if (ach.unlocked) 0.34f else 0.18f), Color.Transparent))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(
                        width = if (selected || ach.unlocked) 1.dp else 0.dp,
                        color = if (selected) DfColors.Gold.copy(alpha = 0.85f) else if (ach.unlocked) accent.copy(alpha = 0.45f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AchievementIconBox(
                    iconFile = ach.iconFile,
                    tier = ach.tier,
                    unlocked = ach.unlocked,
                    sizeDp = 36,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        ach.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ach.unlocked) Color.White else DfColors.Cream.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val date = ach.formattedDate()
                    Text(
                        when {
                            ach.unlocked && date != null -> androidx.compose.ui.res.stringResource(R.string.ach_unlocked_at, date)
                            ach.unlocked -> androidx.compose.ui.res.stringResource(R.string.ach_unlocked_badge)
                            else -> ach.description.ifBlank { androidx.compose.ui.res.stringResource(R.string.ach_locked_badge) }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ach.unlocked) DfColors.Ok else DfColors.Cream.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "${ach.gamerscore} G",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ach.unlocked) accent else DfColors.Cream.copy(alpha = 0.5f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        else -> {
            val bg = if (selected) {
                Brush.horizontalGradient(listOf(DfColors.Lavender.copy(alpha = 0.85f), DfColors.Lavender.copy(alpha = 0.18f)))
            } else {
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) DfColors.Gold.copy(alpha = 0.6f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    Box(
                        Modifier
                            .size(width = 3.dp, height = 20.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(DfColors.Gold),
                    )
                    Spacer(Modifier.width(7.dp))
                }
                Column(Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item is MAction && item.danger) DfColors.Error else Color.White,
                    )
                    if (item.restart) {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.menu_restart_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = DfColors.Ember,
                        )
                    }
                }
                when (item) {
                    is MToggle -> TogglePill(item.value)
                    is MChoice -> Stepper(item.options.getOrElse(item.index) { "-" }, onAdjust)
                    is MStep -> Stepper(item.text, onAdjust)
                    is MAction -> Text(
                        item.actionText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.danger) DfColors.Error else DfColors.Gold,
                        maxLines = 1,
                        softWrap = false,
                    )
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun TogglePill(on: Boolean) {
    Box(
        Modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(RoundedCornerShape(50))
            .background(if (on) DfColors.Gold else DfColors.Night)
            .border(1.dp, DfColors.Cream.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (on) DfColors.Panel else DfColors.Cream),
        )
    }
}

@Composable
private fun Stepper(value: String, onAdjust: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Arrow("◀") { onAdjust(-1) }
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = DfColors.Gold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = 66.dp, max = 148.dp).padding(horizontal = 4.dp),
        )
        Arrow("▶") { onAdjust(1) }
    }
}

@Composable
private fun Arrow(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = DfColors.Cream, style = MaterialTheme.typography.labelMedium)
    }
}
