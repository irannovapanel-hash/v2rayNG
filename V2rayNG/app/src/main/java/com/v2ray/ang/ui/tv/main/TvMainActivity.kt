package com.v2ray.ang.ui.tv.main

import androidx.compose.runtime.Composable
import com.v2ray.ang.ui.mobile.main.MainActivity
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.V2ZakiScreen
import com.v2ray.ang.vm.MainViewModel
import kotlin.math.roundToInt

class TvMainActivity : MainActivity() {
    @Composable
    override fun MainContent(
        mainViewModel: MainViewModel,
        onAction: (MainAction) -> Unit,
        onNavigate: (MainDestination) -> Unit
    ) {
        V2ZakiScreen(mainViewModel = mainViewModel, onAction = onAction)
    }
}

internal fun pixelAlignedScrollDistance(distance: Float): Float = distance.roundToInt().toFloat()
