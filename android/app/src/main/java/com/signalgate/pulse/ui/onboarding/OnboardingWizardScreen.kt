package com.signalgate.pulse.ui.onboarding

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.app.ActivityCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.signalgate.pulse.R
import com.signalgate.pulse.database.repositories.HeuristicsMode
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.ui.theme.*
import com.signalgate.pulse.ui.viewmodels.ContactItem
import com.signalgate.pulse.ui.viewmodels.ContactsViewModel
import org.koin.androidx.compose.koinViewModel
import timber.log.Timber

/**
 * OnboardingWizardScreen — Multi-step setup flow for new users.
 *
 * Steps:
 * 0a. EULA — binding agreement, must accept to proceed (unnumbered — precedes setup)
 * 0b. Welcome — confirms Pulse flavor, brief SignalGate Trinity mention (unnumbered)
 * 1. Permissions — Request the CALL_SCREENING role and required runtime permissions
 * 2. Contacts — Import and select contacts for auto-allow (whitelist)
 * 3. Sources — Select protection level / data sources
 * 4. Complete — Confirm setup and navigate to dashboard
 *
 * Step 0.1 (2026-07-02): RiskThresholdStep now persists onboarding_complete flag.
 * Users will not see this wizard on subsequent app launches.
 *
 * EULA/Welcome added [current session]: unnumbered preamble ahead of the numbered
 * "Step X of 3" flow (Permissions/Contacts/Sources) — deliberately excluded from that
 * counter, same treatment as the unnumbered Completion step, so the count keeps
 * meaning "configuration steps remaining" rather than "screens remaining."
 */

@Composable
fun OnboardingWizardScreen(
    navController: NavHostController,
    viewModel: OnboardingViewModel = koinViewModel()
) {
    // `navController` here is the OUTER, app-level controller passed down from
    // SignalGateNavGraph — it's already attached to that outer NavHost. A
    // NavHostController can only be attached to one NavHost at a time, so
    // reusing it below for this wizard's own NavHost caused:
    // "ViewModelStore should be set before setGraph call".
    //
    // Fix: give the wizard its own internal controller for step-to-step
    // navigation, and only hand the outer `navController` to the final step,
    // which is the one place that needs to navigate OUT to the outer graph's
    // "consumer_dashboard" destination.
    val wizardNavController = rememberNavController()
    val context = LocalContext.current
    val resumeDestination by viewModel.resumeDestination.collectAsState()
    val destination = resumeDestination

    // Wait for the saved step before showing the NavHost, so the wizard opens
    // on the first unfinished step without flashing the EULA screen.
    if (destination == null) {
        Box(modifier = Modifier.fillMaxSize().background(DeepSpaceBackground))
        return
    }

    val startDestination = remember(destination) {
        val pastPermissions = destination == OnboardingViewModel.STEP_CONTACTS ||
            destination == OnboardingViewModel.STEP_SOURCES ||
            destination == OnboardingViewModel.STEP_RISK
        if (!pastPermissions) {
            destination
        } else {
            val runtimeReady = viewModel.permissions
                .filter { it.isRequired }
                .all {
                    ContextCompat.checkSelfPermission(context, it.permission) ==
                        PackageManager.PERMISSION_GRANTED
                }
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
            val roleReady = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            if (runtimeReady && roleReady) destination else OnboardingViewModel.STEP_PERMISSIONS
        }
    }

    NavHost(navController = wizardNavController, startDestination = startDestination) {
        composable(OnboardingViewModel.STEP_EULA) {
            EulaStep(wizardNavController, viewModel)
        }
        composable(OnboardingViewModel.STEP_WELCOME) {
            WelcomeStep(wizardNavController, viewModel)
        }
        composable(OnboardingViewModel.STEP_PERMISSIONS) {
            PermissionsStep(wizardNavController, viewModel)
        }
        composable(OnboardingViewModel.STEP_CONTACTS) {
            ContactsImportStep(wizardNavController, viewModel)
        }
        composable(OnboardingViewModel.STEP_SOURCES) {
            SourcesSelectionStep(wizardNavController, viewModel)
        }
        composable(OnboardingViewModel.STEP_RISK) {
            RiskThresholdStep(navController, viewModel)
        }
    }
}

