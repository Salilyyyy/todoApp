package com.example.todoapp.domain.usecases

import android.util.Log
import com.example.todoapp.data.Todo
import com.example.todoapp.data.repository.ITodoRepository

class AddTodoUseCase(private val repository: ITodoRepository) {

    suspend operator fun invoke(
        title: String,
        description: String? = null,
        dueDate: Long? = null
    ): Todo {
        val todo = Todo(
            id = 0,
            title = title,
            description = description,
            dueDate = dueDate
        )

        repository.addTodo(todo)

        Log.d("AddTodoUseCase", "Added todo: $todo")

        return todo
    }
}
