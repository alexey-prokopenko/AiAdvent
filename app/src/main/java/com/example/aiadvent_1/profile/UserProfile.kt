package com.example.aiadvent_1.profile

data class UserProfile(
    val name: String = "",
    val habits: List<String> = emptyList(),
    val dailyRoutine: DailyRoutine = DailyRoutine(),
    val interests: List<String> = emptyList(),
    val preferences: Preferences = Preferences()
)

data class DailyRoutine(
    val wakeUpTime: String = "07:00",
    val workHours: String = "09:00-18:00",
    val bedtime: String = "23:00"
)

data class Preferences(
    val communicationStyle: String = "дружелюбный",
    val responseLength: String = "средний"
)
