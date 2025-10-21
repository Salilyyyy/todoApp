package com.example.todoapp.domain.usecases

import android.content.Context
import com.example.todoapp.data.local.TokenManager
import com.example.todoapp.data.repository.IUserRepository
import com.example.todoapp.di.AppModule

class LogoutUseCase(private val userRepository: IUserRepository) {
    suspend operator fun invoke() {
        val context = AppModule.getApplicationContext()
        if (context != null) {
            TokenManager.clearToken(context)
        }
        userRepository.logout()
    }
}
