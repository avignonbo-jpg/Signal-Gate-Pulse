package com.signalgate.pulse.ui.screens

import android.app.role.RoleManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.signalgate.pulse.R
import com.signalgate.pulse.ui.components.AdvancedGlassCard
import com.signalgate.pulse.ui.components.LowBatterySyncCard
import com.signalgate.pulse.ui.components.isIgnoringBatteryOptimizations
import com.signalgate.pulse.ui.components.rememberLowBatterySyncWarningState
import com.signalgate.pulse.ui.components.requestBatteryOptimizationExemption
import com.signalgate.pulse.ui.dashboard.DashboardViewModel
import com.signalgate.pulse.ui.theme.*
import org.koin.androidx.compose.koinViewModel

/**
 * ConsumerDashboard — the default home screen for Pulse users.
 *
 * Visual spec from approved mockup:
 *   - Top: logo wordmark left, three-dot menu right
 *   - Hero: glassmorphic card, glowing shield asset, SHIELD ACTIVE/INACTIVE,
 *           subtitle "Your protection is running in the background."
 *   - Two stat cards: Calls Screened Today + Threats Blocked with cyan counts
 *   - SETTINGS pill button with cyan border glow
 *
 * Phase 2 Step 2.2. wired to real DashboardViewModel state (Steps 2.3–2.5).
 * startDestination in NavGraph replaces OperationalDashboard for Pulse users.
 *
 * 2026-08-15: the "View Recent Activity ›" text link → Screen.Digest that used
 * to sit below the SETTINGS button was removed and moved to the nav drawer
 * ("Blocked Calls" — see GlassmorphicDrawerContent.kt). It sat directly in the
 * scroll path on dashboard open, in the way of just viewing the dashboard.
 * Screen.Digest is still reachable — via the drawer, and via the existing
 * signalgate://digest notification deep link — just no longer from here.
 */
