package com.example.thunder

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

class HabitViewModel(
    private val dao: HabitDao,
    private val snapshotDao: PeriodSnapshotDao,
    private val categoryDao: CategoryDao
) : ViewModel() {

    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val today: LocalDate get() = LocalDate.now()
    private val monthPrefix: String get() = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))
    private val thisMonday: LocalDate get() = today.with(DayOfWeek.MONDAY)
    private val lastMonday: LocalDate get() = thisMonday.minusWeeks(1)
    private val lastSunday: LocalDate get() = thisMonday.minusDays(1)

    val currentWeekKey: String
        get() {
            val w = today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString().padStart(2, '0')
            return "${today.year}-W$w"
        }

    fun weekDisplayLabel(): String {
        val fmt = DateTimeFormatter.ofPattern("d MMM")
        return "${thisMonday.format(fmt)} – ${thisMonday.plusDays(6).format(fmt)}"
    }

    // ── Categories ────────────────────────────────────────────────────────────

    val categories: StateFlow<List<Category>> = categoryDao.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCategory(name: String, colorHex: String) {
        viewModelScope.launch {
            categoryDao.insertCategory(Category(name = name.trim(), colorHex = colorHex))
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { categoryDao.deleteCategory(category) }
    }

    /** Returns the Compose Color for a category name, or Gray if not found. */
    fun categoryColorByName(name: String, cats: List<Category>): Color =
        cats.find { it.name == name }?.let { parseHexColor(it.colorHex) } ?: Color.Gray

    fun colorForCategory(name: String, cats: List<Category>): Color = categoryColorByName(name, cats)

    // ── Habits ────────────────────────────────────────────────────────────────

    val activeHabits: StateFlow<List<Habit>> = dao.getActiveHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logsThisMonth: StateFlow<List<HabitLog>> = dao.getLogsForMonth(monthPrefix)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val recentLogs: StateFlow<List<HabitLog>> =
        dao.getCheckedLogsSince(today.minusDays(90).format(dateFmt))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── XP maps (category name → xp) ─────────────────────────────────────────

    val allTimeXpMap: StateFlow<Map<String, Int>> = dao.getXpGroupedByCategory()
        .map { list -> list.associate { it.category to it.totalXp } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val thisWeekXpMap: StateFlow<Map<String, Int>> =
        dao.getXpGroupedByCategoryBetween(
            thisMonday.format(dateFmt), today.format(dateFmt)
        ).map { list -> list.associate { it.category to it.totalXp } }
         .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val lastWeekXpMap: StateFlow<Map<String, Int>> =
        dao.getXpGroupedByCategoryBetween(
            lastMonday.format(dateFmt), lastSunday.format(dateFmt)
        ).map { list -> list.associate { it.category to it.totalXp } }
         .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ── Streaks ───────────────────────────────────────────────────────────────

    val streakMap: StateFlow<Map<Int, Int>> =
        combine(activeHabits, recentLogs) { habits, logs ->
            val byHabit = logs.groupBy { it.habitId }
                              .mapValues { (_, v) -> v.map { it.dateStamp }.toHashSet() }
            habits.associate { h -> h.id to streak(byHabit[h.id] ?: emptySet()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ── Completion rates ──────────────────────────────────────────────────────

    val weekCompletionRates: StateFlow<Map<String, Float>> =
        combine(activeHabits, categories, logsThisMonth) { habits, cats, logs ->
            val daysElapsed = maxOf(1, today.dayOfWeek.value)
            val wStart = thisMonday.format(dateFmt)
            val wEnd   = today.format(dateFmt)
            cats.associate { cat ->
                val inCat    = habits.filter { it.category == cat.name }
                if (inCat.isEmpty()) return@associate cat.name to 0f
                val possible = inCat.size * daysElapsed
                val actual   = logs.count { log ->
                    log.isChecked &&
                    log.dateStamp >= wStart &&
                    log.dateStamp <= wEnd &&
                    inCat.any { it.id == log.habitId }
                }
                cat.name to (actual.toFloat() / possible)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ── Monthly stats ────────────────────────────────────────────────────────

    val dailyCheckCounts: StateFlow<Map<Int, Int>> = logsThisMonth.map { logs ->
        logs.filter { it.isChecked }
            .groupBy { LocalDate.parse(it.dateStamp, dateFmt).dayOfMonth }
            .mapValues { it.value.size }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val monthlyHabitCounts: StateFlow<Map<Int, Int>> = logsThisMonth.map { logs ->
        logs.filter { it.isChecked }
            .groupBy { it.habitId }
            .mapValues { it.value.size }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val monthlyXpMap: StateFlow<Map<String, Int>> = combine(logsThisMonth, activeHabits) { logs, habits ->
        val habitToCat = habits.associate { it.id to it.category }
        logs.filter { it.isChecked }
            .groupBy { habitToCat[it.habitId] ?: "Unknown" }
            .mapValues { it.value.sumOf { log -> log.xpEarned } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val monthCompletionRate: StateFlow<Float> = combine(activeHabits, logsThisMonth) { habits, logs ->
        if (habits.isEmpty()) return@combine 0f
        val daysElapsed = today.dayOfMonth
        val possible = habits.size * daysElapsed
        val actual = logs.count { it.isChecked }
        actual.toFloat() / possible.coerceAtLeast(1)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    val longestStreakMap: StateFlow<Map<Int, Int>> = combine(activeHabits, recentLogs) { habits, logs ->
        val byHabit = logs.groupBy { it.habitId }
                          .mapValues { (_, v) -> v.map { it.dateStamp }.toHashSet() }
        habits.associate { h -> h.id to longestStreak(byHabit[h.id] ?: emptySet()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun daysInCurrentMonth(): Int = today.lengthOfMonth()
    fun currentMonthLabel(): String = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " ${today.year}"

    fun monthRank(rate: Float): Pair<String, String> = when {
        rate >= 0.90f -> "👑" to "Legend"
        rate >= 0.75f -> "💎" to "Master"
        rate >= 0.60f -> "🔥" to "Expert"
        rate >= 0.45f -> "🌟" to "Adept"
        else          -> "🌱" to "Novice"
    }

    // ── Snapshots ─────────────────────────────────────────────────────────────

    val weekSnapshots: StateFlow<List<PeriodSnapshot>> = snapshotDao.getSnapshotsByType("week")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveWeekSnapshot() {
        viewModelScope.launch {
            val xp = thisWeekXpMap.value
            snapshotDao.insertSnapshot(
                PeriodSnapshot(
                    type           = "week",
                    periodKey      = currentWeekKey,
                    physiqueXp     = xp["Physique"] ?: 0,
                    intelligenceXp = xp["Intelligence"] ?: 0,
                    spiritualityXp = xp["Spirituality"] ?: 0
                )
            )
        }
    }

    // ── Habit CRUD ────────────────────────────────────────────────────────────

    fun addHabit(title: String, category: String, xpWeight: Int) {
        viewModelScope.launch {
            dao.insertHabit(Habit(title = title.trim(), category = category, xpWeight = xpWeight))
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch { dao.updateHabit(habit) }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch { dao.deleteHabit(habit) }
    }

    fun toggleDay(habit: Habit, date: LocalDate) {
        viewModelScope.launch {
            val stamp    = date.format(dateFmt)
            val existing = dao.getLog(habit.id, stamp)
            if (existing == null || !existing.isChecked) {
                dao.upsertLog(
                    HabitLog(
                        id        = existing?.id ?: 0,
                        habitId   = habit.id,
                        dateStamp = stamp,
                        isChecked = true,
                        xpEarned  = habit.xpWeight
                    )
                )
            } else {
                dao.upsertLog(existing.copy(isChecked = false, xpEarned = 0))
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    fun buildLogMap(logs: List<HabitLog>): Map<String, HabitLog> =
        logs.associateBy { "${it.habitId}|${it.dateStamp}" }

    fun xpDeltaPercent(thisWeek: Int, lastWeek: Int): Int {
        if (lastWeek == 0) return if (thisWeek > 0) 100 else 0
        return (((thisWeek - lastWeek).toFloat() / lastWeek) * 100).toInt()
    }

    private fun streak(checked: Set<String>): Int {
        var count  = 0
        var cursor = today
        if (!checked.contains(cursor.format(dateFmt))) cursor = cursor.minusDays(1)
        while (checked.contains(cursor.format(dateFmt))) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    private fun longestStreak(checked: Set<String>): Int {
        if (checked.isEmpty()) return 0
        val sortedDates = checked.map { LocalDate.parse(it, dateFmt) }.sorted()
        var maxS = 0
        var currentS = 0
        var lastDate: LocalDate? = null
        for (date in sortedDates) {
            if (lastDate != null && date == lastDate.plusDays(1)) {
                currentS++
            } else {
                currentS = 1
            }
            lastDate = date
            if (currentS > maxS) maxS = currentS
        }
        return maxS
    }
}

class HabitViewModelFactory(
    private val dao: HabitDao,
    private val snapshotDao: PeriodSnapshotDao,
    private val categoryDao: CategoryDao
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitViewModel::class.java))
            return HabitViewModel(dao, snapshotDao, categoryDao) as T
        throw IllegalArgumentException("Unknown ViewModel")
    }
}
