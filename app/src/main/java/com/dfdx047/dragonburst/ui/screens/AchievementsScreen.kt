package com.dfdx047.dragonburst.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.achievements.AchievementEntry
import com.dfdx047.dragonburst.achievements.AchievementIconBox
import com.dfdx047.dragonburst.achievements.AchievementTier
import com.dfdx047.dragonburst.achievements.accentColor
import com.dfdx047.dragonburst.ui.LauncherViewModel
import com.dfdx047.dragonburst.ui.components.Level
import com.dfdx047.dragonburst.ui.components.Pill
import com.dfdx047.dragonburst.ui.components.SectionCard
import com.dfdx047.dragonburst.ui.components.StatusLine
import com.dfdx047.dragonburst.ui.theme.DfColors

private enum class AchFilter { ALL, UNLOCKED, LOCKED }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AchievementsScreen(vm: LauncherViewModel) {
    var filter by remember { mutableStateOf(AchFilter.ALL) }
    LaunchedEffect(Unit) {
        vm.refreshAchievements()
    }
    val summary = vm.achievements
    val filtered = remember(summary, filter) {
        when (filter) {
            AchFilter.ALL -> summary.entries
            AchFilter.UNLOCKED -> summary.entries.filter { it.unlocked }
            AchFilter.LOCKED -> summary.entries.filter { !it.unlocked }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(
                title = stringResource(R.string.ach_title),
                icon = Icons.Filled.EmojiEvents,
                subtitle = stringResource(R.string.ach_subtitle),
            ) {
                if (!summary.gameInstalled) {
                    StatusLine(stringResource(R.string.ach_import_first), Level.INFO)
                } else {
                    Text(
                        stringResource(
                            R.string.ach_progress_line,
                            summary.unlockedCount,
                            summary.totalCount,
                            summary.percent,
                            summary.unlockedGamerscore,
                            summary.totalGamerscore,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearProgressIndicator(
                        progress = { summary.progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = DfColors.Gold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Pill(
                            stringResource(R.string.ach_tier_gold_count, summary.goldUnlocked),
                            AchievementTier.GOLD.accentColor(),
                        )
                        Pill(
                            stringResource(R.string.ach_tier_silver_count, summary.silverUnlocked),
                            AchievementTier.SILVER.accentColor(),
                        )
                        Pill(
                            stringResource(R.string.ach_tier_bronze_count, summary.bronzeUnlocked),
                            AchievementTier.BRONZE.accentColor(),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = filter == AchFilter.ALL,
                            onClick = { filter = AchFilter.ALL },
                            label = { Text(stringResource(R.string.ach_filter_all, summary.totalCount), maxLines = 1, softWrap = false) },
                        )
                        FilterChip(
                            selected = filter == AchFilter.UNLOCKED,
                            onClick = { filter = AchFilter.UNLOCKED },
                            label = { Text(stringResource(R.string.ach_filter_unlocked, summary.unlockedCount), maxLines = 1, softWrap = false) },
                        )
                        FilterChip(
                            selected = filter == AchFilter.LOCKED,
                            onClick = { filter = AchFilter.LOCKED },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.ach_filter_locked,
                                        (summary.totalCount - summary.unlockedCount).coerceAtLeast(0),
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                    OutlinedButton(onClick = { vm.refreshAchievements() }) {
                        Icon(Icons.Filled.Refresh, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.refresh))
                    }
                }
            }
        }

        if (summary.gameInstalled && filtered.isEmpty()) {
            item {
                StatusLine(
                    stringResource(
                        when (filter) {
                            AchFilter.UNLOCKED -> R.string.ach_none_unlocked
                            AchFilter.LOCKED -> R.string.ach_all_unlocked
                            AchFilter.ALL -> R.string.ach_empty
                        },
                    ),
                    Level.INFO,
                )
            }
        }

        items(filtered, key = { it.id }) { ach ->
            AchievementCard(ach)
        }
    }
}

@Composable
private fun AchievementCard(ach: AchievementEntry) {
    val scheme = MaterialTheme.colorScheme
    val accent = ach.tier.accentColor()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (ach.unlocked) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = if (ach.unlocked) 1.5.dp else 1.dp,
            color = if (ach.unlocked) accent.copy(alpha = 0.7f) else scheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AchievementIconBox(
                iconFile = ach.iconFile,
                tier = ach.tier,
                unlocked = ach.unlocked,
                sizeDp = 50,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        ach.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (ach.unlocked) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (ach.unlocked) scheme.onSurface else scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Pill("${ach.gamerscore} G", if (ach.unlocked) accent else scheme.onSurfaceVariant)
                }
                if (ach.description.isNotBlank()) {
                    Text(
                        ach.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                val date = ach.formattedDate()
                if (ach.unlocked) {
                    Text(
                        if (date != null) stringResource(R.string.ach_unlocked_at, date)
                        else stringResource(R.string.ach_unlocked_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = DfColors.Ok,
                    )
                } else {
                    Text(
                        stringResource(R.string.ach_locked_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}
