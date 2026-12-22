package com.signalgate.pulse.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.logic.ReliableSourceManager
import com.signalgate.pulse.logic.SyncBatteryPolicy
import com.signalgate.pulse.ui.theme.NeonOrange
import com.signalgate.pulse.ui.theme.TextSecondary

data class LowBatterySyncWarningState(
    val batteryPercent: Int?,
    val showWarning: Boolean
)

/**
 * Reads the live battery state and checks for stale enabled federal sources.
 * Shared by the dashboard and Data Sources so both screens show the same warning.
 */
@Composable
fun rememberLowBatterySyncWarningState(
    sources: List<SourceEntity>,
    allowSyncOnLowBattery: Boolean
): LowBatterySyncWarningState {
    val context = LocalContext.current
    var batteryStatus by remember(context) {
        mutableStateOf(SyncBatteryPolicy.batteryStatus(context))
    }

    DisposableEffect(context) {
        val appContext = context.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                batteryStatus = SyncBatteryPolicy.batteryStatus(appContext)
            }
        }
        // System broadcast: EXPORTED is required on newer Android versions.
        // The action is protected, so other apps cannot send it.
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose { runCatching { appContext.unregisterReceiver(receiver) } }
    }

    val hasStaleFederal = sources.any { source ->
        ReliableSourceManager.isManagedFederalSource(source) &&
            ReliableSourceManager.isSourceStale(source)
    }
    return LowBatterySyncWarningState(
        batteryPercent = batteryStatus.percent,
        showWarning = SyncBatteryPolicy.shouldWarnSyncDelayed(
            batteryLow = batteryStatus.isLow,
            allowSyncOnLowBattery = allowSyncOnLowBattery,
            hasStaleEnabledFederalSource = hasStaleFederal
        )
    )
}

/**
 * Warns that the daily automatic sync is waiting for the battery to charge.
 * Gives two choices: run a manual sync now, or let automatic sync run on low
 * battery from now on.
 */
@Composable
fun LowBatterySyncCard(
    batteryPercent: Int?,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onAllowLowBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    AdvancedGlassCard(modifier = modifier) {
        val levelText = batteryPercent?.let { " ($it%)" } ?: ""
        Text(
            text = "Battery is low$levelText",
            color = NeonOrange,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Daily automatic sync waits until the battery is charged. " +
                "Sync now, or allow sync on low battery.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onSyncNow, enabled = !isSyncing) {
                Text("Sync now")
            }
            TextButton(onClick = onAllowLowBattery) {
                Text("Allow on low battery")
            }
        }
    }
}
