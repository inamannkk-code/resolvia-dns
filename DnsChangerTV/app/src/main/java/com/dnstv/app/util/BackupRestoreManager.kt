package com.dnstv.app.util

import android.content.Context
import com.dnstv.app.model.DnsPreset
import com.dnstv.app.model.ProfileCategory
import org.json.JSONArray
import org.json.JSONObject

object BackupRestoreManager {

    fun exportToJson(context: Context): String {
        val prefs = DnsPreferences(context)
        val root = JSONObject()
        root.put("version", 1)
        root.put("appName", "Resolvia")
        root.put("company", "Craact Technologies")
        root.put("timestamp", System.currentTimeMillis())
        root.put("selectedPresetId", prefs.selectedPresetId)
        root.put("autoStartOnBoot", prefs.isAutoStartOnBoot)
        root.put("threatProtectionEnabled", prefs.isThreatProtectionEnabled)

        val customPresets = prefs.getCustomPresets()
        val array = JSONArray()
        for (item in customPresets) {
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
        root.put("customProfiles", array)
        return root.toString(2)
    }

    fun importFromJson(context: Context, jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            val prefs = DnsPreferences(context)

            if (root.has("autoStartOnBoot")) {
                prefs.isAutoStartOnBoot = root.getBoolean("autoStartOnBoot")
            }
            if (root.has("threatProtectionEnabled")) {
                prefs.isThreatProtectionEnabled = root.getBoolean("threatProtectionEnabled")
            }

            if (root.has("customProfiles")) {
                val array = root.getJSONArray("customProfiles")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val catName = obj.optString("category", ProfileCategory.CUSTOM.name)
                    val cat = try {
                        ProfileCategory.valueOf(catName)
                    } catch (_: Exception) {
                        ProfileCategory.CUSTOM
                    }
                    val preset = DnsPreset(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        primary = obj.getString("primary"),
                        secondary = obj.optString("secondary", ""),
                        ipv6Primary = obj.optString("ipv6Primary", ""),
                        ipv6Secondary = obj.optString("ipv6Secondary", ""),
                        description = obj.optString("description", "Imported profile"),
                        category = cat,
                        isBuiltIn = false
                    )
                    prefs.saveCustomPreset(preset)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
