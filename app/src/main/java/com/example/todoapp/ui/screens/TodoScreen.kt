package com.example.todoapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.todoapp.di.AppModule
import com.example.todoapp.ui.components.AddTodoDialog
import com.example.todoapp.ui.viewmodel.AuthViewModel
import com.example.todoapp.ui.viewmodel.TodoViewModel

enum class AuthScreen {
    Login,
    Register
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel = AppModule.createTodoViewModel(),
    authViewModel: AuthViewModel = AppModule.createAuthViewModel(),
    onNavigateToProfile: () -> Unit = {}
) {
    val todos by viewModel.todos.collectAsState()
    val addTodoState by viewModel.addTodoState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTodoForDetail by remember { mutableStateOf<com.example.todoapp.data.Todo?>(null) }

    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Task"
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Welcome message
            val currentUser by authViewModel.currentUser.collectAsState()
            currentUser?.let { user ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "👋 Welcome back, ${user.fullName}!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "You have ${todos.size} tasks to complete today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            todos.forEach { todo ->
                TodoItemCard(
                    todo = todo,
                    onToggleComplete = { viewModel.toggleTodoCompletion(todo) },
                    onDelete = { viewModel.deleteTodo(todo) },
                    onShowDetail = { selectedTodoForDetail = todo }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

                if (todos.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🎯",
                            style = MaterialTheme.typography.displayLarge
                        )

                        Text(
                            text = "No tasks yet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )

                        Text(
                            text = "Tap the + button to add your first task and start being productive!",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Handle dialog state changes - trigger refresh after CREATE success
    LaunchedEffect(addTodoState) {
        when (addTodoState) {
            is com.example.todoapp.ui.viewmodel.AddTodoState.Success -> {
                // Show success message
                Toast.makeText(context, "Tạo Note thành công!", Toast.LENGTH_SHORT).show()
                // Close dialog on success
                showAddDialog = false
                // Force refresh todos to show the newly created item
                viewModel.refreshTodos()
                // Reset state for next use
                viewModel.resetAddTodoState()
            }
            is com.example.todoapp.ui.viewmodel.AddTodoState.Error -> {
                // Show error message
                val errorMessage = (addTodoState as com.example.todoapp.ui.viewmodel.AddTodoState.Error).message
                Toast.makeText(context, "Lỗi: $errorMessage", Toast.LENGTH_SHORT).show()
                // Keep dialog open on error to show error, but this will be reset on next success
            }
            else -> { /* No-op for Loading and Idle */ }
        }
    }

    if (showAddDialog) {
        AddTodoDialog(
            onDismiss = {
                showAddDialog = false
                viewModel.resetAddTodoState() // Reset state when dialog is dismissed
            },
            onConfirm = { title, description, dueDate ->
                viewModel.addTodo(title, description, dueDate)
                // Don't close dialog immediately, let state change handle it
            },
            isLoading = addTodoState is com.example.todoapp.ui.viewmodel.AddTodoState.Loading
        )
    }

    selectedTodoForDetail?.let { todo ->
        var currentTodoData by remember { mutableStateOf(todo) }
        var isLoadingDetails by remember { mutableStateOf(true) }

        // Launch API call to get full todo details
        LaunchedEffect(todo.id) {
            isLoadingDetails = true
            try {
                android.util.Log.d("TodoScreen", "Launching API call for todo ID: ${todo.id}")
                val fullTodo = viewModel.getTodoById(todo.id.toString())
                if (fullTodo != null) {
                    android.util.Log.d("TodoScreen", "API call success, updating todo: title=${fullTodo.title}, desc=${fullTodo.description}")
                    currentTodoData = fullTodo
                } else {
                    android.util.Log.e("TodoScreen", "API call returned null for todo ID: ${todo.id}")
                }
            } catch (e: Exception) {
                android.util.Log.e("TodoScreen", "Error fetching todo details", e)
            } finally {
                isLoadingDetails = false
            }
        }

        TodoDetailEditDialog(
            initialTodo = currentTodoData,
            isLoading = isLoadingDetails,
            onDismiss = { selectedTodoForDetail = null },
            onSave = { updatedTodo ->
                viewModel.updateTodo(updatedTodo)
                selectedTodoForDetail = null
            },
            onToggleComplete = { viewModel.toggleTodoCompletion(currentTodoData) },
            onDelete = {
                viewModel.deleteTodo(currentTodoData)
                selectedTodoForDetail = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoDetailEditDialog(
    initialTodo: com.example.todoapp.data.Todo,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (com.example.todoapp.data.Todo) -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(initialTodo.title) }
    var description by remember { mutableStateOf(initialTodo.description ?: "") }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selectedTime by remember { mutableStateOf<String?>(null) }
    var dueDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Initialize date/time if task has due date
    LaunchedEffect(initialTodo, isLoading) {
        if (!isLoading) { // Only initialize after loading is complete
            initialTodo.dueDate?.let { dueDate ->
                val sdfDate = java.text.SimpleDateFormat("MM/dd/yyyy", java.util.Locale.getDefault())
                val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val date = java.util.Date(dueDate)

                selectedDate = sdfDate.format(date)
                selectedTime = sdfTime.format(date)
                dueDateMillis = dueDate
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Task", style = MaterialTheme.typography.headlineSmall)
                Checkbox(
                    checked = initialTodo.isCompleted,
                    onCheckedChange = { onToggleComplete() }
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Task Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    )
                )

                // Description Input
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Default
                    )
                )

                // Date picker section
                OutlinedTextField(
                    value = selectedDate ?: "",
                    onValueChange = { },
                    label = { Text("Due Date") },
                    placeholder = { Text("MM/dd/yyyy") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Text("📅")
                        }
                    }
                )

                // Time picker section
                OutlinedTextField(
                    value = selectedTime ?: "",
                    onValueChange = { },
                    label = { Text("Due Time") },
                    placeholder = { Text("HH:mm") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    enabled = selectedDate != null,
                    trailingIcon = {
                        IconButton(
                            onClick = { showTimePicker = true },
                            enabled = selectedDate != null
                        ) {
                            Text("🕘")
                        }
                    }
                )

                // Task Info (Read-only)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Task Info",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (initialTodo.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (initialTodo.isCompleted) "Completed" else "Pending",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Text(
                            text = "Created: ${java.text.SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", java.util.Locale.getDefault()).format(java.util.Date(initialTodo.createdAt))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val updatedTodo = initialTodo.copy(
                            title = title,
                            description = description.takeIf { it.isNotBlank() },
                            dueDate = dueDateMillis
                        )
                        onSave(updatedTodo)
                    },
                    modifier = Modifier.weight(1f),
                    enabled = title.isNotBlank()
                ) {
                    Text("Save")
                }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    // Date Picker Dialog
    if (showDatePicker) {
        val today = java.util.Calendar.getInstance()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMillis ?: today.timeInMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val calendar = java.util.Calendar.getInstance()
                    calendar.timeInMillis = utcTimeMillis
                    return calendar.after(today.apply { add(java.util.Calendar.DAY_OF_YEAR, -1) })
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = java.text.SimpleDateFormat("MM/dd/yyyy", java.util.Locale.getDefault()).format(java.util.Date(millis))
                            dueDateMillis = millis // Save base date

                            // Set default time to 9:00 AM if not set
                            val calendar = java.util.Calendar.getInstance()
                            calendar.timeInMillis = millis
                            calendar.set(java.util.Calendar.HOUR_OF_DAY, 9)
                            calendar.set(java.util.Calendar.MINUTE, 0)
                            dueDateMillis = calendar.timeInMillis
                            selectedTime = "09:00"
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Picker Dialog
    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime?.substringBefore(":")?.toIntOrNull() ?: 9,
            initialMinute = selectedTime?.substringAfter(":")?.toIntOrNull() ?: 0
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = {
                TimePicker(state = timePickerState)
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val (hour, minute) = timePickerState.hour to timePickerState.minute
                        selectedTime = "%02d:%02d".format(hour, minute)

                        // Update dueDateMillis with selected time
                        dueDateMillis?.let { baseMillis ->
                            val calendar = java.util.Calendar.getInstance()
                            calendar.timeInMillis = baseMillis
                            calendar.set(java.util.Calendar.HOUR_OF_DAY, hour)
                            calendar.set(java.util.Calendar.MINUTE, minute)
                            dueDateMillis = calendar.timeInMillis
                        }
                        showTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoItemCard(
    todo: com.example.todoapp.data.Todo,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit,
    onShowDetail: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onShowDetail),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (todo.isCompleted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Checkbox(
                    checked = todo.isCompleted,
                    onCheckedChange = { onToggleComplete() },
                    modifier = Modifier.padding(end = 12.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                        color = if (todo.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    if (!todo.description.isNullOrEmpty()) {
                        Text(
                            text = todo.description!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // Add due date display
                    todo.dueDate?.let { dueDate ->
                        val sdf = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault())
                        val dueDateStr = sdf.format(java.util.Date(dueDate))

                        val now = System.currentTimeMillis()
                        val isOverdue = dueDate < now && !todo.isCompleted

                        Text(
                            text = "📅 $dueDateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
