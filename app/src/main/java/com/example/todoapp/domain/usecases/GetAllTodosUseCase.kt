package com.example.todoapp.domain.usecases

import com.example.todoapp.data.Todo
import com.example.todoapp.data.repository.ITodoRepository
import kotlinx.coroutines.flow.Flow

class GetAllTodosUseCase(private val repository: ITodoRepository) {
    operator fun invoke(): Flow<List<Todo>> {
        return repository.getAllTodos()
    }
}
