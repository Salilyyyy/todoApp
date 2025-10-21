package com.example.todoapp.domain.usecases

import com.example.todoapp.data.User
import com.example.todoapp.data.repository.IUserRepository
import kotlinx.coroutines.flow.Flow

class GetCurrentUserUseCase(private val userRepository: IUserRepository) {
    operator fun invoke(): Flow<User?> {
        return userRepository.getCurrentUser()
    }
}

class GetUserDetailsUseCase(private val userRepository: IUserRepository) {
    suspend operator fun invoke(): Result<User> {
        return userRepository.getUserDetails()
    }
}
