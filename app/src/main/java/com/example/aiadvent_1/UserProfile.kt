package com.example.aiadvent_1

data class UserProfile(
    val name: String,
    val habits: List<String>,
    val dailyRoutine: DailyRoutine,
    val interests: List<String>,
    val preferences: Preferences
)

data class DailyRoutine(
    val wakeUpTime: String,
    val workHours: String,
    val bedtime: String
)

data class Preferences(
    val communicationStyle: String,
    val responseLength: String
)

