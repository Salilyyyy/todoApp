package com.example.todoapp.data.repository

import com.example.todoapp.data.Todo
import kotlinx.coroutines.flow.Flow

interface ITodoRepository {
    fun getAllTodos(): Flow<List<Todo>>
    suspend fun addTodo(todo: Todo)
    suspend fun updateTodo(todo: Todo)
    suspend fun deleteTodo(todo: Todo)
    suspend fun toggleTodoCompletion(todo: Todo)
    suspend fun getTodoById(id: Int): Todo?
}
