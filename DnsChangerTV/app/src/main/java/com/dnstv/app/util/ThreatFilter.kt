package com.dnstv.app.util

import java.util.concurrent.atomic.AtomicInteger

object ThreatFilter {

    private val blockedCount = AtomicInteger(0)
    var isEnabled: Boolean = true

    // Built-in list of common telemetry, tracking, and malware domain keywords/suffixes
    private val blockedSuffixes = hashSetOf(
        "doubleclick.net",
        "google-analytics.com",
        "googletagmanager.com",
        "app-measurement.com",
        "telemetry.mozilla.org",
        "scorecardresearch.com",
        "quantserve.com",
        "adnxs.com",
        "advertising.com",
        "criteo.com",
        "outbrain.com",
        "taboola.com",
        "branch.io",
        "adjust.com",
        "appsflyer.com",
        "mixpanel.com",
        "chartbeat.net",
        "hotjar.com",
        "trafficjunky.com",
        "flashtalking.com",
        "popads.net",
        "propellerads.com",
        "smartadserver.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "inmobi.com",
        "vungle.com",
        "unityads.unity3d.com",
        "adcolony.com",
        "applovin.com",
        "ironsrc.com",
        "chartboost.com",
        "tracking.samsungcloud.com",
        "smetrics.samsung.com",
        "device-metrics-us.amazon.com",
        "fls-na.amazon.com",
        "scribe.twitter.com"
    )

    fun isDomainBlocked(domain: String): Boolean {
        if (!isEnabled || domain.isBlank()) return false
        val clean = domain.trim().lowercase().removeSuffix(".")
        if (blockedSuffixes.contains(clean)) {
            blockedCount.incrementAndGet()
            return true
        }
        for (suffix in blockedSuffixes) {
            if (clean.endsWith(".$suffix")) {
                blockedCount.incrementAndGet()
                return true
            }
        }
        return false
    }

    fun getBlockedCount(): Int = blockedCount.get()

    fun resetCount() {
        blockedCount.set(0)
    }
}
