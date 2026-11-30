package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.extension.delay
import com.v2ray.ang.handler.AppNotificationData
import com.v2ray.ang.handler.AppNotificationManager

val LocalAppNotification = staticCompositionLocalOf<AppNotificationManager> {
    AppNotificationManager
}

private const val MaxNotificationQueueSize = 6
private const val InterNotificationDelayMs = 200L

@Composable
fun AppNotificationBridge() {
    val lifecycleOwner = LocalLifecycleOwner.current
    val queue = remember { mutableStateListOf<AppNotificationData>() }
    var currentData by remember { mutableStateOf<AppNotificationData?>(null) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            AppNotificationManager.notifications.collect { data ->
                if (queue.size >= MaxNotificationQueueSize) {
                    queue.removeAt(0)
                }
                queue.add(data)
            }
        }
    }

    LaunchedEffect(queue.size, currentData) {
        if (currentData == null && queue.isNotEmpty()) {
            currentData = queue.removeAt(0)
        }
    }

    LaunchedEffect(currentData) {
        if (currentData != null) {
            delay(currentData!!.durationMs)
            currentData = null
            delay(InterNotificationDelayMs)
        }
    }

    AppNotificationHost(
        data = currentData,
        onDismiss = { currentData = null }
    )
}

@Composable
fun AppNotificationHost(
    data: AppNotificationData?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().zIndex(999f)) {
        val density = LocalDensity.current
        val navBarHeight = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(bottom = navBarHeight + 24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = data != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                if (data != null) {
                    val isDark = LocalDarkTheme.current
                    val bgColor = if (isDark) V2ZakiColors.DarkFg else V2ZakiColors.LightFg
                    val fgColor = if (isDark) V2ZakiColors.DarkBg else V2ZakiColors.LightSurface
                    val borderColor = if (isDark) V2ZakiColors.DarkBorder else V2ZakiColors.LightBorder

                    Surface(
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .heightIn(max = 120.dp)
                            .clickable { onDismiss() },
                        shape = RoundedCornerShape(999.dp),
                        color = bgColor,
                        border = BorderStroke(0.5.dp, borderColor),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = data.message.toString(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 18.sp
                                ),
                                color = fgColor,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
