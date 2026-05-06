package com.example.thunder


import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp


@Composable
fun UnfinishedScreen(viewModel: TaskViewModel) {
    val unfinishedTasks by viewModel.unfinishedTasks.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Missed Tasks", style = MaterialTheme.typography.headlineMedium)

        if (unfinishedTasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No missed tasks. You're on fire!", color = Color.Gray)
            }
        } else {
            LazyColumn {
                items(unfinishedTasks) { task ->
                    UnfinishedTaskItem(
                        task = task,
                        onDelete = { viewModel.deleteTask(task) },
                        onReinstate = { viewModel.reinstateTask(task) }
                    )
                }
            }
        }
    }
}

@Composable
fun UnfinishedTaskItem(task: Task, onDelete: () -> Unit, onReinstate: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleLarge)
                Text("Genre: ${task.genre}", style = MaterialTheme.typography.bodySmall)
            }

            // Action 1: Reinstate (Move back to Today)
            IconButton(onClick = onReinstate) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reinstate Task",
                    tint = Color(0xFF39FF14) // Neon Green
                )
            }

            // Action 2: Delete permanently
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Task",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}