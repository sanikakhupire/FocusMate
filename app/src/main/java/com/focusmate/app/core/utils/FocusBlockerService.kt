package com.focusmate.app.core.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focusmate.app.FocusMateApplication
import com.focusmate.app.R
import com.focusmate.app.presentation.focus.FocusBlockedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FocusBlockerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startMonitoring()
        return START_STICKY
    }

    private fun startMonitoring() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val prefsRepo = (application as FocusMateApplication).container.userPreferencesRepository
            var lastKnownForegroundPkg: String? = null
            while (isActive) {
                val prefs = prefsRepo.observePreferences().first()
                if (prefs.appBlockerEnabled &&
                    prefs.blockedPackages.isNotEmpty() &&
                    AppBlockerHelper.hasUsageStatsPermission(this@FocusBlockerService)
                ) {
                    val detectedPkg = AppBlockerHelper.getForegroundPackageName(this@FocusBlockerService)
                    if (detectedPkg != null) {
                        lastKnownForegroundPkg = detectedPkg
                    }
                    val foregroundPkg = detectedPkg ?: lastKnownForegroundPkg
                    if (foregroundPkg != null &&
                        foregroundPkg != packageName &&
                        foregroundPkg in prefs.blockedPackages
                    ) {
                        val appName = AppBlockerHelper.resolveAppName(this@FocusBlockerService, foregroundPkg)
                        val blockIntent = FocusBlockedActivity.createIntent(
                            context = this@FocusBlockerService,
                            blockedAppName = appName
                        )
                        withContext(Dispatchers.Main) {
                            startActivity(blockIntent)
                        }
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Blocker",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while FOCUSMATE is blocking distracting apps"
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_focus_notification)
            .setContentTitle("FOCUSMATE Blocker Active")
            .setContentText("Distracting apps are blocked during your focus session.")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "focusmate_blocker_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 600L

        fun start(context: Context) {
            val intent = Intent(context, FocusBlockerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FocusBlockerService::class.java))
        }
    }
}
