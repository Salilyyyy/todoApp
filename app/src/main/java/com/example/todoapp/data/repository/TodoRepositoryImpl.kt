package com.example.todoapp.data.repository

import android.content.Context
import android.util.Log
import com.example.todoapp.data.Todo
import com.example.todoapp.data.local.TokenManager
import com.example.todoapp.di.AppModule
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

class TodoRepositoryImpl(private val context: android.content.Context) : ITodoRepository {

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    private val _todos = MutableStateFlow<List<Todo>>(emptyList())
    private val todos = _todos.asStateFlow()

    private var nextId = 1

    private fun getToken(): String? {
        // Log current context for debugging
        Log.d("TodoRepositoryImpl", "Getting token from context: $context")
        Log.d("TodoRepositoryImpl", "Context isNull: ${context == null}")

        // Try to get token from current context
        var token = TokenManager.getToken(context)
        Log.d("TodoRepositoryImpl", "Retrieved token from context: ${token?.take(20)}...")

        // If context token fails, try AppModule context as fallback
        if (token == null) {
            val appContext = AppModule.getApplicationContext()
            Log.d("TodoRepositoryImpl", "Falling back to app context: $appContext")
            token = appContext?.let { TokenManager.getToken(it) }
            Log.d("TodoRepositoryImpl", "Retrieved token from app context: ${token?.take(20)}...")
        }

        Log.d("TodoRepositoryImpl", "Final token available: ${!token.isNullOrEmpty()}")
        return token
    }

    override fun getAllTodos(): Flow<List<Todo>> = todos

    override suspend fun addTodo(todo: Todo) {
        try {
            val token = getToken()
            Log.d("TodoRepositoryImpl", "Adding todo with ID ${todo.id}, title: ${todo.title}")
            Log.d("TodoRepositoryImpl", "Token available: ${!token.isNullOrEmpty()}")

            val requestBody = hashMapOf(
                "title" to todo.title,
                "description" to todo.description,
                "deadline" to if (todo.dueDate != null) {
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    sdf.format(java.util.Date(todo.dueDate))
                } else null
            )
            Log.d("TodoRepositoryImpl", "Request body: $requestBody")

            val response: HttpResponse = client.post("http://10.0.0.41:5000/todos") {
                contentType(ContentType.Application.Json)
                token?.let {
                    Log.d("TodoRepositoryImpl", "Using auth token: Bearer ${token.take(20)}...")
                    header("Authorization", "Bearer $token")
                } ?: run {
                    Log.e("TodoRepositoryImpl", "No authentication token available!")
                }
                setBody(requestBody)
            }

                val responseText = response.bodyAsText()
                Log.d("TodoRepositoryImpl", "Add todo response: ${response.status}, response: $responseText")
                Log.d("TodoRepositoryImpl", "Response headers: ${response.headers}")

                if (response.status == HttpStatusCode.Created) {
                    Log.d("TodoRepositoryImpl", "Todo created successfully! Refreshing todos...")
                    // Force refresh todos from API
                    fetchTodosFromAPI()
                } else {
                    Log.e("TodoRepositoryImpl", "Failed to create todo: ${response.status}, $responseText")
                    // Fallback to local state if API fails
                    val newTodos = _todos.value + todo.copy(id = nextId++)
                    _todos.value = newTodos
                }
        } catch (e: Exception) {
            Log.e("TodoRepositoryImpl", "Error adding todo", e)
            // Fallback to local state
            val newTodos = _todos.value + todo.copy(id = nextId++)
            _todos.value = newTodos
        }
    }

    override suspend fun updateTodo(todo: Todo) {
        try {
            val token = getToken()
            val response: HttpResponse = client.put("http://10.0.0.41:5000/todos/${todo.id}") {
                contentType(ContentType.Application.Json)
                token?.let {
                    header("Authorization", "Bearer $token")
                }
                setBody(
                    mapOf(
                        "title" to todo.title,
                        "description" to (todo.description ?: ""),
                        "deadline" to if (todo.dueDate != null) {
                            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                            sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                            sdf.format(java.util.Date(todo.dueDate))
                        } else null
                    )
                )

            }

            if (response.status == HttpStatusCode.OK) {
                // Force refresh todos from API
                fetchTodosFromAPI()
            } else {
                // Fallback to local state update
                val newTodos = _todos.value.map { if (it.id == todo.id) todo else it }
                _todos.value = newTodos
            }
        } catch (e: Exception) {
            Log.e("TodoRepositoryImpl", "Error updating todo", e)
            // Fallback to local state update
            val newTodos = _todos.value.map { if (it.id == todo.id) todo else it }
            _todos.value = newTodos
        }
    }

    override suspend fun deleteTodo(todo: Todo) {
        try {
            val token = getToken()
            val response: HttpResponse = client.delete("http://10.0.0.41:5000/todos/${todo.id}") {
                token?.let {
                    header("Authorization", "Bearer $token")
                }
            }

            Log.d("TodoRepositoryImpl", "Delete todo response: ${response.status}")

            if (response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.OK) {
                // Force refresh todos from API
                fetchTodosFromAPI()
            } else {
                // Fallback to local state update
                val newTodos = _todos.value.filter { it.id != todo.id }
                _todos.value = newTodos
            }
        } catch (e: Exception) {
            Log.e("TodoRepositoryImpl", "Error deleting todo", e)
            // Fallback to local state update
            val newTodos = _todos.value.filter { it.id != todo.id }
            _todos.value = newTodos
        }
    }

