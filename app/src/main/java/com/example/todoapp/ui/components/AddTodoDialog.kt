package com.example.todoapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Long?) -> Unit,
    isLoading: Boolean = false
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var dueDateMillis by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Tạo Task mới")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tiêu đề") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mô tả (tùy chọn)") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    minLines = 3
                )

                // Date picker section
                OutlinedTextField(
                    value = selectedDate ?: "",
                    onValueChange = { },
                    label = { Text("Due Date") },
                    placeholder = { Text("MM/dd/yyyy") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    readOnly = true,
                    trailingIcon = {
                        IconButton(
                            onClick = { showDatePicker = true },
                            enabled = !isLoading
                        ) {
                            Text("📅")
                        }
                    }
                )


            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        // Reset form on submit
                        val submitTitle = title
                        val submitDescription = description.takeIf { it.isNotBlank() }
                        val submitDueDate = dueDateMillis

                        // Clear form fields for next use
                        title = ""
                        description = ""
                        selectedDate = null
                        dueDateMillis = null

                        // Call the callback with form data
                        onConfirm(submitTitle, submitDescription, submitDueDate)
                    }
                },
                enabled = title.isNotBlank() && !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Tạo Task")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Hủy")
            }
        }
    )

    // Date Picker Dialog
    if (showDatePicker) {
        val today = Calendar.getInstance()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = today.timeInMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val calendar = Calendar.getInstance()
                    calendar.timeInMillis = utcTimeMillis
                    return calendar.after(today.apply { add(Calendar.DAY_OF_YEAR, -1) })
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(Date(millis))
                    dueDateMillis = millis // Store selected date directly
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


}
