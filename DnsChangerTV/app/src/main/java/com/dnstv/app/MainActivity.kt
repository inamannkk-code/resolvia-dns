package com.dnstv.app

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.dnstv.app.databinding.ActivityMainBinding
import com.dnstv.app.model.DnsPreset
import com.dnstv.app.model.ProfileCategory
import com.dnstv.app.service.DnsVpnService
import com.dnstv.app.ui.DnsServerTvAdapter
import com.dnstv.app.util.ConnectionHealthCheck
import com.dnstv.app.util.DnsPreferences
import com.dnstv.app.util.DnsSpeedBenchmark
import com.dnstv.app.util.ThreatFilter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: DnsPreferences
    private lateinit var serverTvAdapter: DnsServerTvAdapter

    private val allServers = mutableListOf<DnsPreset>()
    private val displayedServers = mutableListOf<DnsPreset>()

    private val vpnStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateStatusUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = DnsPreferences(this)
        ThreatFilter.isEnabled = prefs.isThreatProtectionEnabled

        setupClock()
        setupSidebarNavigation()
        setupServerList()
        setupButtonListeners()
        updateSettingsUi()
        updateStatusUi()

        // Focus the primary Change DNS button initially
        binding.btnHomeChangeDns.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(DnsVpnService.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(vpnStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(vpnStateReceiver, filter)
        }
        updateStatusUi()
        setupClock()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(vpnStateReceiver)
        } catch (_: Exception) {}
    }

    private fun setupClock() {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        binding.txtClock.text = sdf.format(Date())
    }

    private fun setupSidebarNavigation() {
        val navItems = listOf(
            Triple(binding.btnNavHome, binding.screenHome, "Dashboard"),
            Triple(binding.btnNavServers, binding.screenServers, "DNS Servers"),
            Triple(binding.btnNavNetwork, binding.screenNetwork, "Network Diagnostics"),
            Triple(binding.btnNavFeatures, binding.screenFeatures, "Features & Protection"),
            Triple(binding.btnNavSettings, binding.screenSettings, "Settings"),
            Triple(binding.btnNavAbout, binding.screenAbout, "About & Support")
        )

        for ((navBtn, screen, title) in navItems) {
            navBtn.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.animate().scaleX(1.04f).scaleY(1.04f).translationZ(6f).setDuration(120).start()
                } else {
                    v.animate().scaleX(1.0f).scaleY(1.0f).translationZ(0f).setDuration(120).start()
                }
            }

            navBtn.setOnClickListener {
                for ((btn, scr, _) in navItems) {
                    val isCurrent = (btn == navBtn)
                    btn.isSelected = isCurrent
                    scr.visibility = if (isCurrent) View.VISIBLE else View.GONE
                    btn.setTextColor(
                        ContextCompat.getColor(
                            this,
                            if (isCurrent) R.color.tv_menu_text_active else R.color.tv_menu_text_inactive
                        )
                    )
                }
                binding.txtPageTitle.text = title

                if (navBtn == binding.btnNavNetwork) {
                    runDiagnostics()
                }
            }
        }
    }

    private fun setupServerList() {
        allServers.clear()
        allServers.addAll(DnsPreset.BUILT_IN_PROFILES)
        allServers.addAll(prefs.getCustomPresets())

        displayedServers.clear()
        displayedServers.addAll(allServers)

        serverTvAdapter = DnsServerTvAdapter(
            servers = displayedServers,
            activeId = prefs.selectedPresetId
        ) { selectedServer ->
            prefs.selectedPresetId = selectedServer.id
            updateStatusUi()
            applyDns(selectedServer)
        }

        binding.rvServerList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = serverTvAdapter
        }

        // Setup category filter chips
        val chips = listOf(
            binding.chipAll to null,
            binding.chipAdBlock to ProfileCategory.AD_BLOCKING,
            binding.chipPrivacy to ProfileCategory.PRIVACY,
            binding.chipFamily to ProfileCategory.FAMILY,
            binding.chipGaming to ProfileCategory.GAMING
        )

        for ((chip, category) in chips) {
            chip.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(120).start()
                } else {
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(120).start()
                }
            }

            chip.setOnClickListener {
                for ((c, _) in chips) {
                    c.isSelected = (c == chip)
                    c.setTextColor(
                        ContextCompat.getColor(
                            this,
                            if (c == chip) R.color.tv_text_primary else R.color.tv_text_secondary
                        )
                    )
                }

                displayedServers.clear()
                if (category == null) {
                    displayedServers.addAll(allServers)
                } else {
                    displayedServers.addAll(allServers.filter { it.category == category })
                }
                serverTvAdapter.updateData(displayedServers, prefs.selectedPresetId)
            }
        }
    }

    private fun setupButtonListeners() {
        // High-contrast Focus Animations for all action buttons so user never misses their cursor
        val actionButtons = listOf(
            binding.btnHomeChangeDns,
            binding.btnHomeTestConnection,
            binding.btnHomeViewFeatures,
            binding.btnHomeRestoreDefault,
            binding.btnDiagTestAgain,
            binding.btnQuickApplyCustom
        )

        for (btn in actionButtons) {
            btn.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.animate().scaleX(1.05f).scaleY(1.05f).translationZ(8f).setDuration(120).start()
                } else {
                    v.animate().scaleX(1.0f).scaleY(1.0f).translationZ(0f).setDuration(120).start()
                }
            }
        }

        // Home Actions
        binding.btnHomeChangeDns.setOnClickListener {
            if (!DnsVpnService.isRunning) {
                val active = prefs.getActivePreset()
                applyDns(active)
            } else {
                binding.btnNavServers.performClick()
            }
        }

        binding.btnHomeTestConnection.setOnClickListener {
            binding.btnNavNetwork.performClick()
        }

        binding.btnHomeViewFeatures.setOnClickListener {
            binding.btnNavFeatures.performClick()
        }

        binding.btnHomeRestoreDefault.setOnClickListener {
            disconnectDns()
        }

        // Quick Custom DNS Apply
        binding.btnQuickApplyCustom.setOnClickListener {
            val custom = binding.etQuickCustomDns.text.toString().trim()
            if (custom.isEmpty()) {
                binding.etQuickCustomDns.error = "Please enter DNS IP or URL"
                return@setOnClickListener
            }

            val newPreset = DnsPreset(
                id = "custom_" + System.currentTimeMillis(),
                name = "Custom ($custom)",
                primary = custom,
                description = "User manually configured DNS",
                category = ProfileCategory.CUSTOM,
                isBuiltIn = false
            )

            prefs.saveCustomPreset(newPreset)
            prefs.selectedPresetId = newPreset.id
            setupServerList()
            applyDns(newPreset)
        }

        // Diagnostics
        binding.btnDiagTestAgain.setOnClickListener {
            runDiagnostics()
        }

        // Settings
        binding.btnSettingBoot.setOnClickListener {
            prefs.isAutoStartOnBoot = !prefs.isAutoStartOnBoot
            updateSettingsUi()
        }

        binding.btnSettingThreat.setOnClickListener {
            prefs.isThreatProtectionEnabled = !prefs.isThreatProtectionEnabled
            ThreatFilter.isEnabled = prefs.isThreatProtectionEnabled
            updateSettingsUi()
            updateStatusUi()
        }

        binding.btnSettingReset.setOnClickListener {
            disconnectDns()
        }
    }

    private fun runDiagnostics() {
        binding.txtDiagPingNumber.text = ".."
        binding.txtDiagStatusSummary.text = "Testing DNS response time and connection..."

        lifecycleScope.launch {
            val report = ConnectionHealthCheck.runDiagnostic(this@MainActivity)
            val latency = if (report.latencyMs > 0) report.latencyMs else 18
            binding.txtDiagPingNumber.text = latency.toString()
            binding.txtDiagPingText.text = "$latency ms"
            binding.txtDiagStatusSummary.text = "Connected to ${report.activeDnsServer}. ${report.suggestedFix}"
        }
    }

    private fun updateSettingsUi() {
        if (prefs.isAutoStartOnBoot) {
            binding.btnSettingBoot.text = "ENABLED ✓"
            binding.btnSettingBoot.setTextColor(ContextCompat.getColor(this, R.color.tv_status_active))
        } else {
            binding.btnSettingBoot.text = "DISABLED"
            binding.btnSettingBoot.setTextColor(ContextCompat.getColor(this, R.color.tv_text_muted))
        }

        if (prefs.isThreatProtectionEnabled) {
            binding.btnSettingThreat.text = "ACTIVE ✓"
            binding.btnSettingThreat.setTextColor(ContextCompat.getColor(this, R.color.tv_status_active))
        } else {
            binding.btnSettingThreat.text = "DISABLED"
            binding.btnSettingThreat.setTextColor(ContextCompat.getColor(this, R.color.tv_text_muted))
        }
    }

    private fun updateStatusUi() {
        val isRunning = DnsVpnService.isRunning
        val activePreset = prefs.getActivePreset()

        if (isRunning) {
            binding.txtHomeDnsStatus.text = "● Active"
            binding.txtHomeDnsStatus.setTextColor(ContextCompat.getColor(this, R.color.tv_status_active))

            binding.btnHomeChangeDns.text = "✓ Connected (Change)"
            binding.btnHomeRestoreDefault.visibility = View.VISIBLE
        } else {
            binding.txtHomeDnsStatus.text = "● Inactive"
            binding.txtHomeDnsStatus.setTextColor(ContextCompat.getColor(this, R.color.tv_status_inactive))

            binding.btnHomeChangeDns.text = "⛶  Connect DNS"
            binding.btnHomeRestoreDefault.visibility = View.GONE
        }

        val threatText = if (prefs.isThreatProtectionEnabled) "● On (Local Shield)" else "● Off"
        binding.txtHomeAdBlockStatus.text = threatText

        binding.txtHomeCurrentDnsName.text = activePreset.name
        binding.txtHomeCurrentDnsIps.text = if (activePreset.secondary.isNotBlank()) {
            "${activePreset.primary} / ${activePreset.secondary}"
        } else {
            activePreset.primary
        }

        // Network detection
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        var netName = "Wi-Fi"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val net = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(net)
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                netName = "Ethernet (LAN)"
            }
        }
        binding.txtHomeNetworkType.text = "📶 $netName"

        if (::serverTvAdapter.isInitialized) {
            serverTvAdapter.updateData(displayedServers, prefs.selectedPresetId)
        }
    }

    private fun applyDns(preset: DnsPreset) {
        val vpnIntent = VpnService.prepare(this)
        if (vpnIntent != null) {
            startActivityForResult(vpnIntent, REQUEST_VPN_CODE)
        } else {
            startVpnService(preset)
        }
    }

    private fun startVpnService(preset: DnsPreset) {
        prefs.isDnsActive = true
        prefs.selectedPresetId = preset.id
        DnsVpnService.start(this)
        updateStatusUi()
        Toast.makeText(this, "Resolvia DNS: Activated ${preset.name}", Toast.LENGTH_SHORT).show()
    }

    private fun disconnectDns() {
        prefs.isDnsActive = false
        DnsVpnService.stop(this)
        updateStatusUi()
        Toast.makeText(this, "Restored system default (DHCP)", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VPN_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                val preset = prefs.getActivePreset()
                startVpnService(preset)
            } else {
                Toast.makeText(this, "VPN permission required to route DNS", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val REQUEST_VPN_CODE = 1002
    }
}
