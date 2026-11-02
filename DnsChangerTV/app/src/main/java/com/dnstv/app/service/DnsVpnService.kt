package com.dnstv.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.dnstv.app.MainActivity
import com.dnstv.app.R
import com.dnstv.app.model.DnsPreset
import com.dnstv.app.util.DnsPacketHandler
import com.dnstv.app.util.DnsPreferences
import com.dnstv.app.util.ThreatFilter
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class DnsVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var workerThread: Thread? = null
    private var dnsExecutor: ExecutorService? = null
    private var isWorking = false
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerNetworkWatcher()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START

        if (action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }

        val prefs = DnsPreferences(this)
        val preset = prefs.getActivePreset()
        ThreatFilter.isEnabled = prefs.isThreatProtectionEnabled

        startForeground(NOTIFICATION_ID, buildNotification(preset))
        startVpn(preset)

        return START_STICKY
    }

    private fun startVpn(preset: DnsPreset) {
        if (isWorking) {
            stopVpnInternal()
        }

        try {
            val builder = Builder()
                .setSession(getString(R.string.app_name))
                .setMtu(1500)
                .addAddress("10.254.1.2", 32)
                .addDnsServer("10.254.1.1")
                .addRoute("10.254.1.1", 32)
                .setBlocking(true)

            // IPv6 DNS support
            try {
                builder.addAddress("fd00::2", 128)
                builder.addDnsServer("fd00::1")
                builder.addRoute("fd00::1", 128)
            } catch (_: Exception) {}

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            vpnInterface = builder.establish()
            if (vpnInterface == null) {
                stopSelf()
                return
            }

            isWorking = true
            isRunning = true
            activeDnsPreset = preset
            notifyStateChanged()

            val packetHandler = DnsPacketHandler(
                primaryDns = preset.primary,
                secondaryDns = preset.secondary,
                isDoH = preset.isDoH,
                socketProtector = { socket -> protect(socket) }
            )

            dnsExecutor = Executors.newFixedThreadPool(4)

            workerThread = Thread({
                runVpnTunnel(packetHandler)
            }, "Resolvia-Worker").apply {
                priority = Thread.MAX_PRIORITY
                start()
            }

        } catch (e: Exception) {
            stopVpn()
        }
    }

    private fun runVpnTunnel(handler: DnsPacketHandler) {
        val pfd = vpnInterface ?: return
        val inStream = FileInputStream(pfd.fileDescriptor)
        val outStream = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteArray(2048)

        try {
            while (isWorking && !Thread.currentThread().isInterrupted) {
                val length = inStream.read(buffer)
                if (length <= 0) break

                val packetCopy = ByteArray(length)
                System.arraycopy(buffer, 0, packetCopy, 0, length)

                val query = handler.parseDnsQuery(packetCopy, length)
                if (query != null) {
                    dnsExecutor?.execute {
                        try {
                            val reply = handler.resolve(query)
                            if (reply != null && isWorking) {
                                val responsePacket = handler.buildResponsePacket(query, reply)
                                synchronized(outStream) {
                                    outStream.write(responsePacket)
                                }
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { inStream.close() } catch (_: Exception) {}
            try { outStream.close() } catch (_: Exception) {}
        }
    }

    private fun registerNetworkWatcher() {
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val prefs = DnsPreferences(this@DnsVpnService)
                    if (isWorking && prefs.isAutoNetworkDetect) {
                        // Re-bind underlying sockets gracefully on network change
                        val preset = prefs.getActivePreset()
                        dnsExecutor?.execute {
                            try {
                                val socket = java.net.DatagramSocket()
                                protect(socket)
                                socket.close()
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
            cm.registerNetworkCallback(request, networkCallback!!)
        } catch (_: Exception) {}
    }

    private fun stopVpnInternal() {
        isWorking = false
        isRunning = false
        activeDnsPreset = null

        try {
            workerThread?.interrupt()
            workerThread = null
        } catch (_: Exception) {}

        try {
            dnsExecutor?.shutdownNow()
            dnsExecutor = null
        } catch (_: Exception) {}

        try {
            vpnInterface?.close()
            vpnInterface = null
        } catch (_: Exception) {}
    }

    private fun stopVpn() {
        stopVpnInternal()
        notifyStateChanged()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        try {
            if (networkCallback != null) {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                cm.unregisterNetworkCallback(networkCallback!!)
            }
        } catch (_: Exception) {}

        stopVpn()
        super.onDestroy()
    }

    private fun notifyStateChanged() {
        val intent = Intent(ACTION_STATE_CHANGED)
        intent.setPackage(packageName)
        sendBroadcast(intent)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(preset: DnsPreset): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, DnsVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text, preset.name))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_launcher, getString(R.string.btn_disconnect), stopPendingIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.dnstv.app.action.START"
        const val ACTION_STOP = "com.dnstv.app.action.STOP"
        const val ACTION_STATE_CHANGED = "com.dnstv.app.action.STATE_CHANGED"

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "resolvia_dns_channel"

        var isRunning: Boolean = false
            private set

        var activeDnsPreset: DnsPreset? = null
            private set

        fun start(context: Context) {
            val intent = Intent(context, DnsVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DnsVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
