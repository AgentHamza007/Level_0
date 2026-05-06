package com.example.thunder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ManageHabitsScreen(viewModel: HabitViewModel) {
    val habits     by viewModel.activeHabits.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var showAddHabit         by remember { mutableStateOf(false) }
    var showAddCategory      by remember { mutableStateOf(false) }
    var editingHabit         by remember { mutableStateOf<Habit?>(null) }
    var deleteHabitTarget    by remember { mutableStateOf<Habit?>(null) }
    var deleteCategoryTarget by remember { mutableStateOf<Category?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {

            // ── Categories section ─────────────────────────────────────────
            item { SectionHeader(title = "Categories", onAdd = { showAddCategory = true }) }

            if (categories.isEmpty()) {
                item {
                    Text(
                        "No categories yet — tap + to add one",
                        color    = Color.Gray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(categories, key = { "cat_${it.id}" }) { cat ->
                    CategoryRow(category = cat, onDelete = { deleteCategoryTarget = cat })
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
            item { HorizontalDivider(color = Color(0xFF2A2A2A)) }
            item { Spacer(Modifier.height(4.dp)) }

            // ── Habits section ─────────────────────────────────────────────
            item { SectionHeader(title = "Habits", onAdd = { showAddHabit = true }) }

            if (habits.isEmpty()) {
                item {
                    Text(
                        "No habits yet — tap + to add one",
                        color    = Color.Gray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(habits, key = { "habit_${it.id}" }) { habit ->
                    val color = viewModel.colorForCategory(habit.category, categories)
                    HabitRow(
                        habit    = habit,
                        color    = color,
                        onEdit   = { editingHabit = habit },
                        onDelete = { deleteHabitTarget = habit }
                    )
                }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────

    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onConfirm = { name, hex ->
                viewModel.addCategory(name, hex)
                showAddCategory = false
            }
        )
    }

    if (showAddHabit) {
        HabitFormDialog(
            title       = "New Habit",
            initialName = "",
            initialCat  = categories.firstOrNull()?.name ?: "",
            initialXp   = 1,
            categories  = categories,
            onDismiss   = { showAddHabit = false },
            onConfirm   = { name, cat, xp ->
                viewModel.addHabit(name, cat, xp)
                showAddHabit = false
            }
        )
    }

    editingHabit?.let { h ->
        HabitFormDialog(
            title       = "Edit Habit",
            initialName = h.title,
            initialCat  = h.category,
            initialXp   = h.xpWeight,
            categories  = categories,
            onDismiss   = { editingHabit = null },
            onConfirm   = { name, cat, xp ->
                viewModel.updateHabit(h.copy(title = name, category = cat, xpWeight = xp))
                editingHabit = null
            }
        )
    }

    deleteHabitTarget?.let { h ->
        ConfirmDialog(
            title     = "Delete \"${h.title}\"?",
            message   = "This removes the habit and all its check history.",
            onConfirm = { viewModel.deleteHabit(h); deleteHabitTarget = null },
            onDismiss = { deleteHabitTarget = null }
        )
    }

    deleteCategoryTarget?.let { c ->
        ConfirmDialog(
            title     = "Delete \"${c.name}\"?",
            message   = "Habits in this category keep their data but will show grey in the radar until reassigned.",
            onConfirm = { viewModel.deleteCategory(c); deleteCategoryTarget = null },
            onDismiss = { deleteCategoryTarget = null }
        )
    }
}

// ── Section header ────────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String, onAdd: () -> Unit) {
    Row(
        modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onAdd) {
            Icon(Icons.Default.Add, contentDescription = "Add $title", tint = Color(0xFFBC13FE))
        }
    }
}

// ── Category row ──────────────────────────────────────────────────────────────

@Composable
private fun CategoryRow(category: Category, onDelete: () -> Unit) {
    val color = parseHexColor(category.colorHex)
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E1E1E))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        Text(
            text       = category.name,
            color      = Color.White,
            fontWeight = FontWeight.Medium,
            modifier   = Modifier.weight(1f)
        )
        Text(text = category.colorHex, color = color.copy(alpha = 0.6f), fontSize = 11.sp)
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete",
                tint     = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ── Habit row ─────────────────────────────────────────────────────────────────

@Composable
private fun HabitRow(habit: Habit, color: Color, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape    = RoundedCornerShape(10.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Row(
            modifier          = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.title, color = Color.White, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallChip(habit.category, color)
                    SmallChip("${habit.xpWeight} XP", Color.Gray)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SmallChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp)
    }
}

// ── Add category dialog ───────────────────────────────────────────────────────

@Composable
private fun AddCategoryDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name         by remember { mutableStateOf("") }
    var selectedHex  by remember { mutableStateOf(COLOR_PALETTE[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Category") },
        text  = {
            Column(
                modifier            = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value         = name,
                    onValueChange = { name = it },
                    label         = { Text("Category name") },
                    singleLine    = true,
                    modifier      = Modifier.fillMaxWidth()
                )

                Text("Pick a color", color = Color.Gray, fontSize = 13.sp)

                // 4 swatches per row
                COLOR_PALETTE.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { hex ->
                            val c = parseHexColor(hex)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .then(
                                        if (selectedHex == hex)
                                            Modifier.border(2.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                }

                // Live preview
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(selectedHex))
                    )
                    Text(
                        text       = if (name.isBlank()) "Preview" else name,
                        color      = parseHexColor(selectedHex),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), selectedHex) },
                colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFFBC13FE))
            ) { Text("Add", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ── Habit form dialog ─────────────────────────────────────────────────────────

@Composable
private fun HabitFormDialog(
    title:       String,
    initialName: String,
    initialCat:  String,
    initialXp:   Int,
    categories:  List<Category>,
    onDismiss:   () -> Unit,
    onConfirm:   (String, String, Int) -> Unit
) {
    var name     by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCat) }
    var xpWeight by remember { mutableStateOf(initialXp) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text  = {
            Column(
                modifier            = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value         = name,
                    onValueChange = { name = it },
                    label         = { Text("Habit name") },
                    singleLine    = true,
                    modifier      = Modifier.fillMaxWidth()
                )

                Text("Category", color = Color.Gray, fontSize = 12.sp)

                if (categories.isEmpty()) {
                    Text("Add a category first", color = Color.Gray, fontSize = 12.sp)
                } else {
                    categories.forEach { cat ->
                        val catColor = parseHexColor(cat.colorHex)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier          = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = (cat.name == category),
                                onClick  = { category = cat.name },
                                colors   = RadioButtonDefaults.colors(selectedColor = catColor)
                            )
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(catColor))
                            Spacer(Modifier.width(6.dp))
                            Text(cat.name, color = catColor)
                        }
                    }
                }

                Text("XP per check: $xpWeight", color = Color.Gray, fontSize = 12.sp)
                Slider(
                    value         = xpWeight.toFloat(),
                    onValueChange = { xpWeight = it.toInt() },
                    valueRange    = 1f..5f,
                    steps         = 3,
                    colors        = SliderDefaults.colors(
                        thumbColor       = Color(0xFFBC13FE),
                        activeTrackColor = Color(0xFFBC13FE)
                    )
                )
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("1", color = Color.Gray, fontSize = 11.sp)
                    Text("5", color = Color.Gray, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && category.isNotBlank())
                        onConfirm(name.trim(), category, xpWeight)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBC13FE))
            ) { Text("Save", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ── Generic confirm dialog ────────────────────────────────────────────────────

@Composable
private fun ConfirmDialog(
    title:     String,
    message:   String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title            = { Text(title) },
        text             = { Text(message) },
        confirmButton    = {
            Button(
                onClick = onConfirm,
                colors  = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