    override suspend fun toggleTodoCompletion(todo: Todo) {
        val updatedTodo = todo.copy(isCompleted = !todo.isCompleted)
        updateTodo(updatedTodo)
    }

    override suspend fun getTodoById(id: Int): Todo? {
        try {
            val token = getToken()
            val response: HttpResponse = client.get("http://10.0.0.41:5000/todos/${id}") {
                contentType(ContentType.Application.Json)
                token?.let {
                    header("Authorization", "Bearer $token")
                }
            }

            Log.d("TodoRepositoryImpl", "Get todo by ID response: ${response.status}")

            if (response.status == HttpStatusCode.OK) {
                val gson = Gson()
                val jsonString = response.bodyAsText()
                Log.d("TodoRepositoryImpl", "Todo by ID response: $jsonString")

                val todoMap: Map<String, Any> = gson.fromJson(jsonString, object : TypeToken<Map<String, Any>>() {}.type)

                // Use requested ID since API response may not include id in single todo endpoint
                val todoId = id
                val title = todoMap["title"] as? String ?: ""
                val description = todoMap["description"] as? String
                val deadlineString = todoMap["deadline"] as? String

                // Parse deadline string to timestamp
                val dueDate = if (deadlineString != null && deadlineString.isNotBlank()) {
                    try {
                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                        val date = sdf.parse(deadlineString)
                        date?.time
                    } catch (e: Exception) {
                        Log.e("TodoRepositoryImpl", "Error parsing deadline: $deadlineString", e)
                        null
                    }
                } else null

                // Single todo API may not return completion status, use false as default
                val isCompleted = false // (todoMap["is_completed"] as? Boolean) ?: false
                val createdAt = System.currentTimeMillis() // (todoMap["created_at"] as? Double)?.toLong() ?: System.currentTimeMillis()
                val updatedAt = System.currentTimeMillis() // (todoMap["updated_at"] as? Double)?.toLong() ?: System.currentTimeMillis()

                Log.d("TodoRepositoryImpl", "Parsed single todo: id=$todoId, title=$title, description=$description, dueDate=$dueDate")

                return Todo(
                    id = todoId,
                    title = title,
                    description = description,
                    isCompleted = isCompleted,
                    createdAt = createdAt,
                    updateAt = updatedAt,
                    dueDate = dueDate
                )
            } else {
                Log.e("TodoRepositoryImpl", "Failed to get todo by ID: ${response.status}")
                return null
            }
        } catch (e: Exception) {
            Log.e("TodoRepositoryImpl", "Error getting todo by ID", e)
            return null
        }
    }

    // Fetch todos from API and update local state
    suspend fun fetchTodosFromAPI(context: Context? = null) {
        try {
            val token = context?.let { TokenManager.getToken(it) } ?: getToken()
            Log.d("TodoRepositoryImpl", "Fetching todos with token: ${token?.take(20)}...")
            val response: HttpResponse = client.get("http://10.0.0.41:5000/todos") {
                contentType(ContentType.Application.Json)
                token?.let {
                    header("Authorization", "Bearer $token")
                }
            }

            Log.d("TodoRepositoryImpl", "Fetch todos response: ${response.status}")

            if (response.status == HttpStatusCode.OK) {
                val gson = Gson()
                val jsonString = response.bodyAsText()
                Log.d("TodoRepositoryImpl", "Todos response: $jsonString")

                // Server returns: [{"id": 1, "title": "Task 1", "deadline": 123456}]
                val serverTodos: List<Map<String, Any>> = gson.fromJson(jsonString, object : TypeToken<List<Map<String, Any>>>() {}.type)

                // Convert to Todo objects - handle server response properly
                val apiTodos = serverTodos.map { todoMap ->
                    val id = (todoMap["id"] as? Double)?.toInt() ?: (todoMap["id"] as? Int) ?: 0
                    val title = todoMap["title"] as? String ?: ""
                    val description = todoMap["description"] as? String
                    val deadline = todoMap["deadline"] as? Double

                    Log.d("TodoRepositoryImpl", "Parsed todo: id=$id, title=$title, description=$description, deadline=$deadline")

                    Todo(
                        id = id,
                        title = title,
                        description = description,
                        isCompleted = false,
                        createdAt = System.currentTimeMillis(),
                        updateAt = System.currentTimeMillis(),
                        dueDate = deadline?.toLong()
                    )
                }

                Log.d("TodoRepositoryImpl", "Converted todos: ${apiTodos.size} items")

                // Update local state with API data
                _todos.value = apiTodos
                Log.d("TodoRepositoryImpl", "Updated _todos state: ${_todos.value.size} items")
            } else {
                Log.e("TodoRepositoryImpl", "Failed to fetch todos: ${response.status}")
            }
        } catch (e: Exception) {
            Log.e("TodoRepositoryImpl", "Error fetching todos from API", e)
        }
    }

    // Call this method after login to load todos from API
    suspend fun loadTodosAfterLogin(context: Context) {
        fetchTodosFromAPI(context)
    }
}
