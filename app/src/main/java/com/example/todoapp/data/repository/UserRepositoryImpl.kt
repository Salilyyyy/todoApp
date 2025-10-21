package com.example.todoapp.data.repository

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.todoapp.data.User
import com.example.todoapp.data.LoginResponse
import com.google.gson.Gson
import com.example.todoapp.data.RegisterResponse
import com.example.todoapp.data.local.TokenManager
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json



class UserRepositoryImpl(private val context: Context) : IUserRepository {

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    private var currentUser: User? = null

    override fun getCurrentUser(): Flow<User?> = flowOf(currentUser)
    fun logError(e: Throwable) {
        println("⚠️ Error: ${e::class.simpleName} - ${e.message}")
        e.stackTrace.forEach { println("   at $it") }
    }

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val response: HttpResponse = client.post("http://10.0.0.41:5000/login") {
                contentType(ContentType.Application.Json)
                setBody(mapOf(
                    "email" to email,
                    "password" to password
                ))
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    // Parse JSON using Gson instead of Ktor serialization
                    val gson = Gson()
                    val jsonString = response.bodyAsText()
                    val loginData = gson.fromJson(jsonString, LoginResponse::class.java)
                    TokenManager.saveToken(context, loginData.token)
                    currentUser = User(
                        id = email.hashCode(),
                        email = email,
                        fullName = email.substringBefore("@"),
                        createdAt = System.currentTimeMillis()
                    )
                    Result.success(currentUser!!)
                }
                else -> {
                    Result.failure(Exception("Email hoặc mật khẩu không đúng"))
                }
            }
        } catch (e: Exception) {
            Log.e("UserRepositoryImpl", "Error logging in", e)
            Result.failure(Exception("Lỗi đăng nhập: ${e}"))

        }
    }

    override suspend fun register(email: String, password: String, fullName: String, firstName: String): Result<User> {
        return try {
            val response: HttpResponse = client.post("http://10.0.0.41:5000/users") {
                contentType(ContentType.Application.Json)
                setBody(
                    mapOf(
                        "email" to email,
                        "password" to password,
                        "first_name" to fullName,
                        "last_name" to firstName
                    )
                )
            }

            when (response.status) {
                HttpStatusCode.OK, HttpStatusCode.Created -> {
                    val gson = Gson()
                    val jsonString = response.bodyAsText()
                    val registerData = gson.fromJson(jsonString, RegisterResponse::class.java)

                    // Save the JWT token from server response
                    TokenManager.saveToken(context, registerData.token)

                    // Create user object with real ID from token
                    val realUserId = TokenManager.getUserIdFromToken(context)
                    currentUser = User(
                        id = realUserId ?: registerData.token.hashCode(),
                        email = email,
                        fullName = fullName,
                        createdAt = System.currentTimeMillis()
                    )

                    Log.d("UserRepositoryImpl", "User registered successfully: $email, userId: ${currentUser?.id}")
                    Result.success(currentUser!!)
                }

                else -> {
                    val errorMessage = "Đăng ký thất bại: ${response.status}"
                    Log.w("UserRepositoryImpl", errorMessage)
                    Result.failure(Exception(errorMessage))
                }
            }

        } catch (e: Exception) {
            Log.e("UserRepositoryImpl", "Error registering user", e)
            Result.failure(Exception("Lỗi đăng ký: ${e.message}"))
        }
    }


    override suspend fun logout() {
        currentUser = null
    }

    override suspend fun getUserDetails(): Result<User> {
        return try {
            // Get real user ID from JWT token (not from local user object)
            val userId = TokenManager.getUserIdFromToken(context) ?: return Result.failure(Exception("No user ID found in token"))

            val token = TokenManager.getToken(context)
            val response: HttpResponse = client.get("http://10.0.0.41:5000/users/$userId") {
                contentType(ContentType.Application.Json)
                token?.let {
                    header("Authorization", "Bearer $token")
                }
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val gson = Gson()
                    val jsonString = response.bodyAsText()
                    val userData = gson.fromJson(jsonString, Map::class.java) as Map<String, Any>

                    val user = User(
                        id = (userData["id"] as Double).toInt(),
                        email = userData["email"].toString(),
                        fullName = "${userData["first_name"]} ${userData["last_name"]}".trim(),
                        firstName = userData["first_name"]?.toString(),
                        lastName = userData["last_name"]?.toString(),
                        avatarUrl = userData["avatar"]?.toString(),
                        createdAt = parseDate(userData["created_at"]?.toString()),
                        updatedAt = parseDate(userData["updated_at"]?.toString()) ?: System.currentTimeMillis()
                    )
                    currentUser = user
                    Result.success(user)
                }
                HttpStatusCode.Forbidden -> {
                    Result.failure(Exception("Unauthorized access"))
                }
                HttpStatusCode.NotFound -> {
                    Result.failure(Exception("User not found"))
                }
                else -> {
                    Result.failure(Exception("Failed to load user details"))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.message}"))
        }
    }

    private fun parseDate(dateString: String?): Long {
        return try {
            dateString?.toLongOrNull() ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    override suspend fun updateProfile(user: User): Result<User> {
        delay(500)
        currentUser = user
        return Result.success(user)
    }
}
