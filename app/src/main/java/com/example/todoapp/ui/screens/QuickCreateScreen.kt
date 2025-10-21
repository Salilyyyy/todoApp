package com.example.todoapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todoapp.di.AppModule

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCreateScreen(
    onNavigateBack: () -> Unit
) {
    val todoViewModel = AppModule.createTodoViewModel()
    val addTodoState by todoViewModel.addTodoState.collectAsState()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(addTodoState) {
        when (addTodoState) {
            is com.example.todoapp.ui.viewmodel.AddTodoState.Success -> {
                onNavigateBack()
                todoViewModel.resetAddTodoState()
            }
            else -> {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "✨ Quick Create",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "What's on your mind?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    placeholder = { Text("e.g., Buy groceries, Call mom...") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = addTodoState !is com.example.todoapp.ui.viewmodel.AddTodoState.Loading,
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    placeholder = { Text("Add more details...") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = addTodoState !is com.example.todoapp.ui.viewmodel.AddTodoState.Loading,
                    minLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                keyboardController?.hide()
                                todoViewModel.addTodo(title, description.takeIf { it.isNotBlank() })
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = title.isNotBlank() && addTodoState !is com.example.todoapp.ui.viewmodel.AddTodoState.Loading
                    ) {
                        if (addTodoState is com.example.todoapp.ui.viewmodel.AddTodoState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Create Task")
                        }
                    }
                }

                when (addTodoState) {
                    is com.example.todoapp.ui.viewmodel.AddTodoState.Error -> {
                        Text(
                            text = (addTodoState as com.example.todoapp.ui.viewmodel.AddTodoState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    com.example.todoapp.ui.viewmodel.AddTodoState.Success -> {
                        Text(
                            text = "✓ Task created successfully!",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    else -> {}
                }

                // Quick suggestions
                Text(
                    text = "💡 Quick suggestions:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "📝 Write a report",
                        "🏃 Go for a run",
                        "☕ Call a friend",
                        "📚 Read a book",
                        "🍳 Cook dinner",
                        "🧹 Clean the house"
                    ).forEach { suggestion ->
                        SuggestionChip(
                            label = { Text(suggestion) },
                            onClick = { title = suggestion }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionChip(label: @Composable () -> Unit, onClick: () -> Unit) {
    Box(
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        AssistChip(
            onClick = onClick,
            label = label
        )
    }
}