@Composable
fun ConsumerDashboardScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToPermissionSettings: () -> Unit = {},
    onLaunchOnboarding: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shieldActive by viewModel.shieldActive.collectAsState()
    val blockedToday by viewModel.blockedToday.collectAsState()
    val callsScreened by viewModel.callsScreenedToday.collectAsState(initial = 0)
    val sourceActionError by viewModel.sourceActionError.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val sources by viewModel.dataSources.collectAsState(initial = emptyList())
    val allowSyncOnLowBattery by viewModel.allowSyncOnLowBattery.collectAsState()
    val batteryPromptSeen by viewModel.batteryOptimizationPromptSeen.collectAsState()

    var batteryExempt by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    val lowBatteryWarning = rememberLowBatterySyncWarningState(
        sources = sources,
        allowSyncOnLowBattery = allowSyncOnLowBattery
    )

    LaunchedEffect(sourceActionError) {
        sourceActionError?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearSourceActionError()
        }
    }

    // First-launch → onboarding routing, ported from the retired OperationalDashboard.
    // Step 2.6: now reads isOnboardingComplete from DashboardViewModel (backed by
    // SettingRepository) instead of SharedPreferences directly — this Composable no
    // longer touches persistence at all. OnboardingViewModel.markOnboardingComplete()
    // is the write side; both moved to SettingEntry together, as planned.
    //
    // Nullable on purpose: null means "still loading," and must never be treated as
    // "not complete" — see DashboardViewModel's doc comment on this flow.
    val isOnboardingComplete by viewModel.isOnboardingComplete.collectAsState()
    LaunchedEffect(isOnboardingComplete) {
        if (isOnboardingComplete == false) {
            onLaunchOnboarding()
        }
    }

    // Recheck role on every resume — never cached. Check once when the screen
    // starts too: composition can happen after ON_RESUME has already fired, and
    // waiting for the next resume would leave the card on the unknown state.
    DisposableEffect(lifecycleOwner) {
        viewModel.checkShieldStatus(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkShieldStatus(context)
                viewModel.refreshCounters()
                batteryExempt = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
    ) {

        // ── Top bar ──────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo + wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlowingSignalBars(
                    modifier = Modifier.size(36.dp)
                )
                Column {
                    Text(
                        text = "SIGNAL GATE",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "PULSE",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = { /* future: settings menu */ }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Menu",
                    tint = TextSecondary
                )
            }
        }

        // ── Scrollable content ───────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Hero shield card ─────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                GlassSurface.copy(alpha = 0.7f),
                                SurfaceDark.copy(alpha = 0.5f)
                            )
                        )
                    )
                    .border(1.dp, BorderGlass, RoundedCornerShape(20.dp))
                    .then(
                        if (shieldActive == false) {
                            Modifier.clickable {
                                val roleManager =
                                    context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                                context.startActivity(
                                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // SG shield asset — pre-rendered PNG with baked cyan glow on the SG
                    Box(modifier = Modifier.height(78.dp), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.shield_sg_hero),
                            contentDescription = "Shield",
                            modifier = Modifier.requiredHeight(98.dp)
                        )
                    }

                    // shieldActive is null until the first RoleManager read finishes.
                    // Show no status text for that moment so a granted role never
                    // flashes red "SHIELD INACTIVE" when the app opens.
                    when (shieldActive) {
                        true -> {
                            Text(
                                text = "SHIELD ACTIVE",
                                color = TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )

                            Text(
                                text = "Your protection is running\nin the background.",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        false -> {
                            Text(
                                text = "SHIELD INACTIVE",
                                color = NeonRed,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )

                            Text(
                                text = "Call screening role not granted.\nTap to restore protection.",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "MANAGE PERMISSIONS",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.clickable(onClick = onNavigateToPermissionSettings)
                            )
                        }
                        null -> Unit
                    }
                }
            }

            if (isOnboardingComplete == true && batteryExempt == false) {
                BatteryOptimizationCard(
                    onAllow = { requestBatteryOptimizationExemption(context) }
                )
            }

            if (isOnboardingComplete == true && lowBatteryWarning.showWarning) {
                LowBatterySyncCard(
                    batteryPercent = lowBatteryWarning.batteryPercent,
                    isSyncing = isSyncing,
                    onSyncNow = { viewModel.syncAllSources() },
                    onAllowLowBattery = {
                        viewModel.setSyncOnLowBattery(context, true)
                        viewModel.syncAllSources()
                    }
                )
            }

            // ── Stat cards ───────────────────────────────────────────────────
            StatCard(
                icon = Icons.Default.Phone,
                label = "Calls Screened Today:",
                count = callsScreened
            )

            StatCard(
                icon = Icons.Default.Shield,
                label = "Threats Blocked:",
                count = blockedToday
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Settings button ──────────────────────────────────────────────
            Button(
                onClick = onNavigateToSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .border(
                        width = 1.5.dp,
                        color = NeonCyan,
                        shape = RoundedCornerShape(28.dp)
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SurfaceDark.copy(alpha = 0.6f),
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "SETTINGS",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = TextPrimary
                )
            }

            // "View Recent Activity" link REMOVED (2026-08-15) — moved to the nav
            // drawer as "Blocked Calls" (Screen.Digest). It sat directly in the
            // scroll path between the SETTINGS button and the bottom of the
            // dashboard, in the way of just viewing the dashboard on open. Do not
            // re-add a dashboard-level shortcut to Screen.Digest without checking
            // whether the drawer entry (GlassmorphicDrawerContent.kt) already
            // covers the need — duplicating both would reintroduce the crowding
            // this fixed. See PROJECT_LEDGER.md, 2026-08-15 entry.

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Post-onboarding prompt: battery optimization can only be requested after
    // onboarding completes, so ask once on the first dashboard visit.
    val showBatteryOptimizationPrompt =
        isOnboardingComplete == true && batteryExempt == false && batteryPromptSeen == false
    if (showBatteryOptimizationPrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.markBatteryOptimizationPromptSeen() },
            title = { Text("Keep Pulse running in the background") },
            text = {
                Text(
                    "Android battery saving can pause call screening and automatic data " +
                        "sync when the screen is off. Allow SignalGate Pulse to run without " +
                        "battery limits. You can change this later in Permission Settings."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.markBatteryOptimizationPromptSeen()
                    requestBatteryOptimizationExemption(context)
                }) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.markBatteryOptimizationPromptSeen() }) {
                    Text("Not now")
                }
            }
        )
    }
}

