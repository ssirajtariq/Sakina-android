package com.sakina.app.ui

import android.annotation.SuppressLint
import android.app.Application
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sakina.app.data.AppDatabase
import com.sakina.app.data.Prayer
import com.sakina.app.data.PrayerRepository
import com.sakina.app.friend.FriendRepository
import com.sakina.app.friend.FriendState
import com.sakina.app.notifications.PrayerScheduler
import com.sakina.app.prayertimes.PrayerTime
import com.sakina.app.prayertimes.PrayerTimesCalculator
import com.sakina.app.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class DaySummary(val date: LocalDate, val count: Int, val completed: Set<Prayer>)

data class SakinaUiState(
    val today: LocalDate = LocalDate.now(),
    val todayLabel: String = "",
    val prayerTimes: List<PrayerTime> = emptyList(),
    val completedToday: Set<Prayer> = emptySet(),
    val history: List<DaySummary> = emptyList(),
    val streak: Int = 0,
    val displayName: String = "",
    val locationLabel: String = "Cairo, Egypt",
    val method: String = "EGYPTIAN",
    val notificationsEnabled: Boolean = true,
    val useCurrentLocation: Boolean = false,
    val friend: FriendState = FriendState(configured = false, loading = false),
    val friendActionMessage: String? = null
)

class SakinaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = PrayerRepository(AppDatabase.get(application).prayerDao())
    private val settings = SettingsStore(application)
    private val friendRepo = FriendRepository(application)
    private val app: Application = application

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val settingsFlow = MutableStateFlow(0)
    private val friendStateFlow = MutableStateFlow(FriendState(configured = friendRepo.isConfigured(), loading = friendRepo.isConfigured()))
    private val friendMessageFlow = MutableStateFlow<String?>(null)

    init {
        if (friendRepo.isConfigured()) {
            viewModelScope.launch {
                runCatching {
                    val uid = friendRepo.ensureSignedIn()
                    if (uid != null) {
                        friendRepo.observe(uid).collect { friendStateFlow.value = it }
                    } else {
                        friendStateFlow.value = FriendState(configured = true, loading = false, error = "Could not sign in.")
                    }
                }.onFailure {
                    friendStateFlow.value = FriendState(configured = true, loading = false, error = it.message)
                }
            }
        } else {
            friendStateFlow.value = FriendState(configured = false, loading = false, myName = settings.displayName)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SakinaUiState> = combine(todayFlow, settingsFlow) { today, _ -> today }
        .flatMapLatest { today ->
            val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
            combine(
                repo.observeForDate(todayStr),
                repo.observeHistory(14),
                friendStateFlow,
                friendMessageFlow
            ) { completedToday, historyMap, friend, friendMsg ->
                buildState(today, completedToday, historyMap, friend, friendMsg)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), buildState(LocalDate.now(), emptySet(), emptyMap(), friendStateFlow.value, null))

    private fun buildState(
        today: LocalDate,
        completedToday: Set<Prayer>,
        historyMap: Map<String, Set<Prayer>>,
        friend: FriendState,
        friendMsg: String?
    ): SakinaUiState {
        val times = PrayerTimesCalculator.calculate(
            date = today,
            latitude = settings.latitude,
            longitude = settings.longitude,
            methodName = settings.calculationMethod
        )
        val history = (0L until 14L).map { offset ->
            val date = today.minusDays(13L - offset)
            val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val set = historyMap[key] ?: emptySet()
            DaySummary(date = date, count = set.size, completed = set)
        }
        val streak = PrayerRepository.computeStreak(historyMap, today)
        val dayName = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val month = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val label = "$dayName, $month ${today.dayOfMonth}, ${today.year}"

        return SakinaUiState(
            today = today,
            todayLabel = label,
            prayerTimes = times,
            completedToday = completedToday,
            history = history,
            streak = streak,
            displayName = settings.displayName,
            locationLabel = settings.locationLabel,
            method = settings.calculationMethod,
            notificationsEnabled = settings.notificationsEnabled,
            useCurrentLocation = settings.useCurrentLocation,
            friend = friend,
            friendActionMessage = friendMsg
        )
    }

    fun refreshForToday() {
        val now = LocalDate.now()
        if (todayFlow.value != now) todayFlow.value = now
        else settingsFlow.value += 1 // nudge refresh
        publishTodayIfConnected()
    }

    fun togglePrayer(prayer: Prayer) {
        val date = todayFlow.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
        viewModelScope.launch {
            repo.toggle(date, prayer)
            // Re-schedule is harmless; keeps alarm aligned.
            PrayerScheduler.scheduleNext(app)
            publishTodayIfConnected()
        }
    }

    private fun publishTodayIfConnected() {
        if (!friendRepo.isConfigured()) return
        viewModelScope.launch {
            runCatching {
                val today = todayFlow.value.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val completed = repo.getForDateCompleted(today)
                friendRepo.publishToday(completed)
            }
        }
    }

    fun createFriendPair() {
        viewModelScope.launch {
            friendMessageFlow.value = null
            runCatching { friendRepo.createPair() }
                .onSuccess { code -> friendMessageFlow.value = "Your code: $code. Share it with your friend." }
                .onFailure { friendMessageFlow.value = it.message ?: "Could not create code." }
        }
    }

    fun joinFriendPair(code: String) {
        viewModelScope.launch {
            friendMessageFlow.value = null
            runCatching { friendRepo.joinPair(code) }
                .onSuccess { friendMessageFlow.value = "Connected! You'll see each other's progress." }
                .onFailure { friendMessageFlow.value = it.message ?: "Could not join with that code." }
        }
    }

    fun disconnectFriend() {
        viewModelScope.launch {
            friendMessageFlow.value = null
            runCatching { friendRepo.disconnect() }
                .onSuccess { friendMessageFlow.value = "Disconnected." }
                .onFailure { friendMessageFlow.value = it.message ?: "Could not disconnect." }
        }
    }

    fun clearFriendMessage() { friendMessageFlow.value = null }

    fun setDisplayName(name: String) {
        settings.displayName = name.trim()
        settingsFlow.value += 1
    }

    fun setMethod(method: String) {
        settings.calculationMethod = method
        settingsFlow.value += 1
        PrayerScheduler.scheduleNext(app)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settings.notificationsEnabled = enabled
        settingsFlow.value += 1
        PrayerScheduler.scheduleNext(app)
    }

    fun resetLocationToCairo() {
        settings.resetLocationToCairo()
        settingsFlow.value += 1
        PrayerScheduler.scheduleNext(app)
    }

    fun setUseCurrentLocation(use: Boolean) {
        settings.useCurrentLocation = use
        if (!use) {
            settings.resetLocationToCairo()
        }
        settingsFlow.value += 1
    }

    @SuppressLint("MissingPermission")
    fun onLocationPermissionGranted() {
        try {
            val lm = app.getSystemService(LocationManager::class.java)
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            if (loc != null) {
                settings.latitude = loc.latitude
                settings.longitude = loc.longitude
                settings.locationLabel = "Current location"
                settings.useCurrentLocation = true
                settingsFlow.value += 1
                PrayerScheduler.scheduleNext(app)
            } else {
                // No last known location; keep Cairo but mark preference.
                settings.useCurrentLocation = true
                settings.locationLabel = "Current location (unavailable)"
                settingsFlow.value += 1
            }
        } catch (_: Exception) {
            // leave settings unchanged
        }
    }

    fun sendTestNotification() {
        PrayerScheduler.showTestNotification(app)
    }
}
