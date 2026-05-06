package com.example.thunder

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue


@Composable
fun TodayScreen(viewModel: TaskViewModel) {
    val tasks by viewModel.todayTasks.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    // We use a Box so the Floating Action Button can "float" over the list
    Box(modifier = Modifier.fillMaxSize()) {

        // 1. The main content (List)
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                "Today",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(tasks) { task ->
                    TaskItem(
                        task = task,
                        onComplete = { viewModel.completeTask(task) },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }


                item {
                    // This spacer acts as your "buffer scroll space."
                    // We set the height to 100.dp to ensure it's taller than the FAB.
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp) // Adjust this height as needed
                    )
                }
            }
        }

        // 2. The Floating Action Button (Manual placement)
        FloatingActionButton(
            onClick = { showDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd) // Puts it in the bottom-right
                .padding(24.dp), // Adds a nice gap from the edges
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Task")
        }

        // 3. The Dialog
        if (showDialog) {
            AddTaskDialog(
                onDismiss = { showDialog = false },
                onConfirm = { title, genre, time ->
                    viewModel.addTask(title, genre, time)
                    showDialog = false
                }
            )
        }
    }
}




@Composable
fun TaskItem(task: Task, onComplete: () -> Unit, onDelete: () -> Unit) {


    Card(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleLarge)

                // ONLY show this if the user actually typed a time
                if (task.plannedTime.isNotBlank()) {
                    Text(
                        text = "Time: ${task.plannedTime} | Genre: ${task.genre}",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    // Just show the genre if time is missing
                    Text(
                        text = "Genre: ${task.genre}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // The Delete Button
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Task",
                    tint = MaterialTheme.colorScheme.error
                )
            }

            // The Completion Checkbox
            Checkbox(checked = false, onCheckedChange = { onComplete() })
        }
    }
}


@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onConfirm: (String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    val genres = listOf("Physique", "Spirituality", "Intelligence")
    var selectedGenre by remember { mutableStateOf(genres[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Task") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") })
                Spacer(modifier = Modifier.height(8.dp))
                TextField(value = time, onValueChange = { time = it }, label = { Text("Planned Time (ex: 2:00 PM)") })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Select Genre:")
                genres.forEach { genre ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = (genre == selectedGenre), onClick = { selectedGenre = genre })
                        Text(genre)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, selectedGenre, time) }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }

    )
}




