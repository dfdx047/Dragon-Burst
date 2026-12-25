package com.dfdx047.dragonburst.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dfdx047.dragonburst.LauncherActivity
import com.dfdx047.dragonburst.R
import com.dfdx047.dragonburst.data.AppPaths
import com.dfdx047.dragonburst.data.LauncherPrefs
import java.util.concurrent.TimeUnit

object UpdateNotifier {
    const val CHANNEL_ID = "dragonburst_updates"
    const val NOTIFICATION_ID = 4207
    const val EXTRA_OPEN_UPDATE = "com.dfdx047.dragonburst.OPEN_UPDATE"
    private const val WORK_NAME = "dragonburst_periodic_update_check"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.update_notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.update_notif_channel_desc)
        }
        nm.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Dispara a notificacao do sistema para [info], respeitando POST_NOTIFICATIONS e evitando
     * spam repetido para a mesma versao (salva em prefs.notifiedUpdateVersion).
     */
    fun notifyIfNeeded(context: Context, info: UpdateInfo, force: Boolean = false): Boolean {
        val prefs = LauncherPrefs(context)
        if (!force) {
            if (prefs.skippedUpdate == info.version) return false
            if (prefs.notifiedUpdateVersion == info.version) return false
        }
        prefs.cachedUpdateJson = info.toJson()
        if (!canPostNotifications(context)) return false
        ensureChannel(context)

        val openIntent = Intent(context, LauncherActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_notif_title, info.version))
            .setContentText(context.getString(R.string.update_notif_body, UpdateChecker.currentVersion(), info.version))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    context.getString(R.string.update_notif_body, UpdateChecker.currentVersion(), info.version),
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif)
            prefs.notifiedUpdateVersion = info.version
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    /** Agenda verificacao leve em segundo plano a cada 12h quando houver rede. */
    fun schedulePeriodic(context: Context) {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<UpdateWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        } catch (_: Exception) {
        }
    }
}

class UpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        AppPaths.init(applicationContext)
        val prefs = LauncherPrefs(applicationContext)
        if (!prefs.checkUpdatesOnStart) return Result.success()
        return try {
            val info = UpdateChecker.check()
            if (info != null) {
                UpdateNotifier.notifyIfNeeded(applicationContext, info)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
