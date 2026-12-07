package com.skillpulse.app.ui.screens.studyplan

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skillpulse.app.data.model.Skill
import com.skillpulse.app.data.model.StudyItemType
import com.skillpulse.app.data.model.StudySession
import com.skillpulse.app.notification.NotificationHelper
import com.skillpulse.app.ui.components.EmptyStateView
import com.skillpulse.app.ui.components.ModalSheetHeader
import com.skillpulse.app.ui.components.SkillBadgeIcon
import com.skillpulse.app.ui.components.SkillPulseElevatedCard
import com.skillpulse.app.ui.components.SkillPulseOutlinedButton
import com.skillpulse.app.ui.components.SkillPulsePrimaryButton
import com.skillpulse.app.ui.components.SkillPulseSearchBar
import com.skillpulse.app.ui.components.SkillPulseTimelineItem
import com.skillpulse.app.ui.components.SkillPulseTokens
import com.skillpulse.app.ui.components.SkillPulseTopBar
import com.skillpulse.app.ui.theme.BottomSheetScrim
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StudyPlanScreen(
    viewModel: StudyPlanViewModel,
    onBack: () -> Unit,
    onOpenLesson: (skillId: String, lessonId: String) -> Unit,
    onOpenExercise: (skillId: String, exerciseId: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    var showAddSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySession?>(null) }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult (
        ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SkillPulseTopBar(
            title = "Study Plan",
            onBackClick = onBack,
            trailingAction = {
                IconButton(onClick = { showAddSheet = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add study session")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = SkillPulseTokens.PageInset,
                vertical = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(SkillPulseTokens.GridGap)
        ) {
            if (state.infoMessage != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(SkillPulseTokens.FieldRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.clearMessage() }
                    ) {
                        Text(
                            text = state.infoMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = viewModel::previousMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = state.currentMonth.format(monthFormatter),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.width(12.dp))
                    IconButton(onClick = viewModel::nextMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            if (state.sessionsByDate.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No study sessions in ${state.currentMonth.format(monthFormatter)}",
                        description = "Add a study session to reserve time for a lesson or scenario exercise.",
                        actionLabel = "Add Study Session",
                        onActionClick = { showAddSheet = true }
                    )
                }
            } else {
                val entries = state.sessionsByDate.entries.toList()
                items(entries, key = { it.key.toString() }) { (date, daySessions) ->
                    val today = LocalDate.now()
                    val dayTitle = when (date) {
                        today -> "Today, ${date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))}"
                        today.plusDays(1) -> "Tomorrow, ${date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))}"
                        else -> date.format(dayHeaderFormatter)
                    }

                    SkillPulseElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = dayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))

                            daySessions.forEachIndexed { idx, session ->
                                SkillPulseTimelineItem(
                                    timeText = session.time.format(timeFormatter),
                                    skillTitle = session.skillTitle,
                                    itemTitle = session.itemTitle,
                                    durationMinutes = session.durationMinutes,
                                    isActive = idx == 0,
                                    isLast = idx == daySessions.lastIndex,
                                    onClick = { editingSession = session }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddStudySessionSheet(
            skills = state.allSkills,
            itemsProvider = viewModel::selectableItemsForSkill,
            onSave = { skill, item, date, time ->
                viewModel.addSession(skill, item, date, time)
                ensureNotificationPermission()
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false }
        )
    }

    val currentEdit = editingSession
    if (currentEdit != null) {
        EditStudySessionSheet(
            session = currentEdit,
            skills = state.allSkills,
            itemsProvider = viewModel::selectableItemsForSkill,
            onStartNow = {
                editingSession = null
                if (currentEdit.itemType == StudyItemType.Lesson) {
                    onOpenLesson(currentEdit.skillId, currentEdit.itemId)
                } else {
                    onOpenExercise(currentEdit.skillId, currentEdit.itemId)
                }
            },
            onUpdate = { skill, item, date, time ->
                viewModel.updateSession(currentEdit.id, skill, item, date, time)
                editingSession = null
            },
            onDelete = {
                viewModel.deleteSession(currentEdit.id)
                editingSession = null
            },
            onDismiss = { editingSession = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStudySessionSheet(
    skills: List<Skill>,
    itemsProvider: (Skill) -> List<StudySelectableItem>,
    onSave: (Skill, StudySelectableItem, LocalDate, LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableIntStateOf(1) }
    var skillFilter by remember { mutableStateOf("") }
    var selectedSkill by remember { mutableStateOf<Skill?>(null) }
    var selectedItem by remember { mutableStateOf<StudySelectableItem?>(null) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedTime by remember { mutableStateOf(LocalTime.of(16, 0)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = SkillPulseTokens.SheetTopRadius,
            topEnd = SkillPulseTokens.SheetTopRadius
        ),
        scrimColor = BottomSheetScrim,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SkillPulseTokens.PageInset)
                .padding(bottom = 26.dp)
        ) {
            ModalSheetHeader(title = "Add Study Session", onDismiss = onDismiss)

            when (step) {
                1 -> {
                    Text("Select Skill", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    SkillPulseSearchBar(
                        query = skillFilter,
                        onQueryChange = { skillFilter = it },
                        placeholder = "Search skill..."
                    )
                    Spacer(Modifier.height(12.dp))
                    val filteredSkills = skills.filter {
                        skillFilter.isBlank() || it.title.contains(skillFilter.trim(), ignoreCase = true)
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredSkills, key = { it.id }) { skill ->
                            Card(
                                shape = RoundedCornerShape(SkillPulseTokens.CardRadius),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSkill = skill
                                        val items = itemsProvider(skill)
                                        selectedItem = items.firstOrNull { it.isNextRecommended } ?: items.firstOrNull()
                                        step = 2
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SkillBadgeIcon(badgeText = skill.badgeCode, size = 38.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = skill.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val skill = selectedSkill ?: return@Column
                    Text("Select Lesson or Exercise", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(SkillPulseTokens.CardRadius),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { step = 1 }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SkillBadgeIcon(badgeText = skill.badgeCode, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skill.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                                Text("Tap to change skill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val items = itemsProvider(skill)
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(SkillPulseTokens.FieldRadius),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedItem = item
                                        step = 3
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (item.isNextRecommended) "(Next Lesson) ${item.title}" else item.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (item.isNextRecommended) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${item.durationMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val skill = selectedSkill ?: return@Column
                    val item = selectedItem ?: return@Column
                    Text("Change Lesson/Exercise", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))

                    Card(
                        shape = RoundedCornerShape(SkillPulseTokens.CardRadius),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { step = 2 }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SkillBadgeIcon(badgeText = skill.badgeCode, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(skill.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                                Text(item.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    DateTimeSelectorRow(
                        label = "Date",
                        valueText = selectedDate.format(dateFormatter),
                        icon = Icons.Filled.CalendarToday,
                        onClick = { showDatePicker = true }
                    )
                    Spacer(Modifier.height(10.dp))
                    DateTimeSelectorRow(
                        label = "Time (24-hour)",
                        valueText = selectedTime.format(timeFormatter),
                        icon = Icons.Filled.Schedule,
                        onClick = { showTimePicker = true }
                    )
                    Spacer(Modifier.height(18.dp))
                    SkillPulsePrimaryButton(
                        text = "Place Schedule",
                        onClick = { onSave(skill, item, selectedDate, selectedTime) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        StudyDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = {
                selectedDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        StudyTimePickerDialog(
            initialTime = selectedTime,
            onTimeSelected = {
                selectedTime = it
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStudySessionSheet(
    session: StudySession,
    skills: List<Skill>,
    itemsProvider: (Skill) -> List<StudySelectableItem>,
    onStartNow: () -> Unit,
    onUpdate: (Skill, StudySelectableItem, LocalDate, LocalTime) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val skill = skills.firstOrNull { it.id == session.skillId } ?: skills.firstOrNull()
    val selectable = skill?.let(itemsProvider).orEmpty()
    var selectedItem by remember(session.id) {
        mutableStateOf(
            selectable.firstOrNull { it.id == session.itemId } ?: selectable.firstOrNull()
        )
    }
    var selectedDate by remember(session.id) { mutableStateOf(session.date) }
    var selectedTime by remember(session.id) { mutableStateOf(session.time) }
    var showItemChooser by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = SkillPulseTokens.SheetTopRadius,
            topEnd = SkillPulseTokens.SheetTopRadius
        ),
        scrimColor = BottomSheetScrim,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SkillPulseTokens.PageInset)
                .padding(bottom = 26.dp)
        ) {
            ModalSheetHeader(title = "Edit Study Session", onDismiss = onDismiss)

            if (skill != null && selectedItem != null) {
                Text("Change Lesson/Exercise", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(SkillPulseTokens.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showItemChooser = !showItemChooser }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkillBadgeIcon(badgeText = skill.badgeCode, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skill.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                            Text(selectedItem!!.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f))
                        }
                        Text("Change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                if (showItemChooser) {
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 170.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(selectable, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(SkillPulseTokens.FieldRadius),
                                color = if (item.id == selectedItem?.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedItem = item
                                        showItemChooser = false
                                    }
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                DateTimeSelectorRow(
                    label = "Date",
                    valueText = selectedDate.format(dateFormatter),
                    icon = Icons.Filled.CalendarToday,
                    onClick = { showDatePicker = true }
                )
                Spacer(Modifier.height(10.dp))
                DateTimeSelectorRow(
                    label = "Time (24-hour)",
                    valueText = selectedTime.format(timeFormatter),
                    icon = Icons.Filled.Schedule,
                    onClick = { showTimePicker = true }
                )
                Spacer(Modifier.height(18.dp))

                SkillPulsePrimaryButton(
                    text = "Update Schedule",
                    onClick = { onUpdate(skill, selectedItem!!, selectedDate, selectedTime) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SkillPulseOutlinedButton(
                        text = "Start Now",
                        onClick = onStartNow,
                        modifier = Modifier.weight(1f)
                    )
                    SkillPulseOutlinedButton(
                        text = "Delete Schedule",
                        onClick = { showDeleteConfirm = true },
                        borderColor = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        StudyDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = {
                selectedDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        StudyTimePickerDialog(
            initialTime = selectedTime,
            onTimeSelected = {
                selectedTime = it
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this study session?") },
            text = { Text("You can schedule another time later from Study Plan.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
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

@Composable
private fun DateTimeSelectorRow(
    label: String,
    valueText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Card(
            shape = RoundedCornerShape(SkillPulseTokens.FieldRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SkillPulseTokens.MinTouchTarget)
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Pick $label")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = datePickerState.selectedDateMillis ?: initialMillis
                val chosen = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                onDateSelected(chosen)
            }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyTimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Time") },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(onClick = {
                onTimeSelected(LocalTime.of(timePickerState.hour, timePickerState.minute))
            }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
