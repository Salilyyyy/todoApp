package com.example.todoapp.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.User
import com.example.todoapp.di.AppModule
import com.example.todoapp.domain.usecases.GetCurrentUserUseCase
import com.example.todoapp.domain.usecases.GetUserDetailsUseCase
import com.example.todoapp.domain.usecases.LoginUseCase
import com.example.todoapp.domain.usecases.LogoutUseCase
import com.example.todoapp.domain.usecases.RegisterUseCase
import com.example.todoapp.domain.usecases.UpdateProfileUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getUserDetailsUseCase: GetUserDetailsUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        getCurrentUser()
    }

    private fun getCurrentUser() {
        viewModelScope.launch {
            getCurrentUserUseCase().collect { user ->
                _currentUser.value = user
            }
        }
    }

    private suspend fun loadUserDetailsAfterLogin() {
        try {
            val result = getUserDetailsUseCase()
            result.fold(
                onSuccess = { user ->
                    _currentUser.value = user
                },
                onFailure = { error ->
                    // Keep the existing user from login if API fails
                    Log.e("AuthViewModel", "Failed to load user details", error)
                }
            )
        } catch (e: Exception) {
            Log.e("AuthViewModel", "Error loading user details", e)
        }
    }

    private suspend fun loadTodosAfterLogin() {
        val todoRepository = AppModule.todoRepository as? com.example.todoapp.data.repository.TodoRepositoryImpl
        AppModule.getApplicationContext()?.let { context ->
            todoRepository?.loadTodosAfterLogin(context)
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng điền đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = loginUseCase(email, password)
            result.fold(
                onSuccess = { user ->
                    _authState.value = AuthState.Success
                    loadUserDetailsAfterLogin()
                },
                onFailure = { error ->
                    _authState.value = AuthState.Error(error.message ?: "Đăng nhập thất bại")
                }
            )
        }
    }

    fun register(email: String, password: String, fullName: String, firstName: String) {
        if (email.isBlank() || password.isBlank() || fullName.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng điền đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = registerUseCase(email, password, fullName, firstName)
            result.fold(
                onSuccess = { user ->
                    _authState.value = AuthState.Success
                },
                onFailure = { error ->
                    _authState.value = AuthState.Error(error.message ?: "Đăng ký thất bại")
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _authState.value = AuthState.Idle
            _currentUser.value = null
        }
    }

    fun updateProfile(fullName: String) {
        val currentUserValue = _currentUser.value
        if (currentUserValue == null) {
            _authState.value = AuthState.Error("Không tìm thấy thông tin người dùng")
            return
        }

        if (fullName.isBlank()) {
            _authState.value = AuthState.Error("Tên không được để trống")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val updatedUser = currentUserValue.copy(fullName = fullName)
            val result = updateProfileUseCase(updatedUser)
            result.fold(
                onSuccess = { user ->
                    _authState.value = AuthState.Success
                },
                onFailure = { error ->
                    _authState.value = AuthState.Error(error.message ?: "Cập nhật thất bại")
                }
            )
        }
    }

    fun resetAuthState() {
        _authState.value = AuthState.Idle
    }

    fun loadUserDetails() {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val getUserDetailsUseCase = AppModule.getUserDetailsUseCase
            val result = getUserDetailsUseCase()
            result.fold(
                onSuccess = { user ->
                    _currentUser.value = user
                    _authState.value = AuthState.Success
                },
                onFailure = { error ->
                    _authState.value = AuthState.Error(error.message ?: "Failed to load user details")
                }
            )
        }
    }
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Error(val message: String) : AuthState()
}
