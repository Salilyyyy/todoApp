package com.example.todoapp.data.repository

import com.example.todoapp.data.User
import kotlinx.coroutines.flow.Flow

interface IUserRepository {
    fun getCurrentUser(): Flow<User?>
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(email: String, password: String, fullName: String, firstName: String): Result<User>
    suspend fun logout()
    suspend fun updateProfile(user: User): Result<User>
    suspend fun getUserDetails(): Result<User>
}
