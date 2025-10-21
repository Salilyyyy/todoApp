package com.example.todoapp.domain.usecases

import com.example.todoapp.data.Todo
import com.example.todoapp.data.repository.ITodoRepository

class UpdateTodoUseCase(private val repository: ITodoRepository) {
    suspend operator fun invoke(todo: Todo): Todo {
        repository.updateTodo(todo)
        return todo
    }
}
