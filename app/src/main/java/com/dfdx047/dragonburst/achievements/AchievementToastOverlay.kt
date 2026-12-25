package com.dfdx047.dragonburst.achievements

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.ui.theme.DfColors
import java.io.File

fun AchievementTier.accentColor(): Color = when (this) {
    AchievementTier.BRONZE -> Color(0xFFD68C45)
    AchievementTier.SILVER -> Color(0xFFD0DCE5)
    AchievementTier.GOLD -> DfColors.Gold
    AchievementTier.PLATINUM -> Color(0xFF7CE8FF)
}

@Composable
fun AchievementIconBox(
    iconFile: File?,
    tier: AchievementTier,
    unlocked: Boolean,
    sizeDp: Int = 48,
) {
    val bmp = remember(iconFile?.absolutePath) {
        if (iconFile != null && iconFile.isFile) {
            try {
                BitmapFactory.decodeFile(iconFile.absolutePath)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }
    val borderColor = if (unlocked) tier.accentColor() else Color.Gray.copy(alpha = 0.45f)
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (unlocked) DfColors.Royal else Color(0xFF1E1A26))
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (unlocked) 1f else 0.35f,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = if (unlocked) tier.accentColor() else Color.Gray.copy(alpha = 0.6f),
                modifier = Modifier.size((sizeDp * 0.56f).dp),
            )
        }
    }
}

/**
 * Pop-up animado discreto exibido no topo durante o gameplay ao desbloquear uma conquista.
 * Montado numa view que nao intercepta toques nem foco, mantendo os controles 100% responsivos.
 */
@Composable
fun AchievementToastOverlay(event: AchievementToastEvent?) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(top = 14.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = slideInVertically(initialOffsetY = { -it - 40 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it - 40 }) + fadeOut(),
        ) {
            val current = event ?: return@AnimatedVisibility
            val accent = current.tier.accentColor()
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .widthIn(min = 260.dp, max = 420.dp)
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                DfColors.Night.copy(alpha = 0.94f),
                                DfColors.Royal.copy(alpha = 0.94f),
                            ),
                        ),
                    )
                    .border(1.5.dp, accent.copy(alpha = 0.9f), shape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AchievementIconBox(
                    iconFile = current.iconFile,
                    tier = current.tier,
                    unlocked = true,
                    sizeDp = 46,
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(
                                if (current.platinum) R.string.ach_toast_platinum_header
                                else R.string.ach_toast_header,
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                            ),
                            color = accent,
                            maxLines = 1,
                        )
                        if (current.gamerscore > 0) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    "${current.gamerscore} G",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (current.totalCount > 0) {
                            Text(
                                "${current.unlockedCount}/${current.totalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DfColors.Cream.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        if (current.platinum) stringResource(R.string.ach_platinum_title) else current.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (current.description.isNotBlank()) {
                        Text(
                            current.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = DfColors.Cream.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
