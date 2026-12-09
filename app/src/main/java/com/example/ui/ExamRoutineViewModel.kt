package com.example.ui

import android.app.Application
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ExamRoutineApp
import com.example.data.local.ExamEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.RoutineAttachmentEntity
import com.example.data.parser.ParsedExamDraft
import com.example.data.parser.RoutineImageOcrExtractor
import com.example.data.parser.RoutineParser
import com.example.data.preferences.AlarmSettings
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DateTimeFormatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    ROUTINE,
    UPLOAD,
    SETTINGS
}

enum class ExamFilter {
    UPCOMING,
    ALL,
    COMPLETED
}

data class ExamRoutineUiState(
    val exams: List<ExamEntity> = emptyList(),
    val attachments: List<RoutineAttachmentEntity> = emptyList(),
    val notifications: List<NotificationLogEntity> = emptyList(),
    val alarmSettings: AlarmSettings = AlarmSettings(),
    val selectedTab: AppTab = AppTab.ROUTINE,
    val selectedFilter: ExamFilter = ExamFilter.UPCOMING,
    val parsedDrafts: List<ParsedExamDraft> = emptyList(),
    val showImportPreview: Boolean = false,
    val pasteInputText: String = "",
    val editingExam: ExamEntity? = null,
    val showExamEditor: Boolean = false,
    val referencePhotoPath: String? = null,
    val showInboxSheet: Boolean = false,
    val activePopupNotification: NotificationLogEntity? = null,
    val isScanningPhoto: Boolean = false,
    val lastScannedRawText: String = ""
) {
    val upcomingExams: List<ExamEntity>
        get() = exams.filter { !it.isCompleted }

    val completedExams: List<ExamEntity>
        get() = exams.filter { it.isCompleted }

    val unreadNotifications: List<NotificationLogEntity>
        get() = notifications.filter { !it.isRead }

    val unreadCount: Int
        get() = unreadNotifications.size

    val nextUpcomingExam: ExamEntity?
        get() {
            val now = System.currentTimeMillis()
            return upcomingExams.firstOrNull { it.examStartMillis() >= now }
                ?: upcomingExams.firstOrNull()
        }

    val filteredExams: List<ExamEntity>
        get() = when (selectedFilter) {
            ExamFilter.UPCOMING -> upcomingExams
            ExamFilter.ALL -> exams
            ExamFilter.COMPLETED -> completedExams
        }
}

private data class LocalUiOverrides(
    val selectedTab: AppTab = AppTab.ROUTINE,
    val selectedFilter: ExamFilter = ExamFilter.UPCOMING,
    val parsedDrafts: List<ParsedExamDraft> = emptyList(),
    val showImportPreview: Boolean = false,
    val pasteInputText: String = "",
    val editingExam: ExamEntity? = null,
    val showExamEditor: Boolean = false,
    val referencePhotoPath: String? = null,
    val showInboxSheet: Boolean = false,
    val activePopupNotification: NotificationLogEntity? = null,
    val isScanningPhoto: Boolean = false,
    val lastScannedRawText: String = ""
)

class ExamRoutineViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ExamRoutineApp
    private val repository = app.repository
    private val alarmPreferences = app.alarmPreferences
    private val alarmScheduler = app.alarmScheduler

    private val localState = MutableStateFlow(LocalUiOverrides())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<ExamRoutineUiState> = combine(
        repository.examsFlow,
        repository.attachmentsFlow,
        repository.notificationsFlow,
        alarmPreferences.settingsFlow,
        localState
    ) { exams, attachments, notifications, settings, local ->
        ExamRoutineUiState(
            exams = exams,
            attachments = attachments,
            notifications = notifications,
            alarmSettings = settings,
            selectedTab = local.selectedTab,
            selectedFilter = local.selectedFilter,
            parsedDrafts = local.parsedDrafts,
            showImportPreview = local.showImportPreview,
            pasteInputText = local.pasteInputText,
            editingExam = local.editingExam,
            showExamEditor = local.showExamEditor,
            referencePhotoPath = local.referencePhotoPath,
            showInboxSheet = local.showInboxSheet,
            activePopupNotification = local.activePopupNotification,
            isScanningPhoto = local.isScanningPhoto,
            lastScannedRawText = local.lastScannedRawText
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExamRoutineUiState()
    )

    private fun currentStrings(): AppStrings =
        AppStrings.forLanguage(uiState.value.alarmSettings.language)

    fun selectTab(tab: AppTab) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun selectFilter(filter: ExamFilter) {
        localState.update { it.copy(selectedFilter = filter) }
    }

    fun openAddExam(referencePhotoPath: String? = null) {
        localState.update {
            it.copy(
                editingExam = null,
                showExamEditor = true,
                referencePhotoPath = referencePhotoPath
            )
        }
    }

    fun openEditExam(exam: ExamEntity) {
        localState.update {
            it.copy(
                editingExam = exam,
                showExamEditor = true,
                referencePhotoPath = null
            )
        }
    }

    fun closeExamEditor() {
        localState.update {
            it.copy(
                editingExam = null,
                showExamEditor = false,
                referencePhotoPath = null
            )
        }
    }

    fun saveExam(exam: ExamEntity) {
        viewModelScope.launch {
            val isNew = exam.id == 0L
            repository.saveExam(exam)
            closeExamEditor()
            val s = currentStrings()
            _messages.tryEmit(if (isNew) s.msgExamAdded(exam.subjectName) else s.msgExamUpdated(exam.subjectName))
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            repository.deleteExam(exam.id)
            _messages.tryEmit(currentStrings().msgExamDeleted(exam.subjectName))
        }
    }

    fun toggleCompleted(exam: ExamEntity) {
        viewModelScope.launch {
            repository.toggleCompleted(exam)
        }
    }

    fun toggleNightReminder(exam: ExamEntity) {
        viewModelScope.launch {
            repository.toggleNightReminder(exam)
            _messages.tryEmit(currentStrings().msgNightToggled(!exam.nightReminderEnabled))
        }
    }

    fun toggleMorningAlarm(exam: ExamEntity) {
        viewModelScope.launch {
            repository.toggleMorningAlarm(exam)
            _messages.tryEmit(currentStrings().msgMorningToggled(!exam.morningAlarmEnabled))
        }
    }

    fun updatePasteText(text: String) {
        localState.update { it.copy(pasteInputText = text) }
    }

    fun loadSampleRoutine() {
        localState.update { it.copy(pasteInputText = RoutineParser.sampleRoutineText()) }
    }

    fun parsePastedRoutine() {
        val raw = localState.value.pasteInputText
        val s = currentStrings()
        if (raw.isBlank()) {
            _messages.tryEmit(s.msgPasteEmpty)
            return
        }
        val drafts = RoutineParser.parseText(raw)
        if (drafts.isEmpty()) {
            _messages.tryEmit(s.msgNoDatesFound)
            return
        }
        localState.update {
            it.copy(parsedDrafts = drafts, showImportPreview = true)
        }
    }

    fun importRoutineDocument(uri: Uri) {
        viewModelScope.launch {
            val s = currentStrings()
            val content = repository.readTextFromDocumentUri(uri)
            if (content.isNullOrBlank()) {
                _messages.tryEmit(s.msgFileReadError)
                return@launch
            }
            val drafts = RoutineParser.parseText(content)
            if (drafts.isEmpty()) {
                _messages.tryEmit(s.msgFileNoDates)
                return@launch
            }
            localState.update {
                it.copy(parsedDrafts = drafts, showImportPreview = true)
            }
        }
    }

    fun toggleDraftSelection(draftId: Int) {
        localState.update { state ->
            state.copy(
                parsedDrafts = state.parsedDrafts.map { draft ->
                    if (draft.id == draftId) draft.copy(selected = !draft.selected) else draft
                }
            )
        }
    }

    fun dismissImportPreview() {
        localState.update {
            it.copy(showImportPreview = false, parsedDrafts = emptyList(), lastScannedRawText = "")
        }
    }

    fun editLastScannedText() {
        localState.update { state ->
            state.copy(
                showImportPreview = false,
                parsedDrafts = emptyList(),
                pasteInputText = state.lastScannedRawText.ifBlank { state.pasteInputText },
                lastScannedRawText = ""
            )
        }
    }

    fun updateDraftSubject(draftId: Int, newSubject: String) {
        localState.update { state ->
            state.copy(
                parsedDrafts = state.parsedDrafts.map { draft ->
                    if (draft.id == draftId) draft.copy(subjectName = newSubject) else draft
                }
            )
        }
    }

    fun scanRoutinePhotoUri(uri: Uri) {
        viewModelScope.launch {
            localState.update { it.copy(isScanningPhoto = true) }
            try {
                // Save photo offline into the vault too so student always has it handy
                val lang = uiState.value.alarmSettings.language
                val count = DateTimeFormatters.formatNumber(uiState.value.attachments.size + 1, lang)
                val title = if (lang == AppLanguage.EN) "Exam Routine #$count" else "পরীক্ষার রুটিন #$count"
                repository.saveRoutinePhotoFromUri(uri, title)

                val result = RoutineImageOcrExtractor.scanFromUri(app, uri)
                handleOcrResult(result.reconstructedText, result.drafts)
            } catch (_: Exception) {
                _messages.tryEmit(currentStrings().msgOcrNoText)
            } finally {
                localState.update { it.copy(isScanningPhoto = false) }
            }
        }
    }

    fun scanSavedPhotoFile(filePath: String) {
        viewModelScope.launch {
            localState.update { it.copy(isScanningPhoto = true) }
            try {
                val result = RoutineImageOcrExtractor.scanFromFile(app, filePath)
                handleOcrResult(result.reconstructedText, result.drafts)
            } catch (_: Exception) {
                _messages.tryEmit(currentStrings().msgOcrNoText)
            } finally {
                localState.update { it.copy(isScanningPhoto = false) }
            }
        }
    }

    private fun handleOcrResult(rawText: String, drafts: List<ParsedExamDraft>) {
        val lang = uiState.value.alarmSettings.language
        val s = AppStrings.forLanguage(lang)
        when {
            drafts.isNotEmpty() -> {
                localState.update {
                    it.copy(
                        parsedDrafts = drafts,
                        showImportPreview = true,
                        lastScannedRawText = rawText
                    )
                }
                val n = DateTimeFormatters.formatNumber(drafts.size, lang)
                _messages.tryEmit(s.msgOcrSuccess(n))
            }
            rawText.isNotBlank() -> {
                localState.update { it.copy(pasteInputText = rawText) }
                _messages.tryEmit(s.msgOcrRawFallback)
            }
            else -> {
                _messages.tryEmit(s.msgOcrNoText)
            }
        }
    }

    fun confirmImportSelected() {
        viewModelScope.launch {
            val selectedDrafts = localState.value.parsedDrafts.filter { it.selected }
            if (selectedDrafts.isEmpty()) {
                dismissImportPreview()
                return@launch
            }
            val defaults = alarmPreferences.getSettingsOnce()
            val entities = selectedDrafts.map { draft ->
                ExamEntity(
                    subjectName = draft.subjectName,
                    courseCode = draft.courseCode,
                    year = draft.year,
                    month = draft.month,
                    dayOfMonth = draft.dayOfMonth,
                    examHour = draft.examHour,
                    examMinute = draft.examMinute,
                    roomOrCenter = draft.roomOrCenter,
                    nightReminderEnabled = true,
                    nightReminderHour = defaults.defaultNightHour,
                    nightReminderMinute = defaults.defaultNightMinute,
                    morningAlarmEnabled = true,
                    morningAlarmHour = defaults.defaultMorningHour,
                    morningAlarmMinute = defaults.defaultMorningMinute
                )
            }
            val addedCount = repository.saveBatchExams(entities)
            localState.update {
                it.copy(
                    showImportPreview = false,
                    parsedDrafts = emptyList(),
                    pasteInputText = "",
                    selectedTab = AppTab.ROUTINE,
                    selectedFilter = ExamFilter.UPCOMING
                )
            }
            val s = AppStrings.forLanguage(defaults.language)
            val countStr = DateTimeFormatters.formatNumber(addedCount, defaults.language)
            _messages.tryEmit(s.msgBatchImported(countStr))
        }
    }

    fun saveRoutinePhoto(uri: Uri) {
        viewModelScope.launch {
            val lang = uiState.value.alarmSettings.language
            val s = AppStrings.forLanguage(lang)
            val count = DateTimeFormatters.formatNumber(uiState.value.attachments.size + 1, lang)
            val title = if (lang == AppLanguage.EN) "Exam Routine #$count" else "পরীক্ষার রুটিন #$count"
            val saved = repository.saveRoutinePhotoFromUri(uri, title)
            _messages.tryEmit(if (saved != null) s.msgPhotoSaved else s.msgPhotoSaveError)
        }
    }

    fun deleteAttachment(attachment: RoutineAttachmentEntity) {
        viewModelScope.launch {
            repository.deleteAttachment(attachment)
            _messages.tryEmit(currentStrings().msgPhotoDeleted)
        }
    }

    // Language & Settings
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            alarmPreferences.setLanguage(language)
        }
    }

    fun updateDefaultNightTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            alarmPreferences.updateDefaultNightTime(hour, minute)
            val lang = uiState.value.alarmSettings.language
            val formatted = DateTimeFormatters.formatTime(hour, minute, lang)
            _messages.tryEmit(AppStrings.forLanguage(lang).msgDefaultNightUpdated(formatted))
        }
    }

    fun updateDefaultMorningTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            alarmPreferences.updateDefaultMorningTime(hour, minute)
            val lang = uiState.value.alarmSettings.language
            val formatted = DateTimeFormatters.formatTime(hour, minute, lang)
            _messages.tryEmit(AppStrings.forLanguage(lang).msgDefaultMorningUpdated(formatted))
        }
    }

    fun applyDefaultsToAllUpcoming() {
        viewModelScope.launch {
            val prefs = alarmPreferences.getSettingsOnce()
            val s = AppStrings.forLanguage(prefs.language)
            val updatedCount = repository.applyDefaultTimesToAllUpcoming(
                nightHour = prefs.defaultNightHour,
                nightMinute = prefs.defaultNightMinute,
                morningHour = prefs.defaultMorningHour,
                morningMinute = prefs.defaultMorningMinute
            )
            if (updatedCount > 0) {
                val n = DateTimeFormatters.formatNumber(updatedCount, prefs.language)
                _messages.tryEmit(s.msgAppliedToUpcoming(n))
            } else {
                _messages.tryEmit(s.msgNoUpcomingToUpdate)
            }
        }
    }

    fun setAlarmSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { alarmPreferences.setAlarmSoundEnabled(enabled) }
    }

    fun setAlarmVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { alarmPreferences.setAlarmVibrationEnabled(enabled) }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { alarmPreferences.setSnoozeMinutes(minutes) }
    }

    fun selectSystemRingtone(uri: Uri?) {
        viewModelScope.launch {
            val s = currentStrings()
            if (uri == null) {
                alarmPreferences.resetAlarmSoundToDefault()
                _messages.tryEmit(s.msgAlarmToneReset)
                return@launch
            }
            val title = try {
                RingtoneManager.getRingtone(app, uri)?.getTitle(app)
            } catch (_: Exception) {
                null
            } ?: s.defaultAlarmToneName
            alarmPreferences.updateAlarmSound(uri.toString(), title)
            _messages.tryEmit(s.msgAlarmToneUpdated(title))
        }
    }

    fun importCustomAlarmAudio(uri: Uri) {
        viewModelScope.launch {
            val s = currentStrings()
            val copied = repository.copyCustomAlarmAudio(uri)
            if (copied != null) {
                alarmPreferences.updateAlarmSound(copied.first, copied.second)
                _messages.tryEmit(s.msgAlarmToneUpdated(copied.second))
            } else {
                _messages.tryEmit(s.msgAlarmToneError)
            }
        }
    }

    fun resetAlarmSoundToDefault() {
        viewModelScope.launch {
            alarmPreferences.resetAlarmSoundToDefault()
            _messages.tryEmit(currentStrings().msgAlarmToneReset)
        }
    }

    // Notifications Inbox & Full Pop-up
    fun openInbox() {
        localState.update { it.copy(showInboxSheet = true) }
    }

    fun closeInbox() {
        localState.update { it.copy(showInboxSheet = false) }
    }

    fun openNotificationPopup(log: NotificationLogEntity, markRead: Boolean = true) {
        localState.update { it.copy(activePopupNotification = log) }
        if (markRead && !log.isRead) {
            viewModelScope.launch {
                repository.markNotificationRead(log.id)
            }
        }
    }

    fun openNotificationPopupById(logId: Long) {
        if (logId <= 0L) return
        viewModelScope.launch {
            val log = repository.getNotificationById(logId) ?: return@launch
            localState.update { it.copy(activePopupNotification = log) }
            if (!log.isRead) {
                repository.markNotificationRead(log.id)
            }
        }
    }

    fun dismissNotificationPopup() {
        localState.update { it.copy(activePopupNotification = null) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
            _messages.tryEmit(currentStrings().msgAllMarkedRead)
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
        }
    }

    fun testNightNotification() {
        viewModelScope.launch {
            val lang = alarmPreferences.getSettingsOnce().language
            val s = AppStrings.forLanguage(lang)
            val subject = if (lang == AppLanguage.EN) "Physics 1st Paper (Test)" else "পদার্থবিজ্ঞান ১ম পত্র (টেস্ট)"
            val timeText = DateTimeFormatters.formatTime(10, 0, lang)
            val room = if (lang == AppLanguage.EN) "Building 2, Room 304" else "ভবন-২, রুম ৩০৪"
            val title = s.notifNightTitle(subject)
            val body = s.notifNightBody(timeText, " • $room")

            val log = NotificationLogEntity(
                examId = -1L,
                type = NotificationLogEntity.TYPE_NIGHT_REMINDER,
                title = title,
                body = body,
                subjectName = subject,
                examTimeText = timeText,
                roomText = room,
                isRead = false
            )
            val insertedId = repository.insertNotificationLog(log)
            alarmScheduler.triggerTestNightNotification(lang, insertedId)

            // Show full pop-up immediately while keeping it unread in inbox so user sees the unread badge too
            localState.update {
                it.copy(activePopupNotification = log.copy(id = insertedId))
            }
            _messages.tryEmit(s.msgTestNightSent)
        }
    }

    fun testMorningAlarm() {
        viewModelScope.launch {
            val lang = alarmPreferences.getSettingsOnce().language
            val s = AppStrings.forLanguage(lang)
            val subject = if (lang == AppLanguage.EN) "Physics 1st Paper (Test Alarm)" else "পদার্থবিজ্ঞান ১ম পত্র (টেস্ট অ্যালার্ম)"
            val timeText = DateTimeFormatters.formatTime(10, 0, lang)
            val room = if (lang == AppLanguage.EN) "Building 2, Room 304" else "ভবন-২, রুম ৩০৪"

            repository.insertNotificationLog(
                NotificationLogEntity(
                    examId = -1L,
                    type = NotificationLogEntity.TYPE_MORNING_ALARM,
                    title = s.alarmMorningTitle(subject),
                    body = s.alarmMorningSubtitle(timeText, " • $room"),
                    subjectName = subject,
                    examTimeText = timeText,
                    roomText = room,
                    isRead = false
                )
            )
            alarmScheduler.triggerTestMorningAlarm(lang)
        }
    }
}
