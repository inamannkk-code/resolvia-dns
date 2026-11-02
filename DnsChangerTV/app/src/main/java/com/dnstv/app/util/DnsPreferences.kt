package com.dnstv.app.util

import android.content.Context
import android.content.SharedPreferences
import com.dnstv.app.model.DnsPreset
import com.dnstv.app.model.ProfileCategory
import org.json.JSONArray
import org.json.JSONObject

class DnsPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    var isDnsActive: Boolean
        get() = prefs.getBoolean(KEY_DNS_ACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_DNS_ACTIVE, value).apply()

    var isAutoStartOnBoot: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BOOT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_BOOT, value).apply()

    var isThreatProtectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_THREAT_PROTECT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_THREAT_PROTECT, value).apply()
            ThreatFilter.isEnabled = value
        }

    var isAutoNetworkDetect: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NET_DETECT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_NET_DETECT, value).apply()

    var selectedPresetId: String
        get() = prefs.getString(KEY_SELECTED_PRESET_ID, DnsPreset.PRESET_VORTEX_SHIELD) ?: DnsPreset.PRESET_VORTEX_SHIELD
        set(value) = prefs.edit().putString(KEY_SELECTED_PRESET_ID, value).apply()

    var customPrimary: String
        get() = prefs.getString(KEY_CUSTOM_PRIMARY, "94.140.14.14") ?: "94.140.14.14"
        set(value) = prefs.edit().putString(KEY_CUSTOM_PRIMARY, value.trim()).apply()

    var customSecondary: String
        get() = prefs.getString(KEY_CUSTOM_SECONDARY, "94.140.15.15") ?: "94.140.15.15"
        set(value) = prefs.edit().putString(KEY_CUSTOM_SECONDARY, value.trim()).apply()

    var customIpv6Primary: String
        get() = prefs.getString(KEY_CUSTOM_IPV6_P, "2a10:50c0::ad1:ff") ?: "2a10:50c0::ad1:ff"
        set(value) = prefs.edit().putString(KEY_CUSTOM_IPV6_P, value.trim()).apply()

    var customIpv6Secondary: String
        get() = prefs.getString(KEY_CUSTOM_IPV6_S, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_IPV6_S, value.trim()).apply()

    var customName: String
        get() = prefs.getString(KEY_CUSTOM_NAME, "Custom Profile") ?: "Custom Profile"
        set(value) = prefs.edit().putString(KEY_CUSTOM_NAME, value.trim()).apply()

    fun getActivePreset(): DnsPreset {
        val presetId = selectedPresetId
        val builtIn = DnsPreset.BUILT_IN_PROFILES.firstOrNull { it.id == presetId }
        if (builtIn != null) {
            return builtIn
        }

        val customList = getCustomPresets()
        val customMatch = customList.firstOrNull { it.id == presetId }
        if (customMatch != null) {
            return customMatch
        }

        return DnsPreset(
            id = DnsPreset.PRESET_CUSTOM,
            name = customName.ifBlank { "Custom Profile" },
            primary = customPrimary,
            secondary = customSecondary,
            ipv6Primary = customIpv6Primary,
            ipv6Secondary = customIpv6Secondary,
            description = "User-defined DNS profile",
            category = ProfileCategory.CUSTOM,
            isBuiltIn = false
        )
    }

    fun saveCustomPreset(preset: DnsPreset) {
        val list = getCustomPresets().toMutableList()
        val existingIndex = list.indexOfFirst { it.id == preset.id }
        if (existingIndex >= 0) {
            list[existingIndex] = preset
        } else {
            list.add(0, preset)
        }
        saveCustomPresets(list)
    }

    fun deleteCustomPreset(presetId: String) {
        val list = getCustomPresets().filter { it.id != presetId }
        saveCustomPresets(list)
    }

    fun getCustomPresets(): List<DnsPreset> {
        val json = prefs.getString(KEY_CUSTOM_PRESETS_JSON, null) ?: return emptyList()
        val result = mutableListOf<DnsPreset>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catName = obj.optString("category", ProfileCategory.CUSTOM.name)
                val cat = try {
                    ProfileCategory.valueOf(catName)
                } catch (_: Exception) {
                    ProfileCategory.CUSTOM
                }
                result.add(
                    DnsPreset(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        primary = obj.getString("primary"),
                        secondary = obj.optString("secondary", ""),
                        ipv6Primary = obj.optString("ipv6Primary", ""),
                        ipv6Secondary = obj.optString("ipv6Secondary", ""),
                        description = obj.optString("description", "Custom user DNS"),
                        category = cat,
                        isBuiltIn = false
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun saveCustomPresets(list: List<DnsPreset>) {
        val array = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("primary", item.primary)
            obj.put("secondary", item.secondary)
            obj.put("ipv6Primary", item.ipv6Primary)
            obj.put("ipv6Secondary", item.ipv6Secondary)
            obj.put("description", item.description)
            obj.put("category", item.category.name)
            array.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS_JSON, array.toString()).apply()
    }

    companion object {
        private const val PREF_FILE = "resolvia_settings"
        private const val KEY_DNS_ACTIVE = "dns_is_active"
        private const val KEY_AUTO_BOOT = "auto_boot_enabled"
        private const val KEY_THREAT_PROTECT = "threat_protect_enabled"
        private const val KEY_AUTO_NET_DETECT = "auto_net_detect"
        private const val KEY_SELECTED_PRESET_ID = "selected_preset_id"
        private const val KEY_CUSTOM_PRIMARY = "custom_primary"
        private const val KEY_CUSTOM_SECONDARY = "custom_secondary"
        private const val KEY_CUSTOM_IPV6_P = "custom_ipv6_primary"
        private const val KEY_CUSTOM_IPV6_S = "custom_ipv6_secondary"
        private const val KEY_CUSTOM_NAME = "custom_name"
        private const val KEY_CUSTOM_PRESETS_JSON = "custom_presets_json"
    }
}
