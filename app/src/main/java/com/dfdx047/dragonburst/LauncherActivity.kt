package com.dfdx047.dragonburst

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.dfdx047.dragonburst.data.LauncherPrefs
import com.dfdx047.dragonburst.ui.LauncherApp
import com.dfdx047.dragonburst.ui.LauncherViewModel
import com.dfdx047.dragonburst.ui.theme.DragonBurstTheme
import com.dfdx047.dragonburst.update.UpdateNotifier

/**
 * Launcher Dragon Burst (Jetpack Compose). AppCompatActivity por causa do idioma
 * por app (pt/en/es) tambem em Android 11 e 12.
 */
class LauncherActivity : AppCompatActivity() {
    private val vm: LauncherViewModel by viewModels()

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DragonBurstTheme(themeMode = vm.themeMode, darkMode = vm.darkMode) {
                LauncherApp(vm)
            }
        }
        maybeAskNotificationPermission()
        handleIntent(intent)
        vm.checkUpdatesOnLaunch()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotifier.EXTRA_OPEN_UPDATE, false) == true) {
            intent.removeExtra(UpdateNotifier.EXTRA_OPEN_UPDATE)
            UpdateNotifier.cancel(this)
            vm.openUpdateFromNotification()
        }
    }

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val prefs = LauncherPrefs(this)
        if (prefs.notifPermissionAsked) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            prefs.notifPermissionAsked = true
            return
        }
        prefs.notifPermissionAsked = true
        requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onResume() {
        super.onResume()
        // Ao voltar do jogo: o menu rapido pode ter mudado opcoes, conquistas e ha log novo.
        vm.reloadAfterGame()
    }
}
