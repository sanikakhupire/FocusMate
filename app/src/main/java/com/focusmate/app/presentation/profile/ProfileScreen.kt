package com.focusmate.app.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focusmate.app.core.utils.AppBlockerHelper
import com.focusmate.app.core.utils.FocusMateCard
import com.focusmate.app.core.utils.InstalledApp
import com.focusmate.app.core.utils.SectionHeader
import com.focusmate.app.core.utils.StudyReminderScheduler
import com.focusmate.app.core.utils.rememberAppContainer
import com.focusmate.app.core.utils.viewModelFactory

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val container = rememberAppContainer()
    val viewModel: ProfileViewModel = viewModel(
        factory = viewModelFactory {
            ProfileViewModel(
                preferencesRepository = container.userPreferencesRepository,
                authRepository = container.authRepository
            )
        }
    )
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasUsagePermission by remember {
        mutableStateOf(AppBlockerHelper.hasUsageStatsPermission(context))
    }
    var hasOverlayPermission by remember {
        mutableStateOf(AppBlockerHelper.hasOverlayPermission(context))
    }
    var showBlockedAppsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.focusRemindersEnabled) {
        StudyReminderScheduler.syncReminderSchedule(context, state.focusRemindersEnabled)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePermission = AppBlockerHelper.hasUsageStatsPermission(context)
                hasOverlayPermission = AppBlockerHelper.hasOverlayPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile & Preferences",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SectionHeader(title = "Account")

            val user = state.currentUser
            if (user != null) {
                FocusMateCard {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = viewModel::signOut,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign Out", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            } else {
                AuthCard(
                    formState = state.authForm,
                    onToggleMode = viewModel::toggleAuthMode,
                    onSignIn = viewModel::signIn,
                    onSignUp = viewModel::signUp
                )
            }

            SectionHeader(title = "Examination Target")

            FocusMateCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.availableTargets.forEach { target ->
                        FilterChip(
                            selected = state.selectedExamTarget == target,
                            onClick = { viewModel.selectExamTarget(target) },
                            label = { Text(target) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            SectionHeader(title = "Daily Focus Goal")

            FocusMateCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.availableDailyTargets.forEach { minutes ->
                        val hours = minutes / 60
                        FilterChip(
                            selected = state.dailyTargetMinutes == minutes,
                            onClick = { viewModel.selectDailyTargetMinutes(minutes) },
                            label = { Text("${hours}h") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            SectionHeader(title = "Study Preferences")

            FocusMateCard {
                PreferenceSwitchRow(
                    title = "Distraction App Blocker",
                    subtitle = "Block selected apps during active focus sessions",
                    checked = state.appBlockerEnabled,
                    onCheckedChange = viewModel::toggleAppBlocker
                )

                if (state.appBlockerEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!hasUsagePermission) {
                        OutlinedButton(
                            onClick = { AppBlockerHelper.openUsageAccessSettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Grant Usage Access Permission",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (!hasOverlayPermission) {
                        OutlinedButton(
                            onClick = { AppBlockerHelper.openOverlaySettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Grant Display Over Other Apps",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = { showBlockedAppsDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Manage Blocked Apps (${state.blockedPackages.size} selected)",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                PreferenceSwitchRow(
                    title = "Strict Focus Mode",
                    subtitle = "Lock Pause and Reset while a focus session is active",
                    checked = state.strictModeEnabled,
                    onCheckedChange = viewModel::toggleStrictMode
                )
                Spacer(modifier = Modifier.height(14.dp))
                PreferenceSwitchRow(
                    title = "Focus Reminders",
                    subtitle = "Daily study session reminders",
                    checked = state.focusRemindersEnabled,
                    onCheckedChange = viewModel::toggleFocusReminders
                )
            }
        }
    }

    if (showBlockedAppsDialog) {
        val installedApps = remember { AppBlockerHelper.getInstalledLaunchableApps(context) }
        BlockedAppsDialog(
            apps = installedApps,
            selectedPackages = state.blockedPackages,
            onToggleApp = viewModel::toggleBlockedPackage,
            onDismiss = { showBlockedAppsDialog = false }
        )
    }
}

@Composable
private fun AuthCard(
    formState: AuthFormState,
    onToggleMode: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (name: String, email: String, password: String) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    FocusMateCard {
        Text(
            text = if (formState.isSignUpMode) "Create Account" else "Sign In",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (formState.isSignUpMode) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (formState.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formState.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                if (formState.isSignUpMode) {
                    onSignUp(displayName, email, password)
                } else {
                    onSignIn(email, password)
                }
            },
            enabled = !formState.isLoading,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (formState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(if (formState.isSignUpMode) "Create Account" else "Sign In")
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(
            onClick = onToggleMode,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = if (formState.isSignUpMode) {
                    "Already have an account? Sign In"
                } else {
                    "New to FOCUSMATE? Create Account"
                },
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun BlockedAppsDialog(
    apps: List<InstalledApp>,
    selectedPackages: Set<String>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Select Apps to Block",
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            if (apps.isEmpty()) {
                Text(
                    text = "No launchable apps found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in selectedPackages,
                                onCheckedChange = { onToggleApp(app.packageName) }
                            )
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
