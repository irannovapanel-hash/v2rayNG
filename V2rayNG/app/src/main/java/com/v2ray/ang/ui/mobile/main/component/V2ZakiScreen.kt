package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.dto.entities.SubscriptionUsageInfo
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.ThemeManager
import com.v2ray.ang.ui.mobile.compose.V2ZakiColors
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.V2ZakiConfigSummary
import com.v2ray.ang.ui.mobile.main.V2ZakiSnapshot
import com.v2ray.ang.ui.mobile.main.V2ZakiSubscriptionHelper
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.log
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun V2ZakiScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isDark = LocalDarkTheme.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val bg = if (isDark) V2ZakiColors.DarkBg else V2ZakiColors.LightBg
    val surface = if (isDark) V2ZakiColors.DarkSurface else V2ZakiColors.LightSurface
    val surface2 = if (isDark) V2ZakiColors.DarkSurface2 else V2ZakiColors.LightSurface2
    val fg = if (isDark) V2ZakiColors.DarkFg else V2ZakiColors.LightFg
    val muted = if (isDark) V2ZakiColors.DarkMuted else V2ZakiColors.LightMuted
    val border = if (isDark) V2ZakiColors.DarkBorder else V2ZakiColors.LightBorder
    val track = if (isDark) V2ZakiColors.DarkTrack else V2ZakiColors.LightTrack
    val accent = fg
    val accentFg = if (isDark) V2ZakiColors.DarkBg else V2ZakiColors.LightSurface

    var snapshot by remember { mutableStateOf(V2ZakiSubscriptionHelper.loadSnapshot()) }
    var isRefreshingUsage by remember { mutableStateOf(false) }
    var showAddSubDialog by remember { mutableStateOf(false) }
    var isSavingSub by remember { mutableStateOf(false) }
    var addSubError by remember { mutableStateOf<String?>(null) }
    var lastRefreshMs by remember { mutableLongStateOf(0L) }

    fun syncSelectedToViewModel(snap: V2ZakiSnapshot) {
        val guid = snap.selectedGuid
        if (!guid.isNullOrEmpty() && guid != mainViewModel.uiState.value.selectedGuid) {
            mainViewModel.updateSelectedGuid(guid)
        }
    }

    fun triggerAutoRefresh() {
        val now = System.currentTimeMillis()
        if (isRefreshingUsage || isSavingSub || now - lastRefreshMs < 2000L) return
        val current = V2ZakiSubscriptionHelper.loadSnapshot()
        snapshot = current
        syncSelectedToViewModel(current)
        if (!current.hasSubscription) return

        lastRefreshMs = now
        isRefreshingUsage = true
        scope.launch {
            try {
                val updated = V2ZakiSubscriptionHelper.refreshActiveSubscription()
                snapshot = updated
                syncSelectedToViewModel(updated)
                mainViewModel.onAction(MainAction.RefreshGroups)
            } finally {
                isRefreshingUsage = false
            }
        }
    }

    // Automatically refresh subscription usage & configs every time the app/screen opens
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                triggerAutoRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.selectedGuid) {
        if (!uiState.selectedGuid.isNullOrEmpty() && uiState.selectedGuid != snapshot.selectedGuid) {
            snapshot = snapshot.copy(selectedGuid = uiState.selectedGuid)
        }
    }

    // Blank Add Subscription Dialog (never displays any info about previously added links)
    if (showAddSubDialog) {
        V2ZakiAddSubscriptionDialog(
            isSaving = isSavingSub,
            errorText = addSubError,
            surface = surface,
            surface2 = surface2,
            fg = fg,
            muted = muted,
            border = border,
            accent = accent,
            accentFg = accentFg,
            onDismiss = {
                if (!isSavingSub) {
                    showAddSubDialog = false
                    addSubError = null
                }
            },
            onSave = { rawUrl ->
                addSubError = null
                isSavingSub = true
                scope.launch {
                    val result = V2ZakiSubscriptionHelper.replaceSubscription(rawUrl)
                    isSavingSub = false
                    if (result.success) {
                        lastRefreshMs = System.currentTimeMillis()
                        snapshot = result.snapshot
                        syncSelectedToViewModel(result.snapshot)
                        mainViewModel.onAction(MainAction.RefreshGroups)
                        if (uiState.isRunning && !result.snapshot.selectedGuid.isNullOrEmpty()) {
                            onAction(MainAction.RestartService)
                        }
                        showAddSubDialog = false
                        AppNotificationManager.show(result.message)
                    } else {
                        addSubError = result.message
                    }
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Monochrome Top Bar: Brand left, ONLY [+] and [Theme] on right (no drawer, no overflow menu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // ZakiPanel 2x2 dot emblem + tracked wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                BrandDotsEmblem(color = fg)
                Text(
                    text = "V 2 Z A K I",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.2.sp,
                    color = fg
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // + Add Subscription Button
                MonochromeIconButton(
                    surface = surface,
                    border = border,
                    onClick = {
                        addSubError = null
                        showAddSubDialog = true
                    }
                ) {
                    PlusIcon(color = fg)
                }

                // Light / Dark Mode Toggle Button
                MonochromeIconButton(
                    surface = surface,
                    border = border,
                    onClick = { ThemeManager.toggleTheme() }
                ) {
                    ThemeIcon(isDark = isDark, color = fg)
                }
            }
        }

        // Hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(border)
        )

        // Single-Page Scrollable Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Remaining Data Volume Card (auto-updated on every open)
            item(key = "usage_card") {
                RemainingDataCard(
                    hasSubscription = snapshot.hasSubscription,
                    usageInfo = snapshot.usageInfo,
                    isRefreshing = isRefreshingUsage,
                    surface = surface,
                    fg = fg,
                    muted = muted,
                    border = border,
                    track = track,
                    accent = accent,
                    accentFg = accentFg,
                )
            }

            // 2. Connect / Disconnect Button
            item(key = "connect_button") {
                val activeConfig = snapshot.configs.firstOrNull { it.guid == snapshot.selectedGuid }
                ConnectControlButton(
                    isRunning = uiState.isRunning,
                    hasConfig = snapshot.configs.isNotEmpty(),
                    activeConfigName = activeConfig?.name,
                    surface = surface,
                    surface2 = surface2,
                    fg = fg,
                    muted = muted,
                    border = border,
                    track = track,
                    accent = accent,
                    accentFg = accentFg,
                    onClick = {
                        if (!uiState.isRunning && snapshot.configs.isEmpty()) {
                            AppNotificationManager.show("Tap + to add a subscription first")
                        } else {
                            snapshot.selectedGuid?.takeIf { it.isNotEmpty() }?.let { guid ->
                                mainViewModel.updateSelectedGuid(guid)
                            }
                            onAction(MainAction.ToggleService)
                        }
                    }
                )
            }

            // 3. Configs Header
            item(key = "configs_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CONFIGURATIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                        color = muted
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = surface2,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Text(
                            text = snapshot.configs.size.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 4. Read-Only Config Cards (ONLY Name, Server Address, and Port)
            if (snapshot.configs.isEmpty()) {
                item(key = "empty_configs") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = surface,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No configurations yet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap the + button above to import your subscription link",
                                fontSize = 12.sp,
                                color = muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = snapshot.configs,
                    key = { it.guid }
                ) { item ->
                    val isSelected = item.guid == snapshot.selectedGuid
                    ReadOnlyConfigCard(
                        item = item,
                        selected = isSelected,
                        surface = surface,
                        surface2 = surface2,
                        fg = fg,
                        muted = muted,
                        border = border,
                        onSelect = {
                            if (item.guid != snapshot.selectedGuid) {
                                snapshot = snapshot.copy(selectedGuid = item.guid)
                                onAction(MainAction.SelectServer(item.guid))
                            }
                        }
                    )
                }
            }

            // 5. Persistent Minimal Footer (unified with ZakiPanel)
            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Design and Development",
                        fontSize = 11.sp,
                        color = muted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Hassan Zakizadeh",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RemainingDataCard(
    hasSubscription: Boolean,
    usageInfo: SubscriptionUsageInfo?,
    isRefreshing: Boolean,
    surface: Color,
    fg: Color,
    muted: Color,
    border: Color,
    track: Color,
    accent: Color,
    accentFg: Color,
) {
    val total = usageInfo?.total ?: 0L
    val used = usageInfo?.used ?: 0L
    val expire = usageInfo?.expire ?: 0L
    val hasLimit = usageInfo != null && total > 0L
    val remaining = if (hasLimit) (total - used).coerceAtLeast(0L) else 0L
    val remainingFraction = if (hasLimit) {
        (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    } else if (hasSubscription && usageInfo != null) {
        1f
    } else {
        0f
    }
    val remainingPercent = (remainingFraction * 100f).roundToInt()

    val heroText = when {
        !hasSubscription -> "—"
        usageInfo == null -> "Active"
        total > 0L -> formatBytes(remaining)
        else -> "Unlimited"
    }

    val capsuleLabel = when {
        !hasSubscription -> "No Data"
        usageInfo == null -> "Synced"
        total > 0L -> "$remainingPercent% Left"
        else -> "Unlimited"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REMAINING DATA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = muted
                )
                if (isRefreshing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = muted
                        )
                        Text(
                            text = "Updating",
                            fontSize = 11.sp,
                            color = muted
                        )
                    }
                } else if (hasSubscription && expire > 0L) {
                    Text(
                        text = "Exp ${formatExpiryDate(expire)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = muted
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = heroText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ZakiPanel Signature Capsule Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(track)
            ) {
                val fillFraction = when {
                    !hasSubscription -> 0f
                    hasLimit -> remainingFraction.coerceIn(0.24f, 1f)
                    else -> 1f
                }
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = capsuleLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentFg,
                            maxLines = 1
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Add a subscription to view remaining traffic",
                            fontSize = 11.sp,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (hasSubscription && usageInfo != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Used", fontSize = 11.sp, color = muted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatBytes(used),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Total Quota", fontSize = 11.sp, color = muted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (total > 0L) formatBytes(total) else "Unlimited",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectControlButton(
    isRunning: Boolean,
    hasConfig: Boolean,
    activeConfigName: String?,
    surface: Color,
    surface2: Color,
    fg: Color,
    muted: Color,
    border: Color,
    track: Color,
    accent: Color,
    accentFg: Color,
    onClick: () -> Unit,
) {
    val containerColor = if (isRunning) surface else accent
    val contentColor = if (isRunning) fg else accentFg
    val strokeBorder = if (isRunning) BorderStroke(1.5.dp, fg) else BorderStroke(1.dp, accent)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = strokeBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRunning) fg else accentFg.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PowerIcon(color = if (isRunning) accentFg else contentColor)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRunning) "Disconnect" else "Connect",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            isRunning && !activeConfigName.isNullOrBlank() -> activeConfigName
                            isRunning -> "Tunnel active"
                            hasConfig && !activeConfigName.isNullOrBlank() -> "Ready · $activeConfigName"
                            else -> "Add a subscription to connect"
                        },
                        fontSize = 12.sp,
                        color = if (isRunning) muted else contentColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Minimal status pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isRunning) surface2 else accentFg.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, if (isRunning) border else Color.Transparent)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) fg else contentColor.copy(alpha = 0.65f))
                    )
                    Text(
                        text = if (isRunning) "ON" else "OFF",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (isRunning) fg else contentColor
                    )
                }
            }
        }
    }
}

