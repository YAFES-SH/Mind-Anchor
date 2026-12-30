package com.example.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.Prefs
import com.example.data.ProfileImageHelper
import com.example.data.RecallRepository
import com.example.data.StudyRoles
import com.example.data.Transfer
import com.example.security.PinStore
import com.example.security.biometricAvailabilityMessage
import com.example.security.canUseBiometrics
import com.example.security.launchBiometricPrompt
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.findFragmentActivity
import com.example.ui.components.rememberSafeImagePicker
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemeMode
import com.example.update.ChangelogResult
import com.example.update.InstallStartResult
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DEVELOPER_EMAIL = "mdyafes09@gmail.com"
private var lastBiometricStatus: Pair<Boolean, String?>? = null

private val SettingsProfileShape = RoundedCornerShape(24.dp)
private val SettingsCardShape = RoundedCornerShape(22.dp)
private val SettingsSegmentOuterShape = RoundedCornerShape(14.dp)
private val SettingsSegmentItemShape = RoundedCornerShape(11.dp)
private val SettingsPillShape = RoundedCornerShape(999.dp)
private val SettingsDialogShape = RoundedCornerShape(26.dp)
private val SettingsChoiceShape = RoundedCornerShape(18.dp)
private val SettingsFieldShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: Prefs,
    pinStore: PinStore,
    repository: RecallRepository,
    onBeforeExternalActivity: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val prefState by prefs.state.collectAsStateWithLifecycle()
    val isPinSet by pinStore.isPinSet.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val currentThemeMode = remember(prefState.themeMode) { ThemeMode.fromKey(prefState.themeMode) }
    val biometricStatus by produceState(lastBiometricStatus, activity) {
        value = withContext(Dispatchers.Default) {
            canUseBiometrics(activity) to biometricAvailabilityMessage(activity)
        }
        lastBiometricStatus = value
    }
    val biometricSupported = biometricStatus?.first ?: true
    val biometricMessage = biometricStatus?.second

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showBiometricSetupDialog by remember { mutableStateOf(false) }
    var feedbackDialogType by remember { mutableStateOf<String?>(null) } // "bug" or "feature"
    var showAboutDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var loadingChangelog by remember { mutableStateOf(false) }
    var changelogResult by remember { mutableStateOf<ChangelogResult?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    val launchAvatarPicker = rememberSafeImagePicker(
        onBeforeLaunch = onBeforeExternalActivity,
        onImagePicked = { uri ->
            scope.launch {
                val saved = ProfileImageHelper.saveAvatarFromUri(context, uri)
                if (saved != null) {
                    prefs.saveProfile(prefState.userName, prefState.userRole, saved)
                    snackbarHostState.showSnackbar("Profile photo updated.", duration = SnackbarDuration.Short)
                } else {
                    snackbarHostState.showSnackbar("Could not load that image.", duration = SnackbarDuration.Short)
                }
            }
        },
        onUnavailable = {
            scope.launch {
                snackbarHostState.showSnackbar("No photo picker found on this device.", duration = SnackbarDuration.Short)
            }
        }
    )

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    val decks = repository.getAllDecks()
                    val cards = repository.getAllCards()
                    val json = Transfer.serialize(decks, cards)
                    Transfer.writeToUri(context, uri, json)
                    decks.size to cards.size
                }
                snackbarHostState.showSnackbar(
                    "Saved ${summary.first} deck${if (summary.first == 1) "" else "s"} and ${summary.second} card${if (summary.second == 1) "" else "s"}.",
                    duration = SnackbarDuration.Short
                )
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Export failed: ${e.message ?: "could not write file"}",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    val text = Transfer.readFromUri(context, uri)
                    val payload = Transfer.parse(text)
                    repository.mergeBackup(payload)
                }
                snackbarHostState.showSnackbar(
                    "Imported ${summary.decksAdded} deck${if (summary.decksAdded == 1) "" else "s"} and ${summary.cardsAdded} card${if (summary.cardsAdded == 1) "" else "s"}.",
                    duration = SnackbarDuration.Short
                )
            } catch (_: Exception) {
                snackbarHostState.showSnackbar(
                    "Could not read that backup file. Choose a valid JSON backup.",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    fun launchExportSafe() {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        onBeforeExternalActivity()
        try {
            exportLauncher.launch("mind-anchor-backup-$stamp.json")
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbarHostState.showSnackbar("No file manager available to save backups.", duration = SnackbarDuration.Short)
            }
        } catch (_: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("Could not open the file saver on this device.", duration = SnackbarDuration.Short)
            }
        }
    }

    fun launchImportSafe() {
        onBeforeExternalActivity()
        try {
            importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbarHostState.showSnackbar("No file picker available to import backups.", duration = SnackbarDuration.Short)
            }
        } catch (_: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("Could not open the file picker on this device.", duration = SnackbarDuration.Short)
            }
        }
    }

    fun openReleaseNotes() {
        showChangelogDialog = true
        loadingChangelog = true
        changelogResult = null
        scope.launch {
            changelogResult = UpdateChecker.fetchChangelog(
                changelogUrl = BuildConfig.CHANGELOG_URL,
                githubRepo = BuildConfig.GITHUB_REPO,
                currentVersion = BuildConfig.VERSION_NAME
            )
            loadingChangelog = false
        }
    }

    fun launchEmailFeedback(type: String, details: String) {
        val subject = if (type == "bug") "[Mind Anchor Bug Report]" else "[Mind Anchor Feature Request]"
        val body = buildString {
            appendLine(details.trim())
            appendLine()
            appendLine("---")
            appendLine("App: Mind Anchor v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:$DEVELOPER_EMAIL".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        onBeforeExternalActivity()
        try {
            context.startActivity(Intent.createChooser(intent, "Send email"))
        } catch (_: Exception) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Support email", DEVELOPER_EMAIL))
            scope.launch {
                snackbarHostState.showSnackbar("No email app found — copied $DEVELOPER_EMAIL", duration = SnackbarDuration.Short)
            }
        }
    }

    val onEditProfileClick = remember { { showProfileDialog = true } }
    val onOpenPinDialog = remember(isPinSet) {
        { if (isPinSet) showDisablePinDialog = true else showPinSetupDialog = true }
    }
    val onExportClick = remember(exportLauncher, onBeforeExternalActivity) { { launchExportSafe() } }
    val onImportClick = remember(importLauncher, onBeforeExternalActivity) { { launchImportSafe() } }
    val onOpenBugDialog = remember { { feedbackDialogType = "bug" } }
    val onOpenFeatureDialog = remember { { feedbackDialogType = "feature" } }
    val onOpenAboutDialog = remember { { showAboutDialog = true } }
    val onReleaseNotesClick = remember { { openReleaseNotes() } }

    val primary = MaterialTheme.colorScheme.primary
    val profileCardSurface = MaterialTheme.colorScheme.surface
    val profileCardBrush = remember(primary, isDark, profileCardSurface) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    primary.copy(alpha = 0.22f),
                    profileCardSurface
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    primary.copy(alpha = 0.14f),
                    primary.copy(alpha = 0.05f)
                )
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    if (value != SwipeToDismissBoxValue.Settled) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        true
                    } else false
                }
            )
            LaunchedEffect(snackbarHostState.currentSnackbarData) {
                if (snackbarHostState.currentSnackbarData != null) {
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }
            }
            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {},
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 86.dp),
                content = { SnackbarHost(snackbarHostState) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 144.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "title", contentType = "header") {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // 1. Local Profile Card (follows Android 12+ dynamic system color)
                item(key = "profile", contentType = "profile") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SettingsProfileShape)
                            .clickable(role = Role.Button, onClick = onEditProfileClick)
                            .testTag("settings_profile_card"),
                        shape = SettingsProfileShape,
                        color = profileCardSurface,
                        border = BorderStroke(
                            1.dp,
                            primary.copy(alpha = if (isDark) 0.35f else 0.28f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(brush = profileCardBrush)
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // No clip on the outer Box so the camera badge sits cleanly outside the avatar rim
                            Box(
                                modifier = Modifier
                                    .clickable(role = Role.Button, onClick = launchAvatarPicker)
                                    .testTag("settings_pick_photo_button"),
                                contentAlignment = Alignment.BottomEnd
                            ) {
                                ProfileAvatar(
                                    name = prefState.userName.ifBlank { "Student" },
                                    avatarPath = prefState.avatarPath,
                                    size = 64.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = 3.dp, y = 3.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(primary)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = "Change photo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = prefState.userName.ifBlank { "Student" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = prefState.userRole.ifBlank { "Student" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                tint = primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2. Appearance Selector (System / Light / Dark — System default)
                item(key = "appearance", contentType = "section") {
                    SettingsSectionCard(title = "Appearance") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Color theme",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SettingsSegmentOuterShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = mode == currentThemeMode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(SettingsSegmentItemShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable(role = Role.RadioButton) {
                                                prefs.setThemeMode(mode.key)
                                            }
                                            .padding(vertical = 10.dp)
                                            .testTag("theme_mode_${mode.key}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Backup & Restore (positioned above Privacy & Security and Feedback & Support)
                item(key = "backup", contentType = "section") {
                    SettingsSectionCard(title = "Backup & Restore") {
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = "Export backup file",
                            subtitle = "Save decks, cards, colors, and reminders as JSON",
                            onClick = onExportClick,
                            testTag = "export_backup_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            title = "Import backup file",
                            subtitle = "Merge saved decks without duplicates",
                            onClick = onImportClick,
                            testTag = "import_backup_row"
                        )
                    }
                }

                // 4. Privacy & Security
                item(key = "security", contentType = "section") {
                    SettingsSectionCard(title = "Privacy & Security") {
                        SettingsActionRow(
                            icon = Icons.Rounded.Lock,
                            title = if (isPinSet) "App lock PIN (On)" else "Set app lock PIN",
                            subtitle = if (isPinSet) "Tap to change or disable" else "Lock your notes with a 4-digit PIN",
                            onClick = onOpenPinDialog,
                            testTag = "app_lock_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            icon = if (prefState.biometricType.equals("face", ignoreCase = true)) {
                                Icons.Rounded.Face
                            } else {
                                Icons.Rounded.Fingerprint
                            },
                            title = "Biometric unlock",
                            subtitle = when {
                                !isPinSet -> "Set a PIN first to enable"
                                !biometricSupported -> biometricMessage ?: "Not available on this device"
                                prefState.biometricEnabled && prefState.biometricType.equals("face", ignoreCase = true) ->
                                    "Unlocked with Face scan"
                                prefState.biometricEnabled && prefState.biometricType.equals("fingerprint", ignoreCase = true) ->
                                    "Unlocked with Fingerprint"
                                else -> "Choose fingerprint or face scan"
                            },
                            checked = isPinSet && prefState.biometricEnabled && biometricSupported,
                            enabled = isPinSet && biometricSupported,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    prefs.setBiometricConfig(false, "")
                                } else {
                                    showBiometricSetupDialog = true
                                }
                            },
                            testTag = "biometric_toggle"
                        )
                    }
                }

                // 5. Feedback & Support (email only shown inside dialog)
                item(key = "feedback", contentType = "section") {
                    SettingsSectionCard(title = "Feedback & Support") {
                        SettingsActionRow(
                            icon = Icons.Rounded.BugReport,
                            title = "Report a bug",
                            subtitle = "Tell us what went wrong",
                            onClick = onOpenBugDialog,
                            testTag = "report_bug_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Lightbulb,
                            title = "Request a feature",
                            subtitle = "Suggest an idea to make Mind Anchor better",
                            onClick = onOpenFeatureDialog,
                            testTag = "request_feature_row"
                        )
                    }
                }

                // 6. App (Updates, Release notes, About)
                item(key = "about", contentType = "section") {
                    SettingsSectionCard(title = "App") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mind Anchor v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Download and install newer releases in-app",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    checkingUpdate = true
                                    updateResult = null
                                    scope.launch {
                                        updateResult = UpdateChecker.checkLatestRelease(
                                            repo = BuildConfig.GITHUB_REPO,
                                            currentVersion = BuildConfig.VERSION_NAME
                                        )
                                        checkingUpdate = false
                                    }
                                },
                                enabled = !checkingUpdate,
                                shape = SettingsPillShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("check_updates_button")
                            ) {
                                if (checkingUpdate) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking...")
                                } else {
                                    Text("Check for updates")
                                }
                            }
                            updateResult?.let { res ->
                                when (res) {
                                    is UpdateCheckResult.UpToDate -> Text(
                                        "You're on the latest version.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = primary
                                    )
                                    is UpdateCheckResult.NotConfigured -> Text(
                                        res.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    is UpdateCheckResult.Error -> Text(
                                        res.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    is UpdateCheckResult.UpdateAvailable -> Button(
                                        onClick = {
                                            onBeforeExternalActivity()
                                            when (val result = UpdateChecker.downloadAndInstall(context, res.release)) {
                                                is InstallStartResult.Downloading -> {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            "Downloading ${res.release.versionTag}...",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                }
                                                is InstallStartResult.NeedsInstallPermission -> {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            "Allow 'Install unknown apps', then tap download again.",
                                                            duration = SnackbarDuration.Long
                                                        )
                                                    }
                                                }
                                                is InstallStartResult.Failed -> {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            result.message,
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        shape = SettingsPillShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("download_update_button")
                                    ) {
                                        Text("Download & install ${res.release.versionTag}")
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.NewReleases,
                            title = "Release notes",
                            subtitle = "See what's new from GitHub",
                            onClick = onReleaseNotesClick,
                            testTag = "release_notes_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            title = "About Mind Anchor",
                            subtitle = "Built for students & lifelong learners worldwide",
                            onClick = onOpenAboutDialog,
                            testTag = "about_row"
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        EditProfileDialog(
            initialName = prefState.userName,
            initialRole = prefState.userRole,
            onDismiss = { showProfileDialog = false },
            onSave = { name, role ->
                prefs.saveProfile(name, role)
                showProfileDialog = false
                scope.launch { snackbarHostState.showSnackbar("Profile saved.", duration = SnackbarDuration.Short) }
            }
        )
    }

    if (feedbackDialogType != null) {
        val type = feedbackDialogType!!
        FeedbackDialog(
            isBug = type == "bug",
            onDismiss = { feedbackDialogType = null },
            onSend = { message ->
                feedbackDialogType = null
                launchEmailFeedback(type, message)
            },
            onCopyEmail = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Support email", DEVELOPER_EMAIL))
                feedbackDialogType = null
                scope.launch { snackbarHostState.showSnackbar("Copied $DEVELOPER_EMAIL", duration = SnackbarDuration.Short) }
            }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = { showPinSetupDialog = false },
            onPinSaved = { newPin ->
                if (pinStore.setPin(newPin)) {
                    showPinSetupDialog = false
                    scope.launch { snackbarHostState.showSnackbar("App lock PIN enabled.", duration = SnackbarDuration.Short) }
                }
            }
        )
    }

    if (showDisablePinDialog) {
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text("Manage app lock") },
            text = { Text("Replace your 4-digit PIN or turn off app lock.") },
            confirmButton = {
                Button(
                    onClick = { showDisablePinDialog = false; showPinSetupDialog = true },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Change PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDisablePinDialog = false
                    pinStore.clearPin()
                    prefs.setBiometricConfig(false, "")
                    scope.launch { snackbarHostState.showSnackbar("App lock turned off.", duration = SnackbarDuration.Short) }
                }) {
                    Text("Turn off", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    if (showBiometricSetupDialog) {
        BiometricMethodDialog(
            onDismiss = { showBiometricSetupDialog = false },
            onSelectMethod = { chosenType ->
                showBiometricSetupDialog = false
                val hostActivity = activity
                if (hostActivity == null) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            "Biometric prompt is unavailable on this screen.",
                            duration = SnackbarDuration.Short
                        )
                    }
                    return@BiometricMethodDialog
                }
                val isFace = chosenType == "face"
                launchBiometricPrompt(
                    activity = hostActivity,
                    preferredType = chosenType,
                    title = if (isFace) "Set up Face scan" else "Set up Fingerprint",
                    subtitle = if (isFace) "Scan your face to enable unlock" else "Touch the sensor to enable unlock",
                    onSuccess = {
                        prefs.setBiometricConfig(true, chosenType)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isFace) "Face scan unlock enabled." else "Fingerprint unlock enabled.",
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onError = { msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                        }
                    }
                )
            }
        )
    }

    if (showChangelogDialog) {
        ReleaseNotesDialog(
            loading = loadingChangelog,
            result = changelogResult,
            onOpenLink = { url ->
                onBeforeExternalActivity()
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (_: Exception) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Could not open browser for that link.", duration = SnackbarDuration.Short)
                    }
                }
            },
            onRetry = ::openReleaseNotes,
            onDismiss = { showChangelogDialog = false }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Mind Anchor v${BuildConfig.VERSION_NAME}") },
            text = {
                Text(
                    "Created for school, college, university, and online course learners everywhere. Keep every book, chapter, formula, and concept anchored with calm spaced revision.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }, shape = RoundedCornerShape(999.dp)) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val locale = LocalLocale.current.platformLocale
        val upperTitle = remember(title, locale) { title.uppercase(locale) }
        Text(
            text = upperTitle,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsCardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BiometricMethodDialog(
    onDismiss: () -> Unit,
    onSelectMethod: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = SettingsDialogShape,
        title = {
            Text(
                text = "Choose biometric method",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick how you want to unlock Mind Anchor. You will verify once right away.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = SettingsChoiceShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SettingsChoiceShape)
                        .clickable(role = Role.Button) { onSelectMethod("fingerprint") }
                        .testTag("biometric_choice_fingerprint")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fingerprint",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use your device fingerprint sensor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = SettingsChoiceShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SettingsChoiceShape)
                        .clickable(role = Role.Button) { onSelectMethod("face") }
                        .testTag("biometric_choice_face")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Face,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Face scan",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use your device face unlock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialRole: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var nameError by remember { mutableStateOf(false) }
    var role by remember(initialRole) { mutableStateOf(initialRole) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = SettingsDialogShape,
        title = { Text("Edit profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("Username") },
                    placeholder = { Text("e.g., Rafi, Lucas, Kenji") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Username is required.", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    shape = SettingsFieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
                Text("Study focus", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudyRoles.forEach { item ->
                        val selected = item == role
                        Surface(
                            shape = SettingsPillShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) { role = item }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        nameError = true
                    } else {
                        onSave(trimmed, role)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("edit_profile_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReleaseNotesDialog(
    loading: Boolean,
    result: ChangelogResult?,
    onOpenLink: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            val heading = when (result) {
                is ChangelogResult.Loaded -> result.title
                else -> "Release notes"
            }
            Text(heading)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    loading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            "Loading release notes...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    result is ChangelogResult.Loaded -> {
                        Text(
                            text = result.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (result.sourceUrl.startsWith("https://")) {
                            TextButton(onClick = { onOpenLink(result.sourceUrl) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open on GitHub")
                            }
                        }
                    }
                    result is ChangelogResult.NotConfigured -> Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    result is ChangelogResult.Error -> Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(999.dp)) {
                Text("Close")
            }
        },
        dismissButton = if (result is ChangelogResult.Error) {
            {
                TextButton(onClick = onRetry) { Text("Retry") }
            }
        } else null
    )
}

@Composable
private fun FeedbackDialog(
    isBug: Boolean,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onCopyEmail: () -> Unit
) {
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = if (isBug) Icons.Rounded.BugReport else Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(if (isBug) "Report a bug" else "Request a feature") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBug) "Describe what happened so I can fix it. Sends to $DEVELOPER_EMAIL."
                    else "Share your idea for Mind Anchor. Sends to $DEVELOPER_EMAIL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = {
                        Text(
                            if (isBug) "What issue did you face while using the app? Tell us what happened..."
                            else "What feature would help you study better?"
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_message_input")
                )
                TextButton(onClick = onCopyEmail) {
                    Text("Copy $DEVELOPER_EMAIL")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(message) },
                enabled = message.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("feedback_send_button")
            ) { Text("Send email") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onPinSaved: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Set 4-digit PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= PinStore.PIN_LENGTH && it.all(Char::isDigit)) pin = it; error = null },
                    label = { Text("New 4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input")
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { if (it.length <= PinStore.PIN_LENGTH && it.all(Char::isDigit)) confirm = it; error = null },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_confirm_input")
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length != PinStore.PIN_LENGTH -> error = "Enter exactly 4 digits."
                        pin != confirm -> error = "PINs do not match."
                        else -> onPinSaved(pin)
                    }
                },
                enabled = pin.length == PinStore.PIN_LENGTH && confirm.length == PinStore.PIN_LENGTH,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("pin_setup_confirm_button")
            ) { Text("Save PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
