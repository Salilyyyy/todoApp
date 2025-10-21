package com.example.todoapp

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.todoapp.R

data class OnboardingPage(
    val title: String,
    val description: String,
    @DrawableRes val imageRes: Int,
    val backgroundColor: Color
)

val onboardingPages = listOf(
    OnboardingPage(
        title = "Chào mừng bạn!",
        description = "Ứng dụng giúp bạn quản lý sức khỏe dễ dàng hơn.",
        imageRes = R.drawable.logo1,
        backgroundColor = Color(0xFFE3F2FD)
    ),
    OnboardingPage(
        title = "Theo dõi tiến trình",
        description = "Xem lại lịch sử và kết quả khám chữa bệnh mọi lúc.",
        imageRes = R.drawable.logo2,
        backgroundColor = Color(0xFFFFF3E0)
    ),
    OnboardingPage(
        title = "Bắt đầu ngay",
        description = "Tận hưởng trải nghiệm tiện lợi và an toàn!",
        imageRes = R.drawable.logo3,
        backgroundColor = Color(0xFFE8F5E9)
    )
)