/**
 * Strictly read-only config card.
 * Displays ONLY Name, Server Address, and Port — zero edit, share, copy, or delete actions.
 */
@Composable
private fun ReadOnlyConfigCard(
    item: V2ZakiConfigSummary,
    selected: Boolean,
    surface: Color,
    surface2: Color,
    fg: Color,
    muted: Color,
    border: Color,
    onSelect: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) fg else border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.address,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = surface2,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Text(
                            text = ":${item.port}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Minimal monochrome selection indicator
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) fg else Color.Transparent)
                    .padding(1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (selected) {
                        drawCircle(color = surface, radius = size.minDimension * 0.24f)
                    } else {
                        drawCircle(
                            color = border,
                            radius = size.minDimension * 0.45f,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Privacy-strict subscription input dialog.
 * Always initializes completely empty and never reveals any previous subscription link or details.
 */
@Composable
private fun V2ZakiAddSubscriptionDialog(
    isSaving: Boolean,
    errorText: String?,
    surface: Color,
    surface2: Color,
    fg: Color,
    muted: Color,
    border: Color,
    accent: Color,
    accentFg: Color,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var urlInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Add Subscription",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter a subscription link to load your configurations.",
                    fontSize = 12.sp,
                    color = muted
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "https://...",
                            color = muted,
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isSaving && urlInput.isNotBlank()) {
                                onSave(urlInput)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = fg,
                        unfocusedBorderColor = border,
                        focusedContainerColor = surface2,
                        unfocusedContainerColor = surface2,
                        focusedTextColor = fg,
                        unfocusedTextColor = fg,
                        cursorColor = fg,
                    )
                )

                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = surface2,
                        border = BorderStroke(1.dp, fg)
                    ) {
                        Text(
                            text = errorText,
                            fontSize = 12.sp,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSaving, onClick = onDismiss),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSaving && urlInput.isNotBlank()) {
                                onSave(urlInput)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (!isSaving && urlInput.isNotBlank()) accent else accent.copy(alpha = 0.4f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accentFg
                                )
                            } else {
                                Text(
                                    text = "Save",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// Minimal Monochrome Vector Icons (Zero external icon library dependency)
// =====================================================================

@Composable
private fun MonochromeIconButton(
    surface: Color,
    border: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun BrandDotsEmblem(color: Color) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val r = 2.dp.toPx()
        val p1 = r
        val p2 = size.width - r
        drawCircle(color, r, Offset(p1, p1))
        drawCircle(color, r, Offset(p2, p1))
        drawCircle(color, r, Offset(p1, p2))
        drawCircle(color, r, Offset(p2, p2))
    }
}

@Composable
private fun PlusIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 2.dp.toPx()
        val mid = size.width / 2f
        drawLine(color, Offset(mid, 1.dp.toPx()), Offset(mid, size.height - 1.dp.toPx()), stroke, StrokeCap.Round)
        drawLine(color, Offset(1.dp.toPx(), mid), Offset(size.width - 1.dp.toPx(), mid), stroke, StrokeCap.Round)
    }
}

