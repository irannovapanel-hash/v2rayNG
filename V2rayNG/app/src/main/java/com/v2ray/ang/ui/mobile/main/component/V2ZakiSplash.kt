package com.v2ray.ang.ui.mobile.main.component

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.V2ZakiColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Monochrome 3D blur splash screen unified with ZakiPanel's opening splash.
 * Matches the active Light or Dark theme, animates "Hassan Zakizadeh" in 3D-extruded
 * monochrome typography from blurred perspective to crisp focus, then fades out smoothly.
 */
@Composable
fun V2ZakiSplashOverlay(
    onFinished: () -> Unit,
) {
    val isDark = LocalDarkTheme.current

    val bg = if (isDark) V2ZakiColors.DarkBg else V2ZakiColors.LightBg
    val fg = if (isDark) V2ZakiColors.DarkFg else V2ZakiColors.LightFg
    val muted = if (isDark) V2ZakiColors.DarkMuted else V2ZakiColors.LightMuted
    val depth1 = if (isDark) V2ZakiColors.DarkDepth1 else V2ZakiColors.LightDepth1
    val depth2 = if (isDark) V2ZakiColors.DarkDepth2 else V2ZakiColors.LightDepth2
    val depth3 = if (isDark) V2ZakiColors.DarkDepth3 else V2ZakiColors.LightDepth3
    val glow = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    val overlayAlpha = remember { Animatable(1f) }
    val nameProgress = remember { Animatable(0f) }
    val eyebrowAlpha = remember { Animatable(0f) }
    val lineScale = remember { Animatable(0f) }

    val smoothEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    LaunchedEffect(Unit) {
        launch {
            delay(50)
            eyebrowAlpha.animateTo(1f, tween(500, easing = smoothEase))
        }
        launch {
            delay(80)
            nameProgress.animateTo(1f, tween(820, easing = smoothEase))
        }
        launch {
            delay(320)
            lineScale.animateTo(1f, tween(560, easing = smoothEase))
        }
        delay(1300)
        overlayAlpha.animateTo(0f, tween(460, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        onFinished()
    }

    val p = nameProgress.value
    val blurDp = ((1f - p) * 16f).coerceAtLeast(0f).dp
    val rotX = (1f - p) * 26f
    val translateY = (1f - p) * 20f
    val scale = 0.92f + (0.08f * p)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(900f)
            .alpha(overlayAlpha.value)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        // Subtle monochrome ambient glow
        Box(
            modifier = Modifier
                .size(340.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "V 2 Z A K I",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 5.5.sp,
                color = muted,
                modifier = Modifier
                    .alpha(eyebrowAlpha.value)
                    .graphicsLayer { translationY = (1f - eyebrowAlpha.value) * 10f }
            )

            Spacer(modifier = Modifier.height(14.dp))

            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.2.dp) {
                Modifier.blur(blurDp)
            } else {
                Modifier
            }

            // 3D Extruded Monochrome Typography ("Hassan Zakizadeh")
            Box(
                modifier = Modifier
                    .then(blurModifier)
                    .graphicsLayer {
                        alpha = p.coerceIn(0f, 1f)
                        rotationX = rotX
                        translationY = translateY
                        scaleX = scale
                        scaleY = scale
                        cameraDistance = 12f * density
                    },
                contentAlignment = Alignment.Center
            ) {
                // Layered 3D depth extrusion matching ZakiPanel CSS text-shadow stack
                val layers = listOf(
                    5.dp to depth3,
                    4.dp to depth3,
                    3.dp to depth2,
                    2.dp to depth2,
                    1.dp to depth1,
                )
                layers.forEach { (yOff, layerColor) ->
                    Text(
                        text = "Hassan Zakizadeh",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        textAlign = TextAlign.Center,
                        color = layerColor,
                        modifier = Modifier.offset(y = yOff)
                    )
                }
                Text(
                    text = "Hassan Zakizadeh",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    textAlign = TextAlign.Center,
                    color = fg
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .width((56f * lineScale.value).coerceAtLeast(0.1f).dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(fg.copy(alpha = 0.72f * lineScale.value))
            )
        }
    }
}
