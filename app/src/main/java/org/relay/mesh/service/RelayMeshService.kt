package org.relay.mesh.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.relay.mesh.R
import org.relay.mesh.RelayApplication
import org.relay.mesh.ui.MainActivity

class RelayMeshService : Service() {

    companion object {
        const val CHANNEL_ID = "relay_mesh_foreground_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START_MESH = "org.relay.mesh.action.START"
        const val ACTION_STOP_MESH = "org.relay.mesh.action.STOP"

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        fun start(context: Context) {
            try {
                val intent = Intent(context, RelayMeshService::class.java).apply {
                    action = ACTION_START_MESH
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                android.util.Log.e("RelayMeshService", "Failed to start service intent: ${t.message}", t)
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, RelayMeshService::class.java).apply {
                    action = ACTION_STOP_MESH
                }
                context.startService(intent)
            } catch (t: Throwable) {
                android.util.Log.e("RelayMeshService", "Failed to stop service: ${t.message}", t)
            }
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var peerObserveJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        try {
            createNotificationChannel()
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RelayMesh::WakeLock")
        } catch (t: Throwable) {
            android.util.Log.w("RelayMeshService", "onCreate initialization error: ${t.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (intent?.action == ACTION_STOP_MESH) {
                stopMeshOperation()
                stopSelf()
                return START_NOT_STICKY
            }

            startMeshOperation()
            return START_STICKY
        } catch (t: Throwable) {
            android.util.Log.e("RelayMeshService", "Error in onStartCommand: ${t.message}", t)
            return START_NOT_STICKY
        }
    }

    private fun startMeshOperation() {
        _isRunning.value = true
        try {
            wakeLock?.acquire(30 * 60 * 1000L) // 30 minutes safe cap
        } catch (_: Throwable) {}

        try {
            val notification = buildNotification(peerCount = 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (t: Throwable) {
            android.util.Log.e("RelayMeshService", "Foreground notification start error: ${t.message}", t)
        }

        try {
            val app = application as? RelayApplication
            app?.nearbyManager?.startMesh()

            // Observe connected peers and update notification in real-time
            peerObserveJob?.cancel()
            peerObserveJob = serviceScope.launch {
                app?.nearbyManager?.connectedEndpoints?.collectLatest { endpoints ->
                    try {
                        updateNotification(endpoints.size)
                    } catch (_: Throwable) {}
                }
            }
        } catch (t: Throwable) {
            android.util.Log.e("RelayMeshService", "Error initiating nearbyManager in service: ${t.message}", t)
        }
    }

    private fun stopMeshOperation() {
        _isRunning.value = false
        peerObserveJob?.cancel()
        try {
            val app = application as? RelayApplication
            app?.nearbyManager?.stopMesh()
        } catch (_: Throwable) {}

        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Throwable) {}

        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        stopMeshOperation()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(peerCount: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, RelayMeshService::class.java).apply {
            action = ACTION_STOP_MESH
        }
        val pendingStop = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val peerStatusText = if (peerCount == 0) {
            "Scanning for nearby Relay nodes (No peers in range)"
        } else {
            "$peerCount peer(s) connected • Store-and-forward active"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Relay Mesh Network Active")
            .setContentText(peerStatusText)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingOpen)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Mesh", pendingStop)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun updateNotification(peerCount: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, buildNotification(peerCount))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Relay Mesh Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows real-time status of Relay offline peer-to-peer mesh networking"
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }
}
