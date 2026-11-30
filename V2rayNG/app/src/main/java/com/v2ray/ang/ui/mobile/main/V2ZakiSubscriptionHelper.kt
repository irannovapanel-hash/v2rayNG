package com.v2ray.ang.ui.mobile.main

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.dto.entities.SubscriptionUsageInfo
import com.v2ray.ang.handler.AngConfigManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.handler.SubscriptionInfoParser
import com.v2ray.ang.handler.SubscriptionUpdater
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers

/**
 * Minimal read-only config projection shown in the V2Zaki UI.
 * Deliberately excludes UUIDs, secrets, share links, and editable parameters.
 */
data class V2ZakiConfigSummary(
    val guid: String,
    val name: String,
    val address: String,
    val port: String,
)

/**
 * Privacy-preserving snapshot for the single-page UI.
 * Never exposes the saved subscription URL or credentials to the UI layer.
 */
data class V2ZakiSnapshot(
    val hasSubscription: Boolean = false,
    val usageInfo: SubscriptionUsageInfo? = null,
    val configs: List<V2ZakiConfigSummary> = emptyList(),
    val selectedGuid: String? = null,
)

data class V2ZakiSubResult(
    val success: Boolean,
    val message: String,
    val snapshot: V2ZakiSnapshot,
)

object V2ZakiSubscriptionHelper {

    fun loadSnapshot(): V2ZakiSnapshot {
        val activeSubs = MmkvManager.decodeSubscriptions()
            .filter { it.subscription.enabled && it.subscription.url.isNotBlank() }

        val activeSub = activeSubs.lastOrNull()
        val guidList = if (activeSub != null) {
            MmkvManager.decodeServerList(activeSub.guid)
        } else {
            MmkvManager.decodeAllServerList()
        }

        val configs = guidList.mapNotNull { guid ->
            val profile = MmkvManager.decodeServerConfig(guid) ?: return@mapNotNull null
            val displayName = profile.remarks.trim().ifEmpty { "Config" }
            val displayAddress = profile.server?.trim().orEmpty().ifEmpty { "—" }
            val displayPort = profile.serverPort?.trim().orEmpty().ifEmpty { "—" }
            V2ZakiConfigSummary(
                guid = guid,
                name = displayName,
                address = displayAddress,
                port = displayPort,
            )
        }

        var selected = MmkvManager.getSelectServer()
        if (configs.isNotEmpty() && (selected.isNullOrEmpty() || configs.none { it.guid == selected })) {
            selected = configs.first().guid
            MmkvManager.setSelectServer(selected)
        }

        return V2ZakiSnapshot(
            hasSubscription = activeSub != null,
            usageInfo = activeSub?.subscription?.usageInfo,
            configs = configs,
            selectedGuid = selected,
        )
    }

