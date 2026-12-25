package com.dfdx047.dragonburst.achievements

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.dfdx047.dragonburst.R

/**
 * Toca o efeito sonoro de desbloqueio de conquista (trophy_bronze / _silver / _gold / _platinum)
 * via MediaPlayer em modo USAGE_GAME/SONIFICATION para sobrepor ao audio do jogo sem travar ou
 * interromper o gameplay.
 */
object AchievementSoundPlayer {
    private const val TAG = "DragonBurstAch"

    fun play(context: Context, tier: AchievementTier) {
        val resId = when (tier) {
            AchievementTier.BRONZE -> R.raw.trophy_bronze
            AchievementTier.SILVER -> R.raw.trophy_silver
            AchievementTier.GOLD -> R.raw.trophy_gold
            AchievementTier.PLATINUM -> R.raw.trophy_platinum
        }
        try {
            val afd = context.resources.openRawResourceFd(resId) ?: return
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setVolume(0.95f, 0.95f)
            mp.setOnCompletionListener { it.release() }
            mp.setOnErrorListener { player, _, _ ->
                player.release()
                true
            }
            mp.prepareAsync()
            mp.setOnPreparedListener { it.start() }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao tocar som de conquista", e)
        }
    }
}
