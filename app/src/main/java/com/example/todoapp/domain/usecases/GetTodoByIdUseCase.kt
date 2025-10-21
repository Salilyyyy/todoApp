package com.example.todoapp.domain.usecases

import com.example.todoapp.data.Todo
import com.example.todoapp.data.repository.ITodoRepository

class GetTodoByIdUseCase(private val repository: ITodoRepository) {

    suspend operator fun invoke(id: Int): Todo? {
        return repository.getTodoById(id)
    }
}
