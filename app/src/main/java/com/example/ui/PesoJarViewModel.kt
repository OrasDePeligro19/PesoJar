package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.DayCheckInEntity
import com.example.data.SavingsJarEntity
import com.example.data.SavingsRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesStore
import com.example.domain.CalendarDate
import com.example.domain.CalendarDayItem
import com.example.domain.ChallengeAnalytics
import com.example.domain.ChallengeCalculator
import com.example.domain.JarSummary
import com.example.domain.SaverRank
import com.example.domain.formatPeso
import com.example.notifications.ReminderScheduler
import com.example.share.ShareCardGenerator
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateCheckResult
import com.example.widget.PesoJarWidgetProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    CALENDAR("calendar"),
    INSIGHTS("insights"),
    JARS("jars"),
    SETTINGS("settings")
}

sealed class UiSnackbarEvent {
    data class DayRemoved(val checkIn: DayCheckInEntity, val dateLabel: String) : UiSnackbarEvent()
    data class Message(val text: String) : UiSnackbarEvent()
    data class RankUp(val newRank: SaverRank) : UiSnackbarEvent()
}

sealed interface PesoJarUiState {
    data object Loading : PesoJarUiState
    data class Ready(
        val today: CalendarDate,
        val activeJar: SavingsJarEntity,
        val activeCheckIns: List<DayCheckInEntity>,
        val jarSummaries: List<JarSummary>,
        val selectedMonth: Int,
        val monthDays: List<CalendarDayItem>,
        val monthTargetTotal: Double,
        val monthSavedTotal: Double,
        val analytics: ChallengeAnalytics,
        val savedDayNumbers: Set<Int>,
        val preferences: UserPreferences
    ) : PesoJarUiState
}

class PesoJarViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesStore = UserPreferencesStore(application)
    private val repository = SavingsRepository(
        AppDatabase.getInstance(application).savingsDao(),
        preferencesStore
    )

    private val todayFlow = MutableStateFlow(CalendarDate.today())
    private val selectedMonthFlow = MutableStateFlow(CalendarDate.today().month)

    private val _confettiBurstKey = MutableStateFlow(0)
    val confettiBurstKey: StateFlow<Int> = _confettiBurstKey

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate

    private val _events = MutableSharedFlow<UiSnackbarEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiSnackbarEvent> = _events.asSharedFlow()

    val themeMode: StateFlow<String> = combine(
        repository.preferences
    ) { arr -> arr[0].themeMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "LIGHT")

    private val dataFlow = combine(
        repository.allJars,
        repository.allCheckIns,
        repository.allFreezes,
        repository.preferences
    ) { jars, checkIns, freezes, prefs ->
        Triple(jars, checkIns to freezes, prefs)
    }

    val uiState: StateFlow<PesoJarUiState> = combine(
        dataFlow,
        selectedMonthFlow,
        todayFlow
    ) { (jars, checkInsAndFreezes, prefs), selectedMonth, today ->
        val (allCheckIns, allFreezes) = checkInsAndFreezes
        if (jars.isEmpty()) {
            return@combine PesoJarUiState.Loading
        }
        val activeJar = jars.firstOrNull { it.id == prefs.activeJarId } ?: jars.first()
        val checkInsByJar = allCheckIns.groupBy { it.jarId }
        val freezesByJar = allFreezes.groupBy { it.jarId }
        val activeCheckIns = checkInsByJar[activeJar.id].orEmpty()
        val activeFreezes = freezesByJar[activeJar.id].orEmpty()
        val activeMap = activeCheckIns.associateBy { it.dayOfYear }
        val activeFrozenDays = activeFreezes.map { it.dayOfYear }.filter { it !in activeMap.keys }.toSet()

        val month = selectedMonth.coerceIn(1, 12)
        val monthDays = ChallengeCalculator.buildMonthGrid(
            jar = activeJar,
            month = month,
            checkInsByDay = activeMap,
            frozenDays = activeFrozenDays,
            today = today
        )
        val monthTarget = monthDays.sumOf { it.targetAmount }
        val monthSaved = monthDays.sumOf { it.savedAmount ?: 0.0 }

        val summaries = jars.map { jar ->
            ChallengeCalculator.buildJarSummary(
                jar = jar,
                checkIns = checkInsByJar[jar.id].orEmpty(),
                freezes = freezesByJar[jar.id].orEmpty(),
                today = today
            )
        }
        val analytics = ChallengeCalculator.buildAnalytics(
            jar = activeJar,
            checkIns = activeCheckIns,
            freezes = activeFreezes,
            today = today
        )

        PesoJarUiState.Ready(
            today = today,
            activeJar = activeJar,
            activeCheckIns = activeCheckIns,
            jarSummaries = summaries,
            selectedMonth = month,
            monthDays = monthDays,
            monthTargetTotal = monthTarget,
            monthSavedTotal = monthSaved,
            analytics = analytics,
            savedDayNumbers = activeMap.keys,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PesoJarUiState.Loading
    )

    init {
        viewModelScope.launch {
            ReminderScheduler.ensureChannel(application)
            repository.ensureDefaultJarExists()
            PesoJarWidgetProvider.triggerRefresh(application)
        }
        checkForUpdates(manual = false)
    }

    private fun refreshWidget() {
        PesoJarWidgetProvider.triggerRefresh(getApplication())
    }

    private fun fireConfetti() {
        _confettiBurstKey.value = _confettiBurstKey.value + 1
    }

    private suspend fun checkRankUp(jar: SavingsJarEntity, oldCount: Int, newCount: Int) {
        val total = ChallengeCalculator.jarDurationDays(jar)
        val oldRank = SaverRank.forSavedDays(oldCount, total)
        val newRank = SaverRank.forSavedDays(newCount, total)
        if (newRank.ordinal > oldRank.ordinal) {
            _events.emit(UiSnackbarEvent.RankUp(newRank))
        }
    }

    fun selectMonth(month: Int) {
        selectedMonthFlow.value = month.coerceIn(1, 12)
    }

    fun shiftMonth(delta: Int) {
        val next = (selectedMonthFlow.value + delta).coerceIn(1, 12)
        selectedMonthFlow.value = next
    }

    fun jumpToToday() {
        val today = CalendarDate.today()
        todayFlow.value = today
        selectedMonthFlow.value = today.month
    }

    fun selectJar(jarId: Long) {
        viewModelScope.launch {
            repository.selectActiveJar(jarId)
            refreshWidget()
        }
    }

    fun toggleDay(jar: SavingsJarEntity, dayOfYear: Int, dateLabel: String) {
        viewModelScope.launch {
            val beforeCount = (uiState.value as? PesoJarUiState.Ready)?.savedDayNumbers?.size ?: 0
            val removed = repository.toggleDay(jar, dayOfYear)
            if (removed != null) {
                _events.emit(UiSnackbarEvent.DayRemoved(removed, dateLabel))
            } else {
                fireConfetti()
                val amount = ChallengeCalculator.targetAmountForJarDay(jar, dayOfYear)
                _events.emit(UiSnackbarEvent.Message("Saved ${formatPeso(amount)} for $dateLabel"))
                checkRankUp(jar, beforeCount, beforeCount + 1)
            }
            refreshWidget()
        }
    }

    fun saveCustomDay(jar: SavingsJarEntity, dayOfYear: Int, dateLabel: String, amount: Double, note: String) {
        viewModelScope.launch {
            val beforeSet = (uiState.value as? PesoJarUiState.Ready)?.savedDayNumbers.orEmpty()
            val wasAlreadySaved = dayOfYear in beforeSet
            repository.saveCustomCheckIn(jar, dayOfYear, amount, note)
            fireConfetti()
            _events.emit(UiSnackbarEvent.Message("Updated $dateLabel to ${formatPeso(amount)}"))
            if (!wasAlreadySaved) {
                checkRankUp(jar, beforeSet.size, beforeSet.size + 1)
            }
            refreshWidget()
        }
    }

    fun removeDay(jar: SavingsJarEntity, dayOfYear: Int, dateLabel: String) {
        viewModelScope.launch {
            val removed = repository.removeCheckIn(jar.id, dayOfYear)
            if (removed != null) {
                _events.emit(UiSnackbarEvent.DayRemoved(removed, dateLabel))
            }
            refreshWidget()
        }
    }

    fun undoRemove(checkIn: DayCheckInEntity) {
        viewModelScope.launch {
            repository.restoreCheckIn(checkIn)
            refreshWidget()
        }
    }

    fun catchUpDays(jar: SavingsJarEntity, dayNumbers: List<Int>, note: String = "Caught up") {
        if (dayNumbers.isEmpty()) return
        viewModelScope.launch {
            val beforeSet = (uiState.value as? PesoJarUiState.Ready)?.savedDayNumbers.orEmpty()
            val newlyAdded = dayNumbers.distinct().count { it !in beforeSet }
            val total = dayNumbers.sumOf { ChallengeCalculator.targetAmountForJarDay(jar, it) }
            repository.catchUpDays(jar, dayNumbers, note = note)
            fireConfetti()
            _events.emit(
                UiSnackbarEvent.Message(
                    "Saved ${dayNumbers.size} day${if (dayNumbers.size == 1) "" else "s"} · ${formatPeso(total)}"
                )
            )
            if (newlyAdded > 0) {
                checkRankUp(jar, beforeSet.size, beforeSet.size + newlyAdded)
            }
            refreshWidget()
        }
    }

    fun applyStreakFreeze(jarId: Long, dayOfYear: Int, dateLabel: String) {
        viewModelScope.launch {
            repository.applyStreakFreeze(jarId, dayOfYear)
            _events.emit(UiSnackbarEvent.Message("Streak frozen for $dateLabel"))
            refreshWidget()
        }
    }

    fun removeStreakFreeze(jarId: Long, dayOfYear: Int, dateLabel: String) {
        viewModelScope.launch {
            repository.removeStreakFreeze(jarId, dayOfYear)
            _events.emit(UiSnackbarEvent.Message("Freeze removed from $dateLabel"))
            refreshWidget()
        }
    }

    fun shareMilestoneCard(analytics: ChallengeAnalytics) {
        ShareCardGenerator.shareProgressCard(getApplication(), analytics)
    }

    fun createJar(
        name: String,
        year: Int,
        multiplier: Double,
        iconKey: String,
        colorKey: String,
        challengeMode: String,
        customTargetAmount: Double = 0.0,
        customDurationDays: Int = 0
    ) {
        viewModelScope.launch {
            repository.createJar(
                name = name,
                year = year,
                multiplier = multiplier,
                iconKey = iconKey,
                colorKey = colorKey,
                challengeMode = challengeMode,
                customTargetAmount = customTargetAmount,
                customDurationDays = customDurationDays,
                switchToNew = true
            )
            fireConfetti()
            _events.emit(UiSnackbarEvent.Message("Created jar \"$name\""))
            refreshWidget()
        }
    }

    fun updateJar(jar: SavingsJarEntity) {
        viewModelScope.launch {
            repository.updateJar(jar)
            _events.emit(UiSnackbarEvent.Message("Updated \"${jar.name}\""))
            refreshWidget()
        }
    }

    fun deleteJar(jar: SavingsJarEntity) {
        viewModelScope.launch {
            repository.deleteJar(jar.id)
            _events.emit(UiSnackbarEvent.Message("Deleted \"${jar.name}\""))
            refreshWidget()
        }
    }

    fun setReminderEnabled(enabled: Boolean, hour: Int, minute: Int) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
            if (enabled) {
                ReminderScheduler.scheduleDailyReminder(context, hour, minute)
                _events.emit(UiSnackbarEvent.Message("Daily reminder scheduled"))
            } else {
                ReminderScheduler.cancelDailyReminder(context)
                _events.emit(UiSnackbarEvent.Message("Daily reminder turned off"))
            }
        }
    }

    fun setWeeklyRecapEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            repository.setWeeklyRecapEnabled(enabled)
            if (enabled) {
                ReminderScheduler.scheduleWeeklyRecap(context)
                _events.emit(UiSnackbarEvent.Message("Sunday weekly recap scheduled (7:00 PM)"))
            } else {
                ReminderScheduler.cancelWeeklyRecap(context)
                _events.emit(UiSnackbarEvent.Message("Weekly recap turned off"))
            }
        }
    }

    fun sendWeeklyRecapPreview() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            ReminderScheduler.postWeeklyRecapNotification(context, forceTest = true)
            _events.emit(UiSnackbarEvent.Message("Weekly recap preview sent"))
        }
    }

    fun setReminderTime(hour: Int, minute: Int, currentlyEnabled: Boolean) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            repository.setReminderTime(hour, minute)
            if (currentlyEnabled) {
                ReminderScheduler.scheduleDailyReminder(context, hour, minute)
            }
            val amPm = if (hour >= 12) "PM" else "AM"
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val displayMin = minute.toString().padStart(2, '0')
            _events.emit(UiSnackbarEvent.Message("Reminder set for $displayHour:$displayMin $amPm"))
        }
    }

    fun setReminderMode(mode: String) {
        viewModelScope.launch {
            repository.setReminderMode(mode)
        }
    }

    fun sendTestNotification() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            ReminderScheduler.postSmartNotification(context, forceTest = true)
            _events.emit(UiSnackbarEvent.Message("Test notification sent"))
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            when (
                val result = AppUpdateChecker.checkForUpdate(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME
                )
            ) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableUpdate.value = result.info
                }
                UpdateCheckResult.UpToDate -> {
                    if (manual) {
                        _events.emit(
                            UiSnackbarEvent.Message("You're on the latest version (v${BuildConfig.VERSION_NAME})")
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (manual) {
                        _events.emit(
                            UiSnackbarEvent.Message("Couldn't check for updates right now")
                        )
                    }
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun openUpdateDownload(info: AppUpdateInfo) {
        val opened = AppUpdateChecker.openDownloadUrl(getApplication(), info.downloadUrl)
        _availableUpdate.value = null
        if (!opened) {
            viewModelScope.launch {
                _events.emit(UiSnackbarEvent.Message("Couldn't open update download link"))
            }
        }
    }

    fun dismissUpdatePopup() {
        _availableUpdate.value = null
    }
}
