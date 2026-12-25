package com.dfdx047.dragonburst.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dfdx047.dragonburst.BuildConfig
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.ui.LauncherViewModel
import com.dfdx047.dragonburst.ui.UpdateState
import com.dfdx047.dragonburst.ui.components.Pill
import com.dfdx047.dragonburst.ui.theme.DfColors

enum class MoreSection(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
) {
    ACHIEVEMENTS(R.string.tab_achievements, R.string.more_achievements_sub, Icons.Filled.EmojiEvents),
    GAME(R.string.tab_game, R.string.more_game_sub, Icons.Filled.SportsMartialArts),
    MODS(R.string.tab_mods, R.string.more_mods_sub, Icons.Filled.Extension),
    TEXTURES(R.string.tab_textures, R.string.more_textures_sub, Icons.Filled.Texture),
    DEBUG(R.string.tab_debug, R.string.more_debug_sub, Icons.Filled.BugReport),
    SETTINGS(R.string.tab_settings, R.string.more_settings_sub, Icons.Filled.Settings),
    ABOUT(R.string.tab_about, R.string.more_about_sub, Icons.Filled.Info),
}

@Composable
fun MoreScreen(
    vm: LauncherViewModel,
    section: MoreSection?,
    onSelect: (MoreSection?) -> Unit,
) {
    if (section != null) {
        BackHandler { onSelect(null) }
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onSelect(null) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Icon(section.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (section) {
                    MoreSection.ACHIEVEMENTS -> AchievementsScreen(vm)
                    MoreSection.GAME -> GameScreen(vm)
                    MoreSection.MODS -> ModsScreen(vm)
                    MoreSection.TEXTURES -> TexturesScreen(vm)
                    MoreSection.DEBUG -> DebugScreen(vm)
                    MoreSection.SETTINGS -> SettingsScreen(vm)
                    MoreSection.ABOUT -> AboutScreen(vm)
                }
            }
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.more_hub_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.more_hub_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MoreSection.entries.forEach { item ->
            val badge = when (item) {
                MoreSection.ACHIEVEMENTS -> if (vm.achievements.totalCount > 0) {
                    "${vm.achievements.unlockedCount}/${vm.achievements.totalCount}"
                } else {
                    null
                }
                MoreSection.ABOUT -> if (vm.updateState == UpdateState.AVAILABLE) {
                    "v${vm.updateInfo?.version ?: ""}"
                } else {
                    "v${BuildConfig.VERSION_NAME}"
                }
                else -> null
            }
            MoreHubItem(
                section = item,
                badge = badge,
                badgeHighlight = (item == MoreSection.ABOUT && vm.updateState == UpdateState.AVAILABLE) ||
                    (item == MoreSection.ACHIEVEMENTS && vm.achievements.unlockedCount > 0),
                onClick = { onSelect(item) },
            )
        }
    }
}

@Composable
private fun MoreHubItem(
    section: MoreSection,
    badge: String?,
    badgeHighlight: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.secondaryContainer))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(section.icon, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
                    if (badge != null) {
                        Pill(badge, if (badgeHighlight) DfColors.Gold else scheme.primary)
                    }
                }
                Text(
                    stringResource(section.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
            )
        }
    }
}
