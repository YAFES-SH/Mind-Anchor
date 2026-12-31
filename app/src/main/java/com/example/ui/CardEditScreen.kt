package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.notifications.ReminderScheduler
import com.example.ui.components.ColorSwatchPicker
import com.example.ui.components.ReminderDatePickerDialog
import com.example.ui.components.ReminderRepeatToggle
import com.example.ui.components.ReminderTimePickerDialog
import com.example.ui.components.findFragmentActivity
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveCardPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditScreen(
    viewModel: CardEditViewModel,
    isExistingCard: Boolean,
    onBeforeExternalActivity: () -> Unit = {},
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val front = viewModel.front
    val back = viewModel.back
    val chapter = viewModel.chapter
    val colorKey by viewModel.colorKey.collectAsStateWithLifecycle()
    val reminderEnabled by viewModel.reminderEnabled.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val reminderMinute by viewModel.reminderMinute.collectAsStateWithLifecycle()
    val reminderRepeatDaily by viewModel.reminderRepeatDaily.collectAsStateWithLifecycle()
    val reminderDateMillis by viewModel.reminderDateMillis.collectAsStateWithLifecycle()

    val isDark = LocalIsDarkTheme.current
    val palette = remember(colorKey) { resolveCardPalette(colorKey) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var reminderWarning by remember { mutableStateOf<String?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val activity = remember(context) { context.findFragmentActivity() }
    var showOpenNotifSettings by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            showOpenNotifSettings = false
            viewModel.updateReminder(enabled = true)
        } else {
            permissionNotice = "Allow notifications in Settings so alerts can ring on time."
            showOpenNotifSettings = true
            // Still keep reminder saved so user can pick their time immediately
            viewModel.updateReminder(enabled = true)
        }
    }

    fun toggleCardReminder(enable: Boolean) {
        if (!enable) {
            permissionNotice = null
            showOpenNotifSettings = false
            viewModel.updateReminder(enabled = false)
            return
        }
        // Always turn the toggle ON immediately so user can configure time smoothly
        viewModel.updateReminder(enabled = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            onBeforeExternalActivity()
            val launchedViaCompose = runCatching {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.isSuccess
            if (!launchedViaCompose) {
                val mainAct = activity as? MainActivity
                val launchedDirect = mainAct?.requestNotificationPermissionDirect { granted ->
                    if (granted) {
                        permissionNotice = null
                        showOpenNotifSettings = false
                    } else {
                        permissionNotice = "Allow notifications in Settings so alerts can ring on time."
                        showOpenNotifSettings = true
                    }
                } == true
                if (!launchedDirect) {
                    permissionNotice = "Reminder saved. Turn on notifications for Mind Anchor in Android Settings."
                    showOpenNotifSettings = true
                }
            }
        } else {
            permissionNotice = null
            showOpenNotifSettings = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isExistingCard) "Edit card" else "New card",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.testTag("card_edit_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (isExistingCard) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("card_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete card",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live flat diagonal-gradient card preview (crisp contrast in both Light & Dark)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = palette.solidFill(isDark),
                    border = BorderStroke(1.dp, palette.cardBorder(isDark))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(brush = palette.cardBrush(isDark))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (chapter.isNotBlank()) chapter.trim().uppercase() else palette.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.onCardAccent(isDark)
                            )
                            if (reminderEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.frostedPillBg(isDark),
                                    border = BorderStroke(1.dp, palette.frostedPillBorder(isDark))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Alarm,
                                            contentDescription = null,
                                            tint = palette.onCardTitle(isDark),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = ReminderScheduler.formatReminderSummary(
                                                reminderHour,
                                                reminderMinute,
                                                reminderDateMillis,
                                                reminderRepeatDaily
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.onCardTitle(isDark)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = front.ifBlank { "Your question preview appears here" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (front.isBlank()) palette.onCardSubtitle(isDark).copy(alpha = 0.72f)
                            else palette.onCardTitle(isDark)
                        )
                        if (back.isNotBlank()) {
                            Text(
                                text = back,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onCardSubtitle(isDark)
                            )
                        }
                    }
                }

                // Color tint picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Card color shade",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ColorSwatchPicker(
                        selectedKey = colorKey,
                        onSelect = viewModel::updateColorKey
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CHAPTER (NAME OR NUMBER)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent(isDark)
                        )
                        OutlinedTextField(
                            value = chapter,
                            onValueChange = viewModel::updateChapter,
                            placeholder = { Text("e.g., Chapter 1 or Cell Division") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_chapter_input")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "FRONT (QUESTION)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent(isDark)
                        )
                        OutlinedTextField(
                            value = front,
                            onValueChange = viewModel::updateFront,
                            placeholder = { Text("What do you want to recall?") },
                            minLines = 3,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_front_input")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "BACK (ANSWER)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = back,
                            onValueChange = viewModel::updateBack,
                            placeholder = { Text("Write a clear, short answer") },
                            minLines = 3,
                            maxLines = 10,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_back_input")
                        )
                    }
                }

                // Per-card local reminder section
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Switch) { toggleCardReminder(!reminderEnabled) }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = if (reminderEnabled) palette.accent(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Card reminder",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (reminderEnabled) {
                                        ReminderScheduler.formatReminderSummary(
                                            reminderHour,
                                            reminderMinute,
                                            reminderDateMillis,
                                            reminderRepeatDaily
                                        )
                                    } else {
                                        "Optional alert to revise this card"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = ::toggleCardReminder,
                                modifier = Modifier.testTag("card_reminder_toggle")
                            )
                        }

                        if (reminderEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ReminderRepeatToggle(
                                repeatDaily = reminderRepeatDaily,
                                onSelect = { daily ->
                                    reminderWarning = null
                                    viewModel.updateReminder(enabled = true, repeatDaily = daily)
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { showDatePicker = true }
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .testTag("card_reminder_date_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = palette.accent(isDark),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (reminderRepeatDaily) "Start date" else "Reminder date",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = ReminderScheduler.formatDateShort(reminderDateMillis),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent(isDark)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { showTimePicker = true }
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .testTag("card_reminder_time_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = palette.accent(isDark),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Reminder time",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = ReminderScheduler.formatTime(reminderHour, reminderMinute),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent(isDark)
                                )
                            }
                            if (reminderWarning != null) {
                                Text(
                                    text = reminderWarning.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (permissionNotice != null) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = permissionNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                if (showOpenNotifSettings && activity is MainActivity) {
                                    TextButton(
                                        onClick = { activity.openAppNotificationSettings() }
                                    ) {
                                        Text(
                                            "Open notification settings",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (reminderEnabled && !reminderRepeatDaily) {
                            val trigger = ReminderScheduler.computeNextTriggerMillis(
                                hour = reminderHour,
                                minute = reminderMinute,
                                dateMillis = reminderDateMillis,
                                repeatDaily = false
                            )
                            if (trigger <= 0L) {
                                reminderWarning = "Pick a future date or time for a one-time reminder."
                                return@Button
                            }
                        }
                        reminderWarning = null
                        viewModel.save(context, onDone)
                    },
                    enabled = front.isNotBlank() && back.isNotBlank(),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("card_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isExistingCard) "Save changes" else "Save card")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        ReminderDatePickerDialog(
            initialLocalDateMillis = reminderDateMillis,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                reminderWarning = null
                viewModel.updateReminder(enabled = true, dateMillis = picked)
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                reminderWarning = null
                viewModel.updateReminder(enabled = true, hour = hour, minute = minute)
                showTimePicker = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete card?") },
            text = { Text("This flashcard and its review schedule will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.delete(context, onDone)
                    },
                    modifier = Modifier.testTag("confirm_delete_card_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