@Composable
private fun ThemeIcon(isDark: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(17.dp)) {
        val stroke = 1.8.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        if (isDark) {
            // Minimal Sun icon (switch to Light mode)
            val r = size.minDimension * 0.20f
            drawCircle(color, r, Offset(cx, cy), style = Stroke(width = stroke))
            val inner = size.minDimension * 0.34f
            val outer = size.minDimension * 0.47f
            for (i in 0 until 8) {
                val angle = Math.toRadians(i * 45.0)
                val x1 = cx + (inner * cos(angle)).toFloat()
                val y1 = cy + (inner * sin(angle)).toFloat()
                val x2 = cx + (outer * cos(angle)).toFloat()
                val y2 = cy + (outer * sin(angle)).toFloat()
                drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke, StrokeCap.Round)
            }
        } else {
            // Minimal Crescent Moon icon (switch to Dark mode)
            val r = size.minDimension * 0.38f
            drawArc(
                color = color,
                startAngle = 40f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = 110f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.35f, cy - r * 0.85f),
                size = Size(r * 1.5f, r * 1.5f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun PowerIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 2.1.dp.toPx()
        val pad = 2.dp.toPx()
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2f, size.height - pad * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, 1.dp.toPx()),
            end = Offset(size.width / 2f, size.height * 0.48f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val idx = (log(bytes.toDouble(), 1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = bytes.toDouble() / 1024.0.pow(idx.toDouble())
    val pattern = when {
        value >= 100.0 -> "%.0f %s"
        value >= 10.0 -> "%.1f %s"
        else -> "%.2f %s"
    }
    return String.format(Locale.US, pattern, value, units[idx])
}

private fun formatExpiryDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Never"
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        sdf.format(Date(epochSeconds * 1000L))
    }.getOrDefault("—")
}
