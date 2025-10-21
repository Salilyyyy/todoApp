package com.example.todoapp.domain.usecases

import com.example.todoapp.data.User
import com.example.todoapp.data.repository.IUserRepository

class RegisterUseCase(private val userRepository: IUserRepository) {
    suspend operator fun invoke(email: String, password: String, fullName: String, firstName: String): Result<User> {
        return userRepository.register(email, password, fullName, firstName)
    }
}
