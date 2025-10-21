package com.example.todoapp.domain.usecases

import com.example.todoapp.data.User
import com.example.todoapp.data.repository.IUserRepository

class LoginUseCase(private val userRepository: IUserRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        return userRepository.login(email, password)
    }
}
