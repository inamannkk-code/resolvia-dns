package com.dnstv.app.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.dnstv.app.service.DnsVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress

data class HealthReport(
    val isNetworkConnected: Boolean,
    val networkType: String,
    val isVpnActive: Boolean,
    val activeDnsServer: String,
    val latencyMs: Long,
    val healthGrade: String, // Excellent, Good, Warning, Critical
    val diagnostics: List<String>,
    val suggestedFix: String
)

object ConnectionHealthCheck {

    suspend fun runDiagnostic(context: Context): HealthReport = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        var networkType = "Unknown / Disconnected"
        var isConnected = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(network)
            if (caps != null) {
                isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                networkType = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi (Wireless)"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet (Wired LAN)"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular / Mobile Data"
                    else -> "Active Network"
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val info = cm.activeNetworkInfo
            isConnected = info?.isConnected == true
            networkType = info?.typeName ?: "Unknown"
        }

        val prefs = DnsPreferences(context)
        val activePreset = prefs.getActivePreset()
        val isVpnRunning = DnsVpnService.isRunning

        val diagnostics = mutableListOf<String>()
        var latency: Long = -1
        var suggestedFix = "Everything is running smoothly."
        var grade = "Good"

        if (!isConnected) {
            grade = "Critical"
            diagnostics.add("No active Internet connection detected on $networkType.")
            suggestedFix = "Check your TV network cables or Wi-Fi router connection."
        } else {
            diagnostics.add("Network interface: $networkType (Online)")

            val start = System.currentTimeMillis()
            try {
                val ips = InetAddress.getAllByName("cloudflare.com")
                latency = System.currentTimeMillis() - start
                diagnostics.add("DNS lookup succeeded in ${latency}ms (Resolved ${ips.size} addresses).")

                if (latency < 30) {
                    grade = "Excellent"
                    suggestedFix = "Your DNS connection is optimal and ultra-responsive."
                } else if (latency < 80) {
                    grade = "Good"
                    suggestedFix = "Acceptable response time for media streaming."
                } else {
                    grade = "Warning"
                    suggestedFix = "High DNS latency detected. Switch to the Gaming profile (Cloudflare 1.1.1.1) to lower ping."
                }
            } catch (e: Exception) {
                grade = "Critical"
                diagnostics.add("DNS lookup timed out or failed: ${e.message}")
                suggestedFix = "DNS provider appears unreachable. Tap 'Restore Original Settings' or switch to Google/Cloudflare."
            }
        }

        if (isVpnRunning) {
            diagnostics.add("Resolvia Tunnel: Active and filtering queries through ${activePreset.name}.")
        } else {
            diagnostics.add("Resolvia Tunnel: Inactive (Using ISP system default DNS).")
        }

        HealthReport(
            isNetworkConnected = isConnected,
            networkType = networkType,
            isVpnActive = isVpnRunning,
            activeDnsServer = activePreset.name,
            latencyMs = latency,
            healthGrade = grade,
            diagnostics = diagnostics,
            suggestedFix = suggestedFix
        )
    }
}
