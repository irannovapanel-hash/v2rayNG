package com.v2ray.ang.ui.mobile.main

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.enums.PermissionType
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.mobile.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.V2ZakiScreen
import com.v2ray.ang.ui.mobile.main.component.V2ZakiSplashOverlay
import com.v2ray.ang.vm.MainViewModel

open class MainActivity : HelperBaseComponentActivity() {

    protected val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    private var showSplash by mutableStateOf(true)

    private val requestVpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                startV2Ray()
            } else {
                AppNotificationManager.show("VPN permission is required to connect")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showSplash = true
        // Ensure VPN mode is always active in single-page V2Zaki
        MmkvManager.encodeSettings(AppConfig.PREF_MODE, AppConfig.VPN)
        MmkvManager.encodeSettings(AppConfig.PREF_ROOT_MODE_ENABLE, false)
        mainViewModel.onAction(MainAction.Initialize)
        checkAndRequestPermission(PermissionType.POST_NOTIFICATIONS) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(AppConfig.EXTRA_REFRESH_AFTER_IMPORT, false)) {
            mainViewModel.onAction(MainAction.RefreshGroups)
        }
    }

    @Composable
    override fun ScreenContent() {
        BackHandler { moveTaskToBack(false) }
        Box(modifier = Modifier.fillMaxSize()) {
            MainContent(mainViewModel, ::handleMainAction, ::navigateTo)
            if (showSplash) {
                V2ZakiSplashOverlay(onFinished = { showSplash = false })
            }
        }
    }

    @Composable
    protected open fun MainContent(
        mainViewModel: MainViewModel,
        onAction: (MainAction) -> Unit,
        onNavigate: (MainDestination) -> Unit
    ) {
        V2ZakiScreen(mainViewModel = mainViewModel, onAction = onAction)
    }

    private fun handleMainAction(action: MainAction) {
        when (action) {
            MainAction.ToggleService -> handleConnectToggle()
            MainAction.RestartService -> LauncherManager.restartServiceOrStart(this, ::requestServiceStart)
            is MainAction.SelectServer -> setSelectServer(action.guid)
            MainAction.RefreshGroups -> mainViewModel.onAction(MainAction.RefreshGroups)
            MainAction.Exit -> {
                LauncherManager.stopService(this)
                finishAndRemoveTask()
            }
            else -> {
                // Single-page V2Zaki intentionally blocks all other actions
            }
        }
    }

    private fun navigateTo(destination: MainDestination) {
        // Single-page V2Zaki: no secondary screens or settings pages are reachable.
    }

    private fun handleConnectToggle() {
        if (mainViewModel.uiState.value.isRunning) {
            LauncherManager.stopService(this)
        } else {
            requestServiceStart()
        }
    }

    private fun requestServiceStart() {
        val selected = mainViewModel.uiState.value.selectedGuid
            ?.takeIf { it.isNotEmpty() }
            ?: MmkvManager.getSelectServer()
        if (selected.isNullOrEmpty()) {
            AppNotificationManager.show("Tap + to add a subscription first")
            return
        }
        if (selected != mainViewModel.uiState.value.selectedGuid) {
            mainViewModel.updateSelectedGuid(selected)
        }

        if (!SettingsManager.isVpnMode()) {
            startV2Ray()
            return
        }

        val intent = runCatching { VpnService.prepare(this) }.getOrNull()
        if (intent == null) {
            startV2Ray()
        } else {
            requestVpnPermission.launch(intent)
        }
    }

    private fun startV2Ray() {
        val selected = mainViewModel.uiState.value.selectedGuid
            ?.takeIf { it.isNotEmpty() }
            ?: MmkvManager.getSelectServer()
        if (selected.isNullOrEmpty()) {
            AppNotificationManager.show("Tap + to add a subscription first")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            checkAndRequestPermission(PermissionType.ACCESS_LOCAL_NETWORK) {}
        }
        LauncherManager.startService(this, selected)
    }

    private fun setSelectServer(guid: String) {
        val selected = mainViewModel.uiState.value.selectedGuid
        if (guid != selected) {
            mainViewModel.updateSelectedGuid(guid)
            if (mainViewModel.uiState.value.isRunning) {
                LauncherManager.restartService(this)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
            moveTaskToBack(false)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
