package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ExamEntity
import com.example.data.preferences.AlarmSettings
import com.example.util.DateTimeFormatters
import com.example.util.LocalAppStrings
import java.io.File
import java.util.Calendar
import java.util.TimeZone

private enum class ActiveTimePickerTarget {
    NONE, EXAM_START, NIGHT_REMINDER, MORNING_ALARM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamEditorSheet(
    editingExam: ExamEntity?,
    defaultSettings: AlarmSettings,
    referencePhotoPath: String?,
    onDismiss: () -> Unit,
    onSave: (ExamEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tomorrow = remember { DateTimeFormatters.tomorrowTriple() }

    var subjectName by remember(editingExam) { mutableStateOf(editingExam?.subjectName ?: "") }
    var courseCode by remember(editingExam) { mutableStateOf(editingExam?.courseCode ?: "") }
    var roomOrCenter by remember(editingExam) { mutableStateOf(editingExam?.roomOrCenter ?: "") }
    var notes by remember(editingExam) { mutableStateOf(editingExam?.notes ?: "") }

    var year by remember(editingExam) { mutableIntStateOf(editingExam?.year ?: tomorrow.first) }
    var month by remember(editingExam) { mutableIntStateOf(editingExam?.month ?: tomorrow.second) }
    var day by remember(editingExam) { mutableIntStateOf(editingExam?.dayOfMonth ?: tomorrow.third) }

    var examHour by remember(editingExam) { mutableIntStateOf(editingExam?.examHour ?: 10) }
    var examMinute by remember(editingExam) { mutableIntStateOf(editingExam?.examMinute ?: 0) }

    var nightEnabled by remember(editingExam) { mutableStateOf(editingExam?.nightReminderEnabled ?: true) }
    var nightHour by remember(editingExam) {
        mutableIntStateOf(editingExam?.nightReminderHour ?: defaultSettings.defaultNightHour)
    }
    var nightMinute by remember(editingExam) {
        mutableIntStateOf(editingExam?.nightReminderMinute ?: defaultSettings.defaultNightMinute)
    }

    var morningEnabled by remember(editingExam) { mutableStateOf(editingExam?.morningAlarmEnabled ?: true) }
    var morningHour by remember(editingExam) {
        mutableIntStateOf(editingExam?.morningAlarmHour ?: defaultSettings.defaultMorningHour)
    }
    var morningMinute by remember(editingExam) {
        mutableIntStateOf(editingExam?.morningAlarmMinute ?: defaultSettings.defaultMorningMinute)
    }

    var showSubjectError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf(ActiveTimePickerTarget.NONE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingExam == null) strings.addExamTitle else strings.editExamTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.cancel
                    )
                }
            }

            if (!referencePhotoPath.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = File(referencePhotoPath),
                        contentDescription = strings.uploadPhotoTitle,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            OutlinedTextField(
                value = subjectName,
                onValueChange = {
                    subjectName = it
                    if (showSubjectError && it.isNotBlank()) showSubjectError = false
                },
                label = { Text(strings.fieldSubject) },
                placeholder = { Text(strings.fieldSubjectHint) },
                isError = showSubjectError,
                supportingText = if (showSubjectError) {
                    { Text(strings.errorSubjectRequired) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_subject_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text(strings.fieldCourseCode) },
                    placeholder = { Text(strings.fieldCourseCodeHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = roomOrCenter,
                    onValueChange = { roomOrCenter = it },
                    label = { Text(strings.fieldRoom) },
                    placeholder = { Text(strings.fieldRoomHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PickerFieldCard(
                    label = strings.fieldExamDate,
                    value = DateTimeFormatters.formatDate(year, month, day, strings.language),
                    icon = Icons.Filled.CalendarMonth,
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("exam_date_picker_button")
                )
                PickerFieldCard(
                    label = strings.fieldExamTime,
                    value = DateTimeFormatters.formatTime(examHour, examMinute, strings.language),
                    icon = Icons.Filled.Schedule,
                    onClick = { timePickerTarget = ActiveTimePickerTarget.EXAM_START },
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("exam_time_picker_button")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.fieldNotes) },
                placeholder = { Text(strings.fieldNotesHint) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = strings.sectionAlerts,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            AlertToggleRow(
                icon = Icons.Filled.Bedtime,
                iconTint = MaterialTheme.colorScheme.tertiary,
                title = strings.toggleNightNotif,
                timeText = DateTimeFormatters.formatTime(nightHour, nightMinute, strings.language),
                checked = nightEnabled,
                onCheckedChange = { nightEnabled = it },
                onTimeClick = { timePickerTarget = ActiveTimePickerTarget.NIGHT_REMINDER }
            )

            AlertToggleRow(
                icon = Icons.Filled.Alarm,
                iconTint = MaterialTheme.colorScheme.secondary,
                title = strings.toggleMorningAlarm,
                timeText = DateTimeFormatters.formatTime(morningHour, morningMinute, strings.language),
                checked = morningEnabled,
                onCheckedChange = { morningEnabled = it },
                onTimeClick = { timePickerTarget = ActiveTimePickerTarget.MORNING_ALARM }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val trimmedSubject = subjectName.trim()
                    if (trimmedSubject.isEmpty()) {
                        showSubjectError = true
                        return@Button
                    }
                    val entity = ExamEntity(
                        id = editingExam?.id ?: 0L,
                        subjectName = trimmedSubject,
                        courseCode = courseCode.trim(),
                        year = year,
                        month = month,
                        dayOfMonth = day,
                        examHour = examHour,
                        examMinute = examMinute,
                        roomOrCenter = roomOrCenter.trim(),
                        notes = notes.trim(),
                        nightReminderEnabled = nightEnabled,
                        nightReminderHour = nightHour,
                        nightReminderMinute = nightMinute,
                        morningAlarmEnabled = morningEnabled,
                        morningAlarmHour = morningHour,
                        morningAlarmMinute = morningMinute,
                        isCompleted = editingExam?.isCompleted ?: false,
                        createdAt = editingExam?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_exam_button")
            ) {
                Text(
                    text = strings.save,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(year, month, day) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, month - 1, day, 12, 0, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            year = utcCal.get(Calendar.YEAR)
                            month = utcCal.get(Calendar.MONTH) + 1
                            day = utcCal.get(Calendar.DAY_OF_MONTH)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (timePickerTarget != ActiveTimePickerTarget.NONE) {
        val (initHour, initMinute, titleText) = when (timePickerTarget) {
            ActiveTimePickerTarget.EXAM_START -> Triple(examHour, examMinute, strings.fieldExamTime)
            ActiveTimePickerTarget.NIGHT_REMINDER -> Triple(nightHour, nightMinute, strings.toggleNightNotif)
            ActiveTimePickerTarget.MORNING_ALARM -> Triple(morningHour, morningMinute, strings.toggleMorningAlarm)
            ActiveTimePickerTarget.NONE -> Triple(10, 0, "")
        }

        SimpleTimePickerDialog(
            title = titleText,
            initialHour = initHour,
            initialMinute = initMinute,
            onDismiss = { timePickerTarget = ActiveTimePickerTarget.NONE },
            onConfirm = { h, m ->
                when (timePickerTarget) {
                    ActiveTimePickerTarget.EXAM_START -> {
                        examHour = h
                        examMinute = m
                    }
                    ActiveTimePickerTarget.NIGHT_REMINDER -> {
                        nightHour = h
                        nightMinute = m
                    }
                    ActiveTimePickerTarget.MORNING_ALARM -> {
                        morningHour = h
                        morningMinute = m
                    }
                    ActiveTimePickerTarget.NONE -> Unit
                }
                timePickerTarget = ActiveTimePickerTarget.NONE
            }
        )
    }
}

@Composable
private fun PickerFieldCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AlertToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    timeText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = checked, onClick = onTimeClick)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (checked) strings.tapTimeHint(timeText) else strings.disabledLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) iconTint else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