// ── STEP 0a: EULA ──────────────────────────────────────────────────────────────

/**
 * EulaStep — Binding agreement gate. First thing any user sees.
 *
 * IMPORTANT: the agreement text below is a structural placeholder only — it is
 * NOT reviewed or approved legal language and must not ship as-is. Get actual
 * terms from counsel before release. What's real here: the acceptance mechanic
 * (scroll-then-checkbox, persisted with a version string so a future terms
 * change can force re-acceptance without re-running the whole wizard).
 */
@Composable
fun EulaStep(navController: NavHostController, viewModel: OnboardingViewModel) {
    var agreed by remember { mutableStateOf(false) }
    val eulaAccepted by viewModel.eulaAccepted.collectAsState()
    val eulaAcceptError by viewModel.eulaAcceptError.collectAsState()

    LaunchedEffect(eulaAccepted) {
        if (eulaAccepted) navController.navigate(OnboardingViewModel.STEP_WELCOME)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "License Agreement",
            color = NeonCyan,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceGlass)
                .border(1.dp, BorderGlass, RoundedCornerShape(16.dp))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                item {
                    // PLACEHOLDER — see doc comment above. Not legal-reviewed text.
                    Text(
                        text = "SIGNALGATE PULSE — END USER LICENSE AGREEMENT (PLACEHOLDER)\n\n" +
                            "This placeholder stands in for the binding terms governing use of " +
                            "SignalGate Pulse, including acceptable use, call-screening data " +
                            "handling, and limitations of liability. Replace with reviewed legal " +
                            "text before any release build.\n\n" +
                            "By continuing, you will confirm your agreement to the final terms " +
                            "once they are in place.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = agreed,
                onCheckedChange = { agreed = it },
                colors = CheckboxDefaults.colors(checkedColor = NeonCyan)
            )
            Text(
                text = "I have read and agree to the terms above.",
                color = TextPrimary,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.markEulaAccepted(SettingKeys.EULA_CURRENT_VERSION) },
            enabled = agreed,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.5.dp, NeonCyan, RoundedCornerShape(28.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f),
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("I AGREE  ›", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        if (eulaAcceptError != null) {
            Text(
                text = eulaAcceptError ?: "",
                color = Color(0xFFFF6B6B),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ── STEP 0b: Welcome ───────────────────────────────────────────────────────────

/**
 * WelcomeStep — Introduces the SignalGate suite, confirms the Pulse flavor,
 * and sets expectations: one-time setup, then the app gets out of the way.
 *
 * The Trinity mention here is deliberately one line, not a feature tour of
 * SignalGate Pulse is designed as a set-and-forget experience — this is the
 * Pulse first-run moment,
 * not a cross-sell. Fuller Trinity detail belongs in Settings → About.
 */
@Composable
fun WelcomeStep(navController: NavHostController, viewModel: OnboardingViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scrollable content lives in a weighted Box (same pattern as EulaStep's
        // LazyColumn) so the CTA button below stays pinned and reachable, while the
        // content itself can scroll on short screens instead of overflowing.
        // Note: a verticalScroll Column and a weight(1f) child can't coexist in the
        // same Column — scroll gives unbounded height, weight needs bounded height —
        // so the scrollable region has to be isolated in its own weighted Box like this.
        // This also satisfies "nothing scrolls above/below BEGIN": the Button below
        // is a sibling of this Box in the outer, non-scrolling Column — it's never
        // part of the scrollable region, so scrolling only ever happens above it,
        // and it can never be scrolled out of view or have content stack on top of it.
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Compact top-to-bottom layout so this fits without scrolling on
                // most phones: minimal top padding, icon pulled close to the
                // headline, tightened line-heights, full-width paragraph wrapping
                // (fewer wrapped lines = shorter block), and a smaller hero shield
                // — that image was the single biggest space cost on this screen.
                // verticalScroll above still covers taller/smaller devices.
                Spacer(modifier = Modifier.height(8.dp))

                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.ic_signal_gate_logo),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "WELCOME TO",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "SIGNALGATE PULSE",
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Pulse is part of the SignalGate Trinity — built for set-and-forget " +
                        "protection that pulses to life exactly when you need it.",
                    color = NeonCyan,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.shield_logo),
                    contentDescription = "Shield",
                    modifier = Modifier.size(112.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "A one-time setup, then Pulse works quietly in the background — " +
                        "fewer bogus interruptions, without you having to manage a thing.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        Button(
            onClick = {
                viewModel.recordWizardStep(OnboardingViewModel.STEP_PERMISSIONS)
                navController.navigate(OnboardingViewModel.STEP_PERMISSIONS)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, AccentPrimary)),
                    shape = RoundedCornerShape(28.dp)
                ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f),
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("BEGIN  ›", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ── Step progress indicator ────────────────────────────────────────────────────

/**
 * StepIndicator — Visual progress indicator showing current step.
 * Displays text (e.g., "Step 1 of 3") and a dot sequence.
 *
 * @param currentStep Current step number (1-indexed)
 * @param totalSteps Total number of steps
 */
@Composable
private fun StepIndicator(currentStep: Int, totalSteps: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceGlass)
            .border(1.dp, BorderGlass, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Step $currentStep of $totalSteps",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.width(4.dp))
        HorizontalDivider(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp),
            color = BorderGlass,
            thickness = 1.dp
        )
        Spacer(modifier = Modifier.width(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(totalSteps) { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index < currentStep) NeonCyan
                            else BorderGlass
                        )
                )
            }
        }
    }
}

// ── STEP 1: Permissions ────────────────────────────────────────────────────────

/**
 * PermissionsStep — First step: Request Call Screening role and runtime permissions.
 *
 * Behavior:
 * - Checks current permission status on every resume
 * - One main button requests all missing required items, one step at a time
 * - Each row keeps its own Allow button as a fallback
 * - A blocked prompt shows an Open settings action instead of a dead request
 * - Advances to contacts step when all required items are granted
 *
 * @param navController Navigation controller for step progression
 * @param viewModel OnboardingViewModel for permission state management
 */
@Composable
fun PermissionsStep(navController: NavHostController, viewModel: OnboardingViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionStates by viewModel.permissionStates.collectAsState()
    val roleHeld by viewModel.callScreeningRoleHeld.collectAsState()
    val requestedPermissions by viewModel.requestedPermissions.collectAsState()
    var showLearnMore by remember { mutableStateOf(false) }
    val activity = context.findActivity()

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Re-check the moment the role picker returns, not only on the next
        // ON_RESUME, so the row and main button update at once.
        viewModel.checkCallScreeningRole(context)
    }

    val launchRole = {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
        roleLauncher.launch(
            roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        )
    }

    // Used for the main button (all missing required permissions in one request)
    // and for each row (one permission). After the runtime request, go straight
    // to the role picker if the role is the only thing still missing.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        results.forEach { (permission, granted) ->
            viewModel.onPermissionResult(permission, granted)
        }
        val allRequiredNow = viewModel.permissions
            .filter { it.isRequired }
            .all { viewModel.permissionStates.value[it.permission] == true }
        if (allRequiredNow && !viewModel.callScreeningRoleHeld.value) {
            launchRole()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updateAllPermissions(
                    viewModel.permissions.associate { item ->
                        item.permission to (ContextCompat.checkSelfPermission(
                            context, item.permission
                        ) == PackageManager.PERMISSION_GRANTED)
                    }
                )
                viewModel.checkCallScreeningRole(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun isGranted(permission: String): Boolean = permissionStates[permission] == true

    // A prompt is blocked when we asked before, it is still not granted, and
    // Android will no longer show the system dialog ("Don't ask again").
    fun isBlocked(permission: String): Boolean =
        permission in requestedPermissions &&
            !isGranted(permission) &&
            activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)

    fun ask(asked: List<String>) {
        if (asked.isEmpty()) return
        viewModel.markPermissionsRequested(asked)
        permissionLauncher.launch(asked.toTypedArray())
    }

    val required = viewModel.permissions.filter { it.isRequired }
    val optional = viewModel.permissions.filter { !it.isRequired }
    val missingRequiredRuntime = required.filter { !isGranted(it.permission) }
    val requestableRequired = missingRequiredRuntime.filter { !isBlocked(it.permission) }
    val remainingRequired = missingRequiredRuntime.size + if (roleHeld) 0 else 1
    val allReady = viewModel.allRequiredGranted() && roleHeld

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scrollable content in a weighted Box, CTA pinned below — same reasoning
        // as WelcomeStep (verticalScroll and weight(1f) can't share a Column).
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // Wordmark — icon matches the design mockup's 5-bar pulse mark
                // (ic_signal_gate_logo is now that vector, see drawable comment).
                // Text styling (letterSpacing, weight) widened to track the
                // mockup's spaced-out header look.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(R.drawable.ic_signal_gate_logo),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "SIGNAL GATE",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                        Text(
                            text = "PULSE",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                StepIndicator(currentStep = 1, totalSteps = 3)

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Step 1: Security Foundation",
                    color = NeonCyan,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Hero shield — pre-rendered glowing asset
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.shield_logo),
                    contentDescription = "Shield",
                    modifier = Modifier.size(140.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Allow the required items below. You can also allow them one by one.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Plain names and reasons only: the wizard no longer shows raw
                // Android permission constants. Only permissions the app uses
                // are listed (see OnboardingViewModel.permissions).
                if (required.isNotEmpty()) {
                    SectionLabel("Required")
                    Spacer(modifier = Modifier.height(8.dp))
                    required.forEach { item ->
                        val blocked = isBlocked(item.permission)
                        PermissionRow(
                            title = item.title,
                            description = item.description,
                            granted = isGranted(item.permission),
                            blocked = blocked,
                            grantLabel = if (blocked) "Settings" else "Allow",
                            onGrant = {
                                if (blocked) openAppSettings(context)
                                else ask(listOf(item.permission))
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Call screening is a system role, not a runtime permission.
                PermissionRow(
                    title = "Call screening",
                    description = "Let Pulse check each call before it reaches you.",
                    granted = roleHeld,
                    grantLabel = "Choose",
                    onGrant = launchRole
                )

                if (optional.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionLabel("Optional")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Optional items add features. You can allow them now or later in Settings.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    optional.forEach { item ->
                        val blocked = isBlocked(item.permission)
                        PermissionRow(
                            title = item.title,
                            description = item.description,
                            granted = isGranted(item.permission),
                            blocked = blocked,
                            grantLabel = if (blocked) "Settings" else "Allow",
                            onGrant = {
                                if (blocked) openAppSettings(context)
                                else ask(listOf(item.permission))
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // One main button: allow all missing required items, then continue.
        // When the only remaining item is blocked, it opens phone settings.
        val mainActionLabel = when {
            allReady -> "CONTINUE  ›"
            requestableRequired.isNotEmpty() || !roleHeld -> "ENABLE REQUIRED ITEMS"
            else -> "OPEN SETTINGS"
        }
        Button(
            onClick = {
                when {
                    allReady -> {
                        viewModel.recordWizardStep(OnboardingViewModel.STEP_CONTACTS)
                        navController.navigate(OnboardingViewModel.STEP_CONTACTS)
                    }
                    requestableRequired.isNotEmpty() ->
                        ask(requestableRequired.map { it.permission })
                    !roleHeld -> launchRole()
                    else -> openAppSettings(context)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, AccentPrimary)),
                    shape = RoundedCornerShape(28.dp)
                ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f),
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
        ) {
            Icon(
                imageVector = if (allReady) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = null,
                tint = if (allReady) NeonCyan else TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = mainActionLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        if (!allReady) {
            Text(
                text = "$remainingRequired left to allow.",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Learn More link
        HorizontalDivider(color = BorderGlass.copy(alpha = 0.4f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(onClick = { showLearnMore = true }) {
                Text("Learn More", color = NeonCyan, fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showLearnMore) {
        AlertDialog(
            onDismissRequest = { showLearnMore = false },
            title = { Text("About Call Screening", color = TextPrimary) },
            text = {
                Text(
                    "SignalGate Pulse uses Android's built-in Call Screening role to " +
                    "analyze incoming calls before your phone rings. This is a system-level " +
                    "permission — only one app can hold it at a time. Your calls are analyzed " +
                    "on-device and never sent to any external server.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showLearnMore = false }) {
                    Text("Got it", color = NeonCyan)
                }
            },
            containerColor = SurfaceDark
        )
    }
}

/**
 * SectionLabel — small uppercase section header used to separate Required vs
 * Optional permission groups on Step 1.
 */
@Composable
private fun SectionLabel(text: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text.uppercase(),
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
    }
}

/**
 * PermissionRow — one item, one button. Replaces the old single combined
 * "GRANT ACCESS" button that silently cycled through requesting every
 * ungranted permission array, then the call-screening role, across repeat
 * taps with no per-item feedback. Each row shows its own granted/not-granted
 * state and triggers only its own request.
 */
@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    blocked: Boolean = false,
    grantLabel: String = "Allow",
    onGrant: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) NeonCyan.copy(alpha = 0.08f) else SurfaceGlass,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (granted) NeonCyan.copy(alpha = 0.5f) else BorderGlass
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, color = TextSecondary, fontSize = 12.sp)
                if (blocked) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Blocked in phone settings. Open settings to allow it.",
                        color = Color(0xFFFF6B6B),
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Granted",
                    tint = NeonCyan,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                Button(
                    onClick = onGrant,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan.copy(alpha = 0.18f),
                        contentColor = NeonCyan
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(grantLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── STEP 2: Contacts ───────────────────────────────────────────────────────────

/**
 * ContactsImportStep — Second step: Select contacts for auto-allow whitelist.
 *
 * Behavior:
 * - Loads device contacts
 * - Allows search and filtering
 * - Multi-select with Select All / Clear buttons
 * - Saves selected contacts to UnifiedEntryEntity with action='ALLOW'
 * - "Skip" advances with neither allow nor block entries created — this step
 *   only ever grants ALLOW, never BLOCK, so there's no bulk-selection path that
 *   can isolate a user from their own contacts.
 * - Advances to sources step when saved (including the zero-selected and skip
 *   cases — previously, selecting zero contacts silently dead-ended the wizard
 *   with no way to proceed).
 *
 * @param navController Navigation controller for step progression
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsImportStep(
    navController: NavHostController,
    onboardingViewModel: OnboardingViewModel,
    viewModel: ContactsViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val contacts by viewModel.contacts.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val isSaved by viewModel.isSaved.collectAsState()
    val saveError by viewModel.saveError.collectAsState()
    // Bug fix: viewModel.filteredContacts / viewModel.selectedCount are plain getters
    // that read the raw StateFlow.value directly, bypassing Compose's snapshot-read
    // tracking entirely. Since `contacts` above is never otherwise read in this
    // composable, Compose had no dependency to recompose on — so selectAll()/
    // clearSelection()/toggleContact() updated the ViewModel's data but the LazyColumn
    // (and the "N selected" count) never redrew, which is why Select All looked like
    // it did nothing. Deriving both from the already-collected `contacts` state fixes
    // it: now they're genuine Compose State reads that trigger recomposition.
    val filteredContacts = remember(contacts, searchQuery) {
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) contacts
        else contacts.filter {
            it.displayName.lowercase().contains(query) || it.phoneNumber.contains(query)
        }
    }
    val selectedCount = remember(contacts) { contacts.count { it.isSelected } }

    LaunchedEffect(Unit) { viewModel.loadContacts(context) }
    LaunchedEffect(isSaved) {
        if (isSaved) {
            onboardingViewModel.recordWizardStep(OnboardingViewModel.STEP_SOURCES)
            navController.navigate(OnboardingViewModel.STEP_SOURCES)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        StepIndicator(currentStep = 2, totalSteps = 3)

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Step 2: Contacts Auto-Allow",
            color = NeonCyan,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "The app reads your contacts only to show this list. Nothing is saved until you tap IMPORT & CONTINUE. Choose which contacts to allow.",
            color = TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
        )

        TextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search contacts...", color = TextSecondary) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary)
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceGlass,
                unfocusedContainerColor = SurfaceGlass,
                focusedIndicatorColor = NeonCyan,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$selectedCount selected", color = NeonCyan, fontSize = 13.sp)
            Row {
                TextButton(onClick = { viewModel.selectAll() }) {
                    Text("Select All", color = NeonCyan, fontSize = 12.sp)
                }
                TextButton(onClick = { viewModel.clearSelection() }) {
                    Text("Clear", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NeonCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredContacts) { contact ->
                    ContactRow(
                        contact = contact,
                        onToggle = { viewModel.toggleContact(contact.normalizedNumber) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (saveError != null) {
            Text(
                text = saveError ?: "",
                color = Color(0xFFFF6B6B),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Button(
            onClick = { viewModel.saveSelectedToAllowList() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.5.dp, NeonCyan, RoundedCornerShape(28.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f),
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(28.dp),
            enabled = !isLoading && !isSaving
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = TextPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("IMPORT & CONTINUE  ›", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        TextButton(
            onClick = { viewModel.skipContactImport() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading && !isSaving
        ) {
            Text(
                "Skip contacts",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * ContactRow — Individual contact selection row.
 *
 * @param contact Contact to display
 * @param onToggle Callback when user toggles selection
 */
@Composable
fun ContactRow(contact: ContactItem, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceGlass,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.displayName, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(contact.phoneNumber, color = TextSecondary, fontSize = 12.sp)
            }
            Checkbox(
                checked = contact.isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = NeonCyan,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = Color.Black
                )
            )
        }
    }
}

// ── STEP 3: Sources ────────────────────────────────────────────────────────────

/**
 * SourcesSelectionStep — Third step: on-device gray-zone heuristics protection
 * level. This is real, not a placeholder: CallRiskEvaluator (the STIR/SHAKEN +
 * source-match gray-zone scorer) is already built and already wired into
 * CallScreeningEngine at the Tier 4/5 boundary — see CallScreeningEngine's doc
 * comment. What was missing was a user-facing control for it; previously the
 * risk threshold was a hardcoded constant. This screen sets HeuristicsMode,
 * persisted immediately (not deferred to wizard completion) via
 * OnboardingViewModel.setHeuristicsMode(), which CallScreeningEngine now reads
 * on every call. See SettingKeys.kt's HeuristicsMode enum for exactly what
 * number backs each level.
 *
 * @param navController Navigation controller for step progression
 * @param viewModel OnboardingViewModel — same instance the rest of the wizard uses
 */
@Composable
fun SourcesSelectionStep(navController: NavHostController, viewModel: OnboardingViewModel) {
    val selectedMode by viewModel.heuristicsMode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StepIndicator(currentStep = 3, totalSteps = 3)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "Step 3: Protection Level",
                    color = NeonCyan,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "On-device heuristics review borderline calls that don't match a " +
                        "known list — no data ever leaves your phone. Choose how " +
                        "sensitive that review should be.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                HeuristicsMode.entries.forEach { mode ->
                    ProtectionLevelOption(
                        mode = mode,
                        selected = mode == selectedMode,
                        onSelect = { viewModel.setHeuristicsMode(mode) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                viewModel.recordWizardStep(OnboardingViewModel.STEP_RISK)
                navController.navigate(OnboardingViewModel.STEP_RISK)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.5.dp, NeonCyan, RoundedCornerShape(28.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                "CONTINUE  ›",
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextPrimary
            )
        }
    }
}

/**
 * ProtectionLevelOption — single selectable protection-level card for Step 3.
 */
@Composable
private fun ProtectionLevelOption(
    mode: HeuristicsMode,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val subtitle = mode.description
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) NeonCyan.copy(alpha = 0.14f) else SurfaceGlass,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NeonCyan else BorderGlass
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    mode.label,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) NeonCyan else Color.Transparent)
                    .border(1.5.dp, if (selected) NeonCyan else TextSecondary, CircleShape)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ── STEP 4: Completion ─────────────────────────────────────────────────────────

/**
 * RiskThresholdStep — Final step: Confirm setup and navigate to dashboard.
 *
 * Step 2.6: onboarding_complete now migrated to SettingEntry via
 * OnboardingViewModel.markOnboardingComplete(), replacing the direct
 * SharedPreferences write this step used to make. Follows the same
 * screen-observes-ViewModel-state pattern as ContactsImportStep's isSaved:
 * this Composable calls markOnboardingComplete() and reacts to
 * onboardingCompleted via LaunchedEffect — it never touches SettingRepository,
 * or persistence of any kind, directly.
 *
 * @param navController Navigation controller for final navigation — this is
 *   deliberately the OUTER app-level controller (see OnboardingWizardScreen's
 *   doc comment), since this is the one step that navigates out of the wizard.
 * @param viewModel OnboardingViewModel — same instance the rest of the wizard uses.
 */
@Composable
fun RiskThresholdStep(navController: NavHostController, viewModel: OnboardingViewModel) {
    val context = LocalContext.current
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

    // Both completion buttons persist onboarding_complete the same way — they only
    // differ in what happens once that's confirmed saved. This flag records which
    // one the user tapped so the single onboardingCompleted LaunchedEffect below
    // knows whether to navigate into the dashboard UI or just background the app.
    var landingAction by remember { mutableStateOf<CompletionAction?>(null) }

    LaunchedEffect(onboardingCompleted) {
        if (onboardingCompleted) {
            Timber.tag("OnboardingWizard").i("Onboarding marked complete")
            when (landingAction) {
                CompletionAction.PULSE_MODE -> {
                    // Pulse Mode: set-and-forget call blocking runs quietly in the
                    // background; the user is only pulled back in via the pulsed-
                    // vibration notification when a call needs their input. So this
                    // doesn't navigate anywhere in-app — it backgrounds the whole
                    // task, same as pressing Home, leaving the wizard/dashboard UI
                    // dismissed rather than swapped for another screen.
                    (context as? Activity)?.moveTaskToBack(true)
                }
                else -> {
                    // Routes must match Screen.kt's registered route strings exactly —
                    // "dashboard" / "onboarding" (Screen.Dashboard.route / Screen.Onboarding.route),
                    // NOT "consumer_dashboard" / "onboarding_wizard". Navigating to a route that
                    // isn't registered in SignalGateNavGraph throws immediately, which is what was
                    // crashing the app on "Go To Dashboard" — this is the outer app-level
                    // navController (see OnboardingWizardScreen's doc comment), so it resolves
                    // against SignalGateNavGraph's routes, not this wizard's internal ones.
                    navController.navigate("dashboard") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBackground)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "You're all set.",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "SignalGate Pulse is now protecting your calls.",
            color = TextSecondary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                landingAction = CompletionAction.DASHBOARD
                viewModel.markOnboardingComplete()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.5.dp, NeonCyan, RoundedCornerShape(28.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                "GO TO DASHBOARD  ›",
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                landingAction = CompletionAction.PULSE_MODE
                viewModel.markOnboardingComplete()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.dp, BorderGlass, RoundedCornerShape(28.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceGlass
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                "GO TO PULSE MODE  ›",
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Pulse Mode runs quietly in the background — we'll pulse-alert you only when a call needs your decision.",
            color = TextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

private enum class CompletionAction { DASHBOARD, PULSE_MODE }

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
