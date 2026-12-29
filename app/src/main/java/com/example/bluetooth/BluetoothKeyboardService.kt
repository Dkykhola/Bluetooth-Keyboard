package com.example.bluetooth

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
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

private const val TAG = "BTKeyboardService"
private const val NOTIFICATION_ID = 1001
private const val CHANNEL_ID = "bt_keyboard_persistent_channel"

class BluetoothKeyboardService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        const val ACTION_START = "com.example.bluetooth.ACTION_START"
        const val ACTION_STOP = "com.example.bluetooth.ACTION_STOP"
        const val ACTION_DISCONNECT = "com.example.bluetooth.ACTION_DISCONNECT"
        const val EXTRA_DEVICE_NAME = "extra_device_name"

        fun start(context: Context, deviceName: String = "Connected Device") {
            val intent = Intent(context, BluetoothKeyboardService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DEVICE_NAME, deviceName)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error starting foreground service", e)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BluetoothKeyboardService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping foreground service", e)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BTKeyboard:KeepAliveLock"
        )?.apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START

        when (action) {
            ACTION_DISCONNECT -> {
                Log.d(TAG, "User requested disconnect from notification")
                BluetoothHidManager.getInstance(applicationContext).disconnect()
                stopForegroundService()
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                Log.d(TAG, "Stopping foreground service")
                stopForegroundService()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val deviceName = intent?.getStringExtra(EXTRA_DEVICE_NAME) ?: "Bluetooth Device"
                val notification = buildNotification(deviceName)

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            NOTIFICATION_ID,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notification)
                    }

                    // Keep CPU active for instant low-latency packet transmission
                    wakeLock?.acquire(12 * 60 * 60 * 1000L) // 12 hours max timeout
                    Log.d(TAG, "Foreground service running for $deviceName")
                } catch (e: Exception) {
                    Log.e(TAG, "Error in startForeground", e)
                }
                return START_STICKY
            }
        }

        return START_STICKY
    }

    private fun buildNotification(deviceName: String): Notification {
        // Tap notification to open MainActivity
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Action button to disconnect directly from notification
        val disconnectIntent = Intent(this, BluetoothKeyboardService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPendingIntent = PendingIntent.getService(
            this,
            1,
            disconnectIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("BT Keyboard Connected")
            .setContentText("Connected to $deviceName - Keystrokes transmit live")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, "Disconnect", disconnectPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bluetooth Keyboard Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Bluetooth keyboard connected while app is in background"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundService() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.d(TAG, "App swiped away from recent tasks, disconnecting keyboard")
        // User closed the app completely
        try {
            BluetoothHidManager.getInstance(applicationContext).disconnect()
            BluetoothHidManager.getInstance(applicationContext).onDestroy()
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up on task removed", e)
        }
        stopForegroundService()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
