package com.example.todoapp.data

data class User(
    val id: Int,
    val email: String,
    val fullName: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val avatarUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class LoginResponse(
    val token: String
)
