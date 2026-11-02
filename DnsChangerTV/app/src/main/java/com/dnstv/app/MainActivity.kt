package com.dnstv.app

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import com.dnstv.app.ui.ActivityLogAdapter
import com.dnstv.app.ui.BenchmarkAdapter
import com.dnstv.app.ui.DnsPresetAdapter
import com.dnstv.app.util.BackupRestoreManager
import com.dnstv.app.util.BenchmarkItem
import com.dnstv.app.util.ConnectionHealthCheck
import com.dnstv.app.util.DnsActivityLog
import com.dnstv.app.util.DnsPreferences
import com.dnstv.app.util.DnsSpeedBenchmark
import com.dnstv.app.util.ThreatFilter
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: DnsPreferences

    private lateinit var presetAdapter: DnsPresetAdapter
    private lateinit var benchmarkAdapter: BenchmarkAdapter
    private lateinit var activityLogAdapter: ActivityLogAdapter

    private val allPresets = mutableListOf<DnsPreset>()
    private val benchmarkResults = mutableListOf<BenchmarkItem>()

    private var recommendedPreset: DnsPreset? = null

    private val vpnStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateStatusUi()
        }
    }

    private val logListener: () -> Unit = {
        runOnUiThread {
            activityLogAdapter.updateData(DnsActivityLog.getAll())
            binding.txtStatQueries.text = DnsActivityLog.getAll().size.toString()
            binding.txtStatThreats.text = ThreatFilter.getBlockedCount().toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = DnsPreferences(this)
        ThreatFilter.isEnabled = prefs.isThreatProtectionEnabled

        setupNavigationTabs()
        setupAdapters()
        setupClickListeners()
        populateCustomFields()
        updateTopToggles()
        updateStatusUi()

        DnsActivityLog.addListener(logListener)

        // Focus primary connect button on start for TV remote D-Pad
        binding.btnConnect.requestFocus()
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
        activityLogAdapter.updateData(DnsActivityLog.getAll())
        binding.txtStatQueries.text = DnsActivityLog.getAll().size.toString()
        binding.txtStatThreats.text = ThreatFilter.getBlockedCount().toString()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(vpnStateReceiver)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        DnsActivityLog.removeListener(logListener)
        super.onDestroy()
    }

    private fun setupNavigationTabs() {
        val tabs = listOf(
            binding.tabDashboard to binding.sectionDashboard,
            binding.tabBenchmark to binding.sectionBenchmark,
            binding.tabProfiles to binding.sectionProfiles,
            binding.tabActivity to binding.sectionActivity,
            binding.tabTools to binding.sectionTools
        )

        for ((tabButton, section) in tabs) {
            tabButton.setOnClickListener {
                for ((btn, sec) in tabs) {
                    val isSelected = (btn == tabButton)
                    btn.isSelected = isSelected
                    sec.visibility = if (isSelected) View.VISIBLE else View.GONE
                    btn.setTextColor(
                        ContextCompat.getColor(
                            this,
                            if (isSelected) R.color.soft_white else R.color.muted_gray
                        )
                    )
                }

                if (tabButton == binding.tabBenchmark && benchmarkResults.isEmpty()) {
                    runBenchmark()
                } else if (tabButton == binding.tabActivity) {
                    activityLogAdapter.updateData(DnsActivityLog.getAll())
                }
            }
        }
    }

    private fun setupAdapters() {
        refreshPresetsList()

        presetAdapter = DnsPresetAdapter(
            presets = allPresets,
            selectedPresetId = prefs.selectedPresetId
        ) { selected ->
            prefs.selectedPresetId = selected.id
            updateStatusUi()
            if (DnsVpnService.isRunning) {
                applyDns(selected)
            } else {
                Toast.makeText(this, "Selected: ${selected.name}. Tap 'ONE-TAP CONNECT' to apply.", Toast.LENGTH_SHORT).show()
            }
        }
        binding.rvDashboardPresets.apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = presetAdapter
        }

        benchmarkAdapter = BenchmarkAdapter(benchmarkResults, "") { item ->
            prefs.selectedPresetId = item.preset.id
            updateStatusUi()
            applyDns(item.preset)
        }
        binding.rvBenchmark.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = benchmarkAdapter
        }

        activityLogAdapter = ActivityLogAdapter(DnsActivityLog.getAll())
        binding.rvActivityLog.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = activityLogAdapter
        }
    }

    private fun refreshPresetsList() {
        allPresets.clear()
        allPresets.addAll(DnsPreset.BUILT_IN_PROFILES)
        allPresets.addAll(prefs.getCustomPresets())
    }

    private fun setupClickListeners() {
        // Dashboard controls
        binding.btnConnect.setOnClickListener {
            val preset = prefs.getActivePreset()
            applyDns(preset)
        }

        binding.btnDisconnect.setOnClickListener {
            disconnectDns()
        }

        binding.btnQuickSpeedTest.setOnClickListener {
            binding.tabBenchmark.performClick()
            runBenchmark()
        }

        // Benchmark controls
        binding.btnRunBenchmark.setOnClickListener {
            runBenchmark()
        }

        binding.btnApplyRecommended.setOnClickListener {
            val best = recommendedPreset
            if (best != null) {
                prefs.selectedPresetId = best.id
                updateStatusUi()
                applyDns(best)
            }
        }

        // Custom Profile controls
        binding.btnSaveCustom.setOnClickListener {
            saveCustomProfile()
        }

        binding.btnApplyCustom.setOnClickListener {
            saveCustomProfile()
            val preset = prefs.getActivePreset()
            applyDns(preset)
        }

        // Activity log controls
        binding.btnPauseLog.setOnClickListener {
            DnsActivityLog.isPaused = !DnsActivityLog.isPaused
            binding.btnPauseLog.text = if (DnsActivityLog.isPaused) "RESUME" else "PAUSE"
            val state = if (DnsActivityLog.isPaused) "PAUSED" else "ACTIVE"
            Toast.makeText(this, "Logging $state", Toast.LENGTH_SHORT).show()
        }

        binding.btnClearLog.setOnClickListener {
            DnsActivityLog.clear()
            activityLogAdapter.updateData(emptyList())
            Toast.makeText(this, "Activity log cleared.", Toast.LENGTH_SHORT).show()
        }

        // Health check & Rules controls
        binding.btnRunHealthCheck.setOnClickListener {
            runHealthCheck()
        }

        binding.btnThreatToggle.setOnClickListener {
            prefs.isThreatProtectionEnabled = !prefs.isThreatProtectionEnabled
            updateTopToggles()
            val state = if (prefs.isThreatProtectionEnabled) "ENABLED" else "DISABLED"
            Toast.makeText(this, "Threat Protection Shield $state", Toast.LENGTH_SHORT).show()
        }

        binding.btnToggleBoot.setOnClickListener {
            prefs.isAutoStartOnBoot = !prefs.isAutoStartOnBoot
            updateTopToggles()
            val state = if (prefs.isAutoStartOnBoot) "ENABLED" else "DISABLED"
            Toast.makeText(this, "Auto-start on boot $state", Toast.LENGTH_SHORT).show()
        }

        binding.btnToggleAutoNet.setOnClickListener {
            prefs.isAutoNetworkDetect = !prefs.isAutoNetworkDetect
            if (prefs.isAutoNetworkDetect) {
                binding.btnToggleAutoNet.text = "ENABLED"
                binding.btnToggleAutoNet.setTextColor(ContextCompat.getColor(this, R.color.mint))
            } else {
                binding.btnToggleAutoNet.text = "DISABLED"
                binding.btnToggleAutoNet.setTextColor(ContextCompat.getColor(this, R.color.muted_gray))
            }
        }

        binding.btnExportProfiles.setOnClickListener {
            val json = BackupRestoreManager.exportToJson(this)
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Resolvia Backup", json)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Profiles backup exported to clipboard as JSON!", Toast.LENGTH_LONG).show()
        }
    }

    private fun runBenchmark() {
        binding.btnRunBenchmark.isEnabled = false
        binding.btnRunBenchmark.text = "TESTING..."
        binding.boxRecommendation.visibility = View.GONE

        lifecycleScope.launch {
            val results = DnsSpeedBenchmark.benchmarkAll(allPresets)
            benchmarkResults.clear()
            benchmarkResults.addAll(results)

            val best = DnsSpeedBenchmark.getRecommendedServer(results)
            recommendedPreset = best?.preset

            if (best != null) {
                binding.boxRecommendation.visibility = View.VISIBLE
                binding.txtRecommendedSummary.text =
                    "⭐ Recommended: ${best.preset.name} (${best.latencyMs} ms). Lowest latency on your current connection."
                binding.txtStatLatency.text = "${best.latencyMs} ms"
            }

            benchmarkAdapter.updateData(benchmarkResults, best?.preset?.id ?: "")
            binding.btnRunBenchmark.isEnabled = true
            binding.btnRunBenchmark.text = "⚡ TEST SERVERS"
        }
    }

    private fun runHealthCheck() {
        binding.txtHealthSummary.text = "Running diagnostic test..."
        binding.txtHealthSummary.setTextColor(ContextCompat.getColor(this, R.color.mint))
        binding.txtHealthFix.text = "Evaluating network latency, DNS resolution, and interface health..."

        lifecycleScope.launch {
            val report = ConnectionHealthCheck.runDiagnostic(this@MainActivity)
            binding.txtHealthSummary.text = "Health Status: ${report.healthGrade.uppercase()} • ${report.networkType}"

            val color = when (report.healthGrade) {
                "Excellent", "Good" -> ContextCompat.getColor(this@MainActivity, R.color.mint)
                "Warning" -> ContextCompat.getColor(this@MainActivity, R.color.warning_yellow)
                else -> ContextCompat.getColor(this@MainActivity, R.color.danger_red)
            }
            binding.txtHealthSummary.setTextColor(color)

            val diagText = report.diagnostics.joinToString("\n• ", prefix = "• ")
            binding.txtHealthFix.text = "$diagText\n\n💡 Recommendation: ${report.suggestedFix}"
        }
    }

    private fun saveCustomProfile() {
        val name = binding.etCustomName.text.toString().trim().ifBlank { "Custom Profile" }
        val catText = binding.etCustomCategory.text.toString().trim()
        val primary = binding.etCustomPrimary.text.toString().trim()
        val secondary = binding.etCustomSecondary.text.toString().trim()
        val ipv6P = binding.etCustomIpv6Primary.text.toString().trim()
        val ipv6S = binding.etCustomIpv6Secondary.text.toString().trim()

        if (primary.isEmpty()) {
            binding.etCustomPrimary.error = "Please enter Primary IPv4 or DoH URL"
            binding.etCustomPrimary.requestFocus()
            return
        }

        val category = when {
            catText.contains("game", ignoreCase = true) -> ProfileCategory.GAMING
            catText.contains("ad", ignoreCase = true) -> ProfileCategory.AD_BLOCKING
            catText.contains("priv", ignoreCase = true) -> ProfileCategory.PRIVACY
            catText.contains("fam", ignoreCase = true) -> ProfileCategory.FAMILY
            else -> ProfileCategory.CUSTOM
        }

        val preset = DnsPreset(
            id = "custom_" + System.currentTimeMillis(),
            name = name,
            primary = primary,
            secondary = secondary,
            ipv6Primary = ipv6P,
            ipv6Secondary = ipv6S,
            description = "Custom user DNS profile",
            category = category,
            isBuiltIn = false
        )

        prefs.saveCustomPreset(preset)
        prefs.selectedPresetId = preset.id
        refreshPresetsList()
        presetAdapter.updateData(allPresets, preset.id)
        updateStatusUi()
        Toast.makeText(this, "Profile '$name' saved successfully!", Toast.LENGTH_SHORT).show()
    }

    private fun populateCustomFields() {
        binding.etCustomPrimary.setText(prefs.customPrimary)
        binding.etCustomSecondary.setText(prefs.customSecondary)
        binding.etCustomIpv6Primary.setText(prefs.customIpv6Primary)
        binding.etCustomIpv6Secondary.setText(prefs.customIpv6Secondary)
        binding.etCustomName.setText(prefs.customName)
    }

    private fun updateTopToggles() {
        if (prefs.isThreatProtectionEnabled) {
            binding.btnThreatToggle.text = "Shield: ON ✓"
            binding.btnThreatToggle.setTextColor(ContextCompat.getColor(this, R.color.mint))
        } else {
            binding.btnThreatToggle.text = "Shield: OFF"
            binding.btnThreatToggle.setTextColor(ContextCompat.getColor(this, R.color.muted_gray))
        }

        if (prefs.isAutoStartOnBoot) {
            binding.btnToggleBoot.text = "Auto-Boot: ON ✓"
            binding.btnToggleBoot.setTextColor(ContextCompat.getColor(this, R.color.mint))
        } else {
            binding.btnToggleBoot.text = "Auto-Boot: OFF"
            binding.btnToggleBoot.setTextColor(ContextCompat.getColor(this, R.color.muted_gray))
        }
    }

    private fun updateStatusUi() {
        val isRunning = DnsVpnService.isRunning
        val activePreset = prefs.getActivePreset()

        if (isRunning) {
            binding.viewStatusDot.setBackgroundResource(R.drawable.status_indicator_connected)
            binding.txtStatusHeader.text = getString(R.string.status_connected)
            binding.txtStatusHeader.setTextColor(ContextCompat.getColor(this, R.color.mint))

            binding.txtProtectionBadge.text = "PROTECTION ACTIVE"
            binding.txtProtectionBadge.setTextColor(ContextCompat.getColor(this, R.color.mint))
            binding.txtProtectionBadge.setBackgroundColor(0x3000D68F.toInt())

            binding.txtActiveDnsName.text = activePreset.name
            binding.txtActiveDnsServers.text = if (activePreset.ipv6Primary.isNotBlank()) {
                "${activePreset.displayAddress}  (IPv6: ${activePreset.displayIpv6})"
            } else {
                activePreset.displayAddress
            }

            binding.btnConnect.visibility = View.GONE
            binding.btnDisconnect.visibility = View.VISIBLE
            binding.btnDisconnect.requestFocus()
        } else {
            binding.viewStatusDot.setBackgroundResource(R.drawable.status_indicator_disconnected)
            binding.txtStatusHeader.text = getString(R.string.status_disconnected)
            binding.txtStatusHeader.setTextColor(ContextCompat.getColor(this, R.color.danger_red))

            binding.txtProtectionBadge.text = "PROTECTION DISABLED"
            binding.txtProtectionBadge.setTextColor(ContextCompat.getColor(this, R.color.danger_red))
            binding.txtProtectionBadge.setBackgroundColor(0x25FF5C5C.toInt())

            binding.txtActiveDnsName.text = "Target Profile: ${activePreset.name}"
            binding.txtActiveDnsServers.text = if (activePreset.ipv6Primary.isNotBlank()) {
                "${activePreset.displayAddress}  (IPv6: ${activePreset.displayIpv6})"
            } else {
                activePreset.displayAddress
            }

            binding.btnConnect.visibility = View.VISIBLE
            binding.btnDisconnect.visibility = View.GONE
        }

        presetAdapter.setSelectedId(prefs.selectedPresetId)
        binding.txtStatThreats.text = ThreatFilter.getBlockedCount().toString()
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
        Toast.makeText(this, "Resolvia: Connected to ${preset.name}", Toast.LENGTH_SHORT).show()
    }

    private fun disconnectDns() {
        prefs.isDnsActive = false
        DnsVpnService.stop(this)
        updateStatusUi()
        Toast.makeText(this, "Resolvia: Restored original system DNS.", Toast.LENGTH_SHORT).show()
        binding.btnConnect.requestFocus()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VPN_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                val preset = prefs.getActivePreset()
                startVpnService(preset)
            } else {
                Toast.makeText(this, "VPN permission is required to route DNS queries", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val REQUEST_VPN_CODE = 1002
    }
}
