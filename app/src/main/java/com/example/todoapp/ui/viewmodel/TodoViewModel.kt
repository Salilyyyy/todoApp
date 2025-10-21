package com.example.todoapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.Todo
import com.example.todoapp.di.AppModule
import com.example.todoapp.domain.usecases.AddTodoUseCase
import com.example.todoapp.domain.usecases.DeleteTodoUseCase
import com.example.todoapp.domain.usecases.GetAllTodosUseCase
import com.example.todoapp.domain.usecases.GetTodoByIdUseCase
import com.example.todoapp.domain.usecases.ToggleTodoCompletionUseCase
import com.example.todoapp.domain.usecases.UpdateTodoUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TodoViewModel(
    private val getAllTodosUseCase: GetAllTodosUseCase,
    private val addTodoUseCase: AddTodoUseCase,
    private val updateTodoUseCase: UpdateTodoUseCase = UpdateTodoUseCase(com.example.todoapp.di.AppModule.todoRepository),
    private val toggleTodoCompletionUseCase: ToggleTodoCompletionUseCase,
    private val deleteTodoUseCase: DeleteTodoUseCase,
    private val getTodoByIdUseCase: GetTodoByIdUseCase = GetTodoByIdUseCase(AppModule.todoRepository)
) : ViewModel() {

    private val _todos = MutableStateFlow<List<Todo>>(emptyList())
    val todos: StateFlow<List<Todo>> = _todos.asStateFlow()

    private val _addTodoState = MutableStateFlow<AddTodoState>(AddTodoState.Idle)
    val addTodoState: StateFlow<AddTodoState> = _addTodoState.asStateFlow()

    init {
        loadTodos()
    }

    private fun loadTodos() {
        viewModelScope.launch {
            // Force refresh todos from API when TodoScreen loads
            val todoRepository = AppModule.todoRepository as? com.example.todoapp.data.repository.TodoRepositoryImpl
            todoRepository?.fetchTodosFromAPI()
            // Also listen to the flow continuously
            getAllTodosUseCase().collect { todoList ->
                _todos.value = todoList
            }
        }
    }

    // Force refresh todos from API (call this after creating new todo)
    fun refreshTodos() {
        viewModelScope.launch {
            val todoRepository = AppModule.todoRepository as? com.example.todoapp.data.repository.TodoRepositoryImpl
            todoRepository?.fetchTodosFromAPI()
        }
    }

    fun addTodo(title: String, description: String? = null, dueDate: Long? = null) {
        if (title.isBlank()) {
            _addTodoState.value = AddTodoState.Error("Tiêu đề không được để trống")
            return
        }

        viewModelScope.launch {
            try {
                android.util.Log.d("TodoViewModel", "Starting addTodo: title=$title, desc=$description, dueDate=$dueDate")
                _addTodoState.value = AddTodoState.Loading

                android.util.Log.d("TodoViewModel", "Calling addTodoUseCase...")
                // Call use case which calls repository.addTodo which does POST /todos
                val result = runCatching {
                    addTodoUseCase(title, description, dueDate)
                }.getOrElse { e ->
                    android.util.Log.e("TodoViewModel", "AddTodoUseCase failed", e)
                    throw e
                }
                android.util.Log.d("TodoViewModel", "addTodoUseCase completed successfully")

                _addTodoState.value = AddTodoState.Success
                // Don't immediately refresh, let the POST request handle it and wait for user feedback
            } catch (e: Exception) {
                android.util.Log.e("TodoViewModel", "Error in addTodo", e)
                _addTodoState.value = AddTodoState.Error("Không thể thêm công việc: ${e.message}")
            }
        }
    }

    fun toggleTodoCompletion(todo: Todo) {
        viewModelScope.launch {
            toggleTodoCompletionUseCase(todo)
        }
    }

    fun deleteTodo(todo: Todo) {
        viewModelScope.launch {
            deleteTodoUseCase(todo)
        }
    }

    fun updateTodo(todo: Todo) {
        viewModelScope.launch {
            updateTodoUseCase(todo)
        }
    }

    fun resetAddTodoState() {
        _addTodoState.value = AddTodoState.Idle
    }

    suspend fun getTodoById(id: String): Todo? {
        return try {
            val intId = id.toIntOrNull()
            return if (intId != null) getTodoByIdUseCase(intId) else null
        } catch (e: Exception) {
            android.util.Log.e("TodoViewModel", "Error fetching todo by id: $id", e)
            null
        }
    }
}

sealed class AddTodoState {
    object Idle : AddTodoState()
    object Loading : AddTodoState()
    object Success : AddTodoState()
    data class Error(val message: String) : AddTodoState()
}
