package com.example.todoapp.data

data class Todo(
    val id: Int,
    val title: String,
    val description: String? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updateAt: Long = System.currentTimeMillis(),
    val dueDate: Long? = null
)

data class TodoRequest(
    val title: String,
    val description: String?,
    val deadline: String?
)
