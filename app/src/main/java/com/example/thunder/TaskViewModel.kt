package com.example.thunder


import androidx.lifecycle.ViewModel
import java.util.*
import java.text.SimpleDateFormat
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.map

class TaskViewModel(private val dao: TaskDao) : ViewModel() {

    // These are "Live" streams of data.
    // If you add a task to the database, these lists will update the screen automatically.
    val todayTasks: StateFlow<List<Task>> = dao.getTodayTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val finishedTasks: StateFlow<List<Task>> = dao.getFinishedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unfinishedTasks: StateFlow<List<Task>> = dao.getUnfinishedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // Add these to TaskViewModel.kt
    val physiqueCount: StateFlow<Int> = dao.getFinishedTasks()
        .map { list -> list.count { it.genre == "Physique" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val spiritualityCount: StateFlow<Int> = dao.getFinishedTasks()
        .map { list -> list.count { it.genre == "Spirituality" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val intelligenceCount: StateFlow<Int> = dao.getFinishedTasks()
        .map { list -> list.count { it.genre == "Intelligence" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        refreshExpiredTasks()
    }

    private fun refreshExpiredTasks() {
        viewModelScope.launch {
            // Calculate the timestamp for 12:00 AM today
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfToday = calendar.timeInMillis

            dao.markOldTasksAsExpired(startOfToday)
        }
    }


    // Function to add a new task
    fun addTask(title: String, genre: String, plannedTime: String) {
        viewModelScope.launch {
            val newTask = Task(
                title = title,
                genre = genre,
                plannedTime = plannedTime
            )
            dao.insertTask(newTask)
        }
    }

    // Function to mark a task as finished
    fun completeTask(task: Task) {
        viewModelScope.launch {
            dao.updateTask(task.copy(isCompleted = true))
        }
    }

    // Add this inside the TaskViewModel class
    fun undoCompleteTask(task: Task) {
        viewModelScope.launch {
            dao.updateTask(task.copy(isCompleted = false))
        }
    }


    fun getWeekRangeString(): String {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val start = calendar.time

        calendar.add(Calendar.DAY_OF_WEEK, 6)
        val end = calendar.time

        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return "${sdf.format(start)} - ${sdf.format(end)}"
    }

    // A helper to get the raw millisecond timestamps for the query
    fun getWeekTimestamps(): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        val start = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_WEEK, 7) // Move to next Monday midnight
        val end = calendar.timeInMillis

        return Pair(start, end)
    }

    // Add this inside the TaskViewModel class
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            dao.deleteTask(task)
        }
    }

    fun resetStats() {
        viewModelScope.launch {
            dao.clearFinishedTasks()
        }
    }


    // Add this inside TaskViewModel.kt
    fun reinstateTask(task: Task) {
        viewModelScope.launch {
            // We reset isExpired to 0, isCompleted to 0,
            // AND we give it a brand new timestamp for "Right Now"
            val reinstatedTask = task.copy(
                isExpired = false,
                isCompleted = false,
                createdTimestamp = System.currentTimeMillis() // This is the magic line
            )
            dao.updateTask(reinstatedTask)
        }
    }


}




class TaskViewModelFactory(private val dao: TaskDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(dao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}