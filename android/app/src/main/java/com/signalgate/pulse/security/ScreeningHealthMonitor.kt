package com.signalgate.pulse.security

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.signalgate.pulse.R
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import com.signalgate.pulse.ui.notifications.NotificationChannelManager
import timber.log.Timber

/**
 * Monitors the call-screening role and notification permission and posts a
 * throttled SECURITY_ALERT notification when the role is lost.
 *
 * The alert contains no phone numbers or call details. It is throttled to one
 * post per [ALERT_COOLDOWN_MS] per install so background paths (worker, boot,
 * app start, dashboard resume) cannot spam the user.
 */
class ScreeningHealthMonitor(
    private val context: Context,
    private val settingRepository: SettingRepository,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val roleHeldProvider: (Context) -> Boolean = { isCallScreeningRoleHeld(it) },
    private val notificationsAllowedProvider: (Context) -> Boolean = { areNotificationsAllowed(it) },
    private val notificationPoster: (Context) -> Unit = { postRoleLostNotification(it) }
) {
    companion object {
        const val ALERT_COOLDOWN_MS = 24L * 60 * 60 * 1000
        const val ROLE_ALERT_NOTIFICATION_ID = 9001
        private const val TAG = "ScreeningHealth"

        internal fun isCallScreeningRoleHeld(context: Context): Boolean {
            val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
            return try {
                roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            } catch (e: Exception) {
                Timber.tag(TAG).w(e, "Call screening role query failed")
                false
            }
        }

        internal fun areNotificationsAllowed(context: Context): Boolean {
            val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            return permissionGranted &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        internal fun postRoleLostNotification(context: Context) {
            val roleManager = context.getSystemService(RoleManager::class.java) ?: return
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                .apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            val pendingIntent = PendingIntent.getActivity(
                context,
                ROLE_ALERT_NOTIFICATION_ID,
                roleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(
                context,
                NotificationChannelManager.CHANNEL_SECURITY_ALERT
            )
                .setSmallIcon(R.drawable.shield_logo)
                .setContentTitle("Call screening is off")
                .setContentText("SignalGate Pulse lost the Call screening role. Tap to turn it back on.")
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()
            notificationManager.notify(ROLE_ALERT_NOTIFICATION_ID, notification)
        }
    }

    suspend fun verifyAndNotify(): Boolean {
        val roleHeld = roleHeldProvider(context)
        val notificationsAllowed = notificationsAllowedProvider(context)
        if (roleHeld) return notificationsAllowed
        if (!notificationsAllowed) return false

        val now = nowMs()
        val lastPosted = runCatching {
            settingRepository.getSettingValue(SettingKeys.SECURITY_ALERT_LAST_POSTED)?.toLongOrNull()
        }.getOrNull()
        if (lastPosted != null && now - lastPosted in 0 until ALERT_COOLDOWN_MS) {
            return false
        }

        val posted = runCatching { notificationPoster(context) }
            .onFailure { Timber.tag(TAG).w(it, "Role-lost alert failed") }
            .isSuccess
        if (posted) {
            runCatching {
                settingRepository.setSetting(SettingKeys.SECURITY_ALERT_LAST_POSTED, now.toString())
            }.onFailure { Timber.tag(TAG).w(it, "Failed to persist role alert timestamp") }
        }
        return false
    }
}
