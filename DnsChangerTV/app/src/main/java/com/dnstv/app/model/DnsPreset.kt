package com.dnstv.app.model

import java.io.Serializable

enum class ProfileCategory(val title: String) {
    DEFAULT("Default"),
    AD_BLOCKING("Ad Blocking"),
    GAMING("Gaming"),
    PRIVACY("Privacy"),
    FAMILY("Family"),
    CUSTOM("Custom")
}

data class DnsPreset(
    val id: String,
    val name: String,
    val primary: String,
    val secondary: String = "",
    val ipv6Primary: String = "",
    val ipv6Secondary: String = "",
    val description: String = "",
    val category: ProfileCategory = ProfileCategory.DEFAULT,
    val isBuiltIn: Boolean = true
) : Serializable {

    val isDoH: Boolean
        get() = primary.startsWith("https://", ignoreCase = true) ||
                primary.startsWith("http://", ignoreCase = true)

    val displayAddress: String
        get() = if (isDoH) {
            primary
        } else if (secondary.isNotBlank()) {
            "$primary  •  $secondary"
        } else {
            primary
        }

    val displayIpv6: String
        get() = if (ipv6Secondary.isNotBlank()) {
            "$ipv6Primary  •  $ipv6Secondary"
        } else {
            ipv6Primary
        }

    companion object {
        const val PRESET_DEFAULT = "default_system"
        const val PRESET_ADGUARD = "adguard_adblock"
        const val PRESET_VORTEX_SHIELD = "vortex_shield"
        const val PRESET_CLOUDFLARE_GAMING = "cloudflare_gaming"
        const val PRESET_QUAD9_PRIVACY = "quad9_privacy"
        const val PRESET_FAMILY = "cleanbrowsing_family"
        const val PRESET_GOOGLE = "google_dns"
        const val PRESET_NEXTDNS = "nextdns"
        const val PRESET_CUSTOM = "custom_profile"

        val BUILT_IN_PROFILES = listOf(
            DnsPreset(
                id = PRESET_VORTEX_SHIELD,
                name = "VortexShield DNS",
                primary = "94.140.14.14",
                secondary = "94.140.15.15",
                ipv6Primary = "2a10:50c0::ad1:ff",
                ipv6Secondary = "2a10:50c0::ad2:ff",
                description = "High-protection anti-tracker and ad-blocking DNS",
                category = ProfileCategory.AD_BLOCKING,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_CLOUDFLARE_GAMING,
                name = "Cloudflare (Gaming)",
                primary = "1.1.1.1",
                secondary = "1.0.0.1",
                ipv6Primary = "2606:4700:4700::1111",
                ipv6Secondary = "2606:4700:4700::1001",
                description = "Lowest jitter & fastest ping for gaming and real-time streams",
                category = ProfileCategory.GAMING,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_QUAD9_PRIVACY,
                name = "Quad9 Security & Privacy",
                primary = "9.9.9.9",
                secondary = "149.112.112.112",
                ipv6Primary = "2620:fe::fe",
                ipv6Secondary = "2620:fe::9",
                description = "Malware blocking with strict Swiss privacy standards",
                category = ProfileCategory.PRIVACY,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_ADGUARD,
                name = "AdGuard DNS",
                primary = "94.140.14.14",
                secondary = "94.140.15.15",
                ipv6Primary = "2a10:50c0::ad1:ff",
                ipv6Secondary = "2a10:50c0::ad2:ff",
                description = "System-wide ad, banner, and pop-up blocking",
                category = ProfileCategory.AD_BLOCKING,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_FAMILY,
                name = "CleanBrowsing Family",
                primary = "185.228.168.168",
                secondary = "185.228.169.168",
                ipv6Primary = "2a0d:2a00:1::",
                ipv6Secondary = "2a0d:2a00:2::",
                description = "Enforces safe search and blocks adult & malicious sites",
                category = ProfileCategory.FAMILY,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_GOOGLE,
                name = "Google Public DNS",
                primary = "8.8.8.8",
                secondary = "8.8.4.4",
                ipv6Primary = "2001:4860:4860::8888",
                ipv6Secondary = "2001:4860:4860::8844",
                description = "Global high-resiliency public DNS infrastructure",
                category = ProfileCategory.DEFAULT,
                isBuiltIn = true
            ),
            DnsPreset(
                id = PRESET_NEXTDNS,
                name = "NextDNS",
                primary = "45.90.28.0",
                secondary = "45.90.30.0",
                ipv6Primary = "2a07:a8c0::",
                ipv6Secondary = "2a07:a8c1::",
                description = "Cloud-managed secure DNS with customizable filters",
                category = ProfileCategory.PRIVACY,
                isBuiltIn = true
            )
        )
    }
}
