package com.example.todoapp.domain.usecases

import com.example.todoapp.data.User
import com.example.todoapp.data.repository.IUserRepository

class UpdateProfileUseCase(private val userRepository: IUserRepository) {
    suspend operator fun invoke(user: User): Result<User> {
        return userRepository.updateProfile(user)
    }
}
