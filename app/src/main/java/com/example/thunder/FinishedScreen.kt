package com.example.thunder

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun FinishedScreen(viewModel: TaskViewModel) {
    // We collect the 'finishedTasks' stream from our ViewModel
    val tasks by viewModel.finishedTasks.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Completed Tasks",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        if (tasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No tasks finished yet. Get to work!", color = Color.Gray)
            }
        } else {
            LazyColumn {
                items(tasks) { task ->
                    FinishedTaskItem(task, onUndo = { viewModel.undoCompleteTask(task) })
                }
            }
        }
    }
}

@Composable
fun FinishedTaskItem(task: Task, onUndo: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F0F0)) // Light gray background
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50)) // Green check

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleLarge, color = Color.Gray)
                Text("Genre: ${task.genre}", color = Color.Gray)
            }

            // Text button to undo if clicked by mistake
            TextButton(onClick = onUndo) {
                Text("Undo")
            }
        }
    }
}