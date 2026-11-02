package com.dnstv.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dnstv.app.service.DnsVpnService
import com.dnstv.app.util.DnsPreferences

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val prefs = DnsPreferences(context)
            if (prefs.isAutoStartOnBoot && prefs.isDnsActive) {
                DnsVpnService.start(context)
            }
        }
    }
}