    /**
     * Fetches a newly provided subscription URL privately.
     * Replaces the previous subscription atomically ONLY if the new link succeeds;
     * if fetching fails, existing working configs remain intact.
     */
    suspend fun replaceSubscription(rawUrl: String): V2ZakiSubResult = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isEmpty()) {
            return@withContext V2ZakiSubResult(false, "Please enter a subscription link", loadSnapshot())
        }

        val normalizedUrl = runCatching { HttpUtil.toIdnUrl(cleanUrl) }.getOrDefault(cleanUrl)
        val hasHttpScheme = normalizedUrl.startsWith("https://", ignoreCase = true) ||
            normalizedUrl.startsWith("http://", ignoreCase = true)
        if (!hasHttpScheme || !Utils.isValidUrl(normalizedUrl)) {
            return@withContext V2ZakiSubResult(false, "Invalid subscription URL", loadSnapshot())
        }

        val fetchResult = fetchSubscriptionContent(normalizedUrl)
        if (!fetchResult.reachedServer) {
            return@withContext V2ZakiSubResult(
                false,
                "Could not connect to subscription server",
                loadSnapshot()
            )
        }

        val newSubId = Utils.getUuid()
        val newSubItem = SubscriptionItem(
            remarks = "V2Zaki",
            url = normalizedUrl,
            enabled = true,
            lastUpdated = System.currentTimeMillis(),
            autoUpdate = false,
            allowInsecureUrl = normalizedUrl.startsWith("http://", ignoreCase = true),
            usageInfo = fetchResult.usageInfo,
        )
        MmkvManager.encodeSubscription(newSubId, newSubItem)

        val parsedCount = if (fetchResult.body.isNotBlank()) {
            AngConfigManager.importBatchConfig(fetchResult.body, newSubId, false).first
        } else {
            0
        }

        if (parsedCount <= 0 && fetchResult.usageInfo == null) {
            // Roll back temporary entry; preserve previous working subscription
            MmkvManager.removeSubscription(newSubId)
            return@withContext V2ZakiSubResult(
                false,
                "No valid configs found in subscription",
                loadSnapshot()
            )
        }

        // Persist fresh usageInfo & timestamp on the new subscription
        newSubItem.lastUpdated = System.currentTimeMillis()
        newSubItem.usageInfo = fetchResult.usageInfo
        MmkvManager.encodeSubscription(newSubId, newSubItem)

        // Atomically remove all previous subscriptions and ungrouped servers
        MmkvManager.decodeSubscriptions()
            .filter { it.guid != newSubId }
            .forEach { old ->
                SubscriptionUpdater.cancelOne(subId = old.guid)
                MmkvManager.removeSubscription(old.guid)
            }
        MmkvManager.removeServerViaSubid(AppConfig.DEFAULT_SUBSCRIPTION_ID)

        val newServerGuids = MmkvManager.decodeServerList(newSubId)
        if (newServerGuids.isNotEmpty()) {
            MmkvManager.setSelectServer(newServerGuids.first())
        }

        val snapshot = loadSnapshot()
        val msg = if (parsedCount > 0) {
            "Subscription updated ($parsedCount config${if (parsedCount == 1) "" else "s"})"
        } else {
            "Subscription added"
        }
        V2ZakiSubResult(true, msg, snapshot)
    }

    /**
     * Silently refreshes usage info and configs for the active subscription on every app open.
     * Never wipes cached usage or configs if the device is temporarily offline.
     */
    suspend fun refreshActiveSubscription(): V2ZakiSnapshot = withContext(Dispatchers.IO) {
        val activeSub = MmkvManager.decodeSubscriptions()
            .lastOrNull { it.subscription.enabled && it.subscription.url.isNotBlank() }
            ?: return@withContext loadSnapshot()

        val url = runCatching { HttpUtil.toIdnUrl(activeSub.subscription.url) }
            .getOrDefault(activeSub.subscription.url)
        val fetchResult = fetchSubscriptionContent(url)
        if (!fetchResult.reachedServer) {
            return@withContext loadSnapshot()
        }

        // Update configs if payload contains valid entries (MmkvManager preserves selected server automatically)
        if (fetchResult.body.isNotBlank()) {
            AngConfigManager.importBatchConfig(fetchResult.body, activeSub.guid, false)
        }

        // Always update usageInfo and lastUpdated when the server responded (including when remaining = 0)
        val latestSub = MmkvManager.decodeSubscription(activeSub.guid) ?: activeSub.subscription
        latestSub.lastUpdated = System.currentTimeMillis()
        if (fetchResult.usageInfo != null) {
            latestSub.usageInfo = fetchResult.usageInfo
        }
        MmkvManager.encodeSubscription(activeSub.guid, latestSub)

        loadSnapshot()
    }

    private data class FetchResult(
        val reachedServer: Boolean,
        val body: String,
        val usageInfo: SubscriptionUsageInfo?,
    )

    private fun fetchSubscriptionContent(url: String): FetchResult {
        var usageInfo: SubscriptionUsageInfo? = null
        var gotHeaders = false

        val captureHeaders: (Headers) -> Unit = { headers ->
            gotHeaders = true
            usageInfo = SubscriptionInfoParser.parse(
                userInfo = headers["Subscription-Userinfo"],
                profileTitle = headers["Profile-Title"],
                supportUrl = headers["Support-Url"],
                webPageUrl = headers["Profile-Web-Page-Url"],
            )
        }

        val proxyUsername = SettingsManager.getSocksUsername()
        val proxyPassword = SettingsManager.getSocksPassword()

        // 1. Try via local proxy first (in case VPN is currently active)
        var body = try {
            val httpPort = SettingsManager.getHttpPort()
            HttpUtil.getUrlContentWithUserAgent(
                UrlContentRequest(
                    url = url,
                    timeout = 12000,
                    httpPort = httpPort,
                    proxyUsername = proxyUsername,
                    proxyPassword = proxyPassword
                ),
                captureHeaders
            )
        } catch (e: Exception) {
            LogUtil.d(AppConfig.TAG, "V2Zaki sub fetch via local proxy skipped: ${e.message}")
            ""
        }

        // 2. Fallback to direct network connection
        if (!gotHeaders && body.isEmpty()) {
            body = try {
                HttpUtil.getUrlContentWithUserAgent(
                    UrlContentRequest(
                        url = url,
                        timeout = 15000
                    ),
                    captureHeaders
                )
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "V2Zaki direct subscription fetch failed", e)
                ""
            }
        }

        return FetchResult(
            reachedServer = gotHeaders || body.isNotEmpty(),
            body = body,
            usageInfo = usageInfo,
        )
    }
}