@Composable
private fun BatteryOptimizationCard(onAllow: () -> Unit) {
    AdvancedGlassCard {
        Text(
            text = "Battery optimization is on",
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Android can pause call screening and data sync in the background.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(onClick = onAllow) {
            Text("Allow background running")
        }
    }
}

// ── GlowingSignalBars ─────────────────────────────────────────────────────────

/**
 * Top-bar signal pulse mark with a cyan neon halo, matching the 5-bar mark
 * used across the app. Bars use the same short -> tall -> short silhouette and
 * cyan-to-blue gradient as ic_signal_gate_logo, with blurred glow passes drawn
 * underneath the crisp core.
 */
@Composable
private fun GlowingSignalBars(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val scale = size.width / 24f
        val barStrokeWidth = 2.6f * scale
        // x, top y, bottom y in the 24-unit viewport of ic_signal_gate_logo
        val bars = listOf(
            Triple(4.4f, 9f, 15f),
            Triple(8.2f, 6f, 18f),
            Triple(12f, 3f, 21f),
            Triple(15.8f, 6f, 18f),
            Triple(19.6f, 9f, 15f)
        )

        drawIntoCanvas { canvas ->
            val glowPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                strokeCap = android.graphics.Paint.Cap.ROUND
                setStrokeWidth(barStrokeWidth * 2.2f)
                setColor(android.graphics.Color.argb(95, 0, 229, 255))
                maskFilter = android.graphics.BlurMaskFilter(
                    11f * scale,
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            bars.forEach { (x, top, bottom) ->
                canvas.nativeCanvas.drawLine(
                    x * scale,
                    top * scale,
                    x * scale,
                    bottom * scale,
                    glowPaint
                )
            }

            val innerGlowPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                strokeCap = android.graphics.Paint.Cap.ROUND
                setStrokeWidth(barStrokeWidth * 1.5f)
                setColor(android.graphics.Color.argb(150, 0, 229, 255))
                maskFilter = android.graphics.BlurMaskFilter(
                    5f * scale,
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            bars.forEach { (x, top, bottom) ->
                canvas.nativeCanvas.drawLine(
                    x * scale,
                    top * scale,
                    x * scale,
                    bottom * scale,
                    innerGlowPaint
                )
            }
        }

        val barBrush = Brush.verticalGradient(
            colors = listOf(NeonCyan, AccentPrimary),
            startY = 0f,
            endY = size.height
        )
        bars.forEach { (x, top, bottom) ->
            drawLine(
                brush = barBrush,
                start = Offset(x * scale, top * scale),
                end = Offset(x * scale, bottom * scale),
                strokeWidth = barStrokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

// ── StatCard ──────────────────────────────────────────────────────────────────

@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        GlassSurface.copy(alpha = 0.6f),
                        SurfaceDark.copy(alpha = 0.4f)
                    )
                )
            )
            .border(1.dp, BorderGlass, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular icon
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AccentPrimary.copy(alpha = 0.15f))
                .border(1.dp, AccentPrimary.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = label,
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )

        // Vertical divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(32.dp)
                .background(BorderGlass)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = count.toString(),
            color = NeonCyan,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ── Composable Image wrapper (avoids import conflict with Material Icon) ───────

@Composable
private fun Image(
    painter: androidx.compose.ui.graphics.painter.Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
