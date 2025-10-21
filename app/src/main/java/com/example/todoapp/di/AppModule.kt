package com.example.todoapp.di

import android.content.Context
import com.example.todoapp.data.repository.ITodoRepository
import com.example.todoapp.data.repository.IUserRepository
import com.example.todoapp.data.repository.TodoRepositoryImpl
import com.example.todoapp.data.repository.UserRepositoryImpl
import com.example.todoapp.domain.usecases.*
import com.example.todoapp.ui.viewmodel.AuthViewModel
import com.example.todoapp.ui.viewmodel.TodoViewModel

object AppModule {

    private var _applicationContext: Context? = null

    // Initialize with context
    fun initialize(context: Context) {
        _applicationContext = context
    }

    fun getApplicationContext(): Context? = _applicationContext

    // Repositories
    val todoRepository: ITodoRepository by lazy { _applicationContext?.let { TodoRepositoryImpl(it) } ?: throw IllegalStateException("Context not initialized") }
    val userRepository: IUserRepository by lazy { _applicationContext?.let { UserRepositoryImpl(it) } ?: throw IllegalStateException("Context not initialized") }

    // Use Cases - make all lazy to avoid initialization issues
    val addTodoUseCase by lazy { AddTodoUseCase(todoRepository) }
    val getAllTodosUseCase by lazy { GetAllTodosUseCase(todoRepository) }
    val toggleTodoCompletionUseCase by lazy { ToggleTodoCompletionUseCase(todoRepository) }
    val deleteTodoUseCase by lazy { DeleteTodoUseCase(todoRepository) }
    val loginUseCase by lazy { LoginUseCase(userRepository) }
    val registerUseCase by lazy { RegisterUseCase(userRepository) }
    val getCurrentUserUseCase by lazy { GetCurrentUserUseCase(userRepository) }
    val getUserDetailsUseCase by lazy { GetUserDetailsUseCase(userRepository) }
    val logoutUseCase by lazy { LogoutUseCase(userRepository) }
    val updateProfileUseCase by lazy { UpdateProfileUseCase(userRepository) }

    // View Model Factory
    fun createTodoViewModel(): TodoViewModel {
        return TodoViewModel(
            getAllTodosUseCase = getAllTodosUseCase,
            addTodoUseCase = addTodoUseCase,
            toggleTodoCompletionUseCase = toggleTodoCompletionUseCase,
            deleteTodoUseCase = deleteTodoUseCase
        )
    }

    fun createAuthViewModel(): AuthViewModel {
        return AuthViewModel(
            loginUseCase = loginUseCase,
            registerUseCase = registerUseCase,
            getCurrentUserUseCase = getCurrentUserUseCase,
            getUserDetailsUseCase = getUserDetailsUseCase,
            logoutUseCase = logoutUseCase,
            updateProfileUseCase = updateProfileUseCase
        )
    }
}
