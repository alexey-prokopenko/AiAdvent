package com.example.aiadvent_1

import android.content.Context
import com.google.gson.Gson
import java.io.IOException

class UserProfileRepository(private val context: Context) {
    private val gson = Gson()
    private val configFileName = "user_profile.json"
    
    fun loadUserProfile(): UserProfile? {
        return try {
            val jsonString = context.assets.open(configFileName).bufferedReader().use { it.readText() }
            val profile = gson.fromJson(jsonString, UserProfile::class.java)
            android.util.Log.d("UserProfileRepository", "Профиль пользователя успешно загружен: ${profile.name}")
            profile
        } catch (e: IOException) {
            android.util.Log.e("UserProfileRepository", "Ошибка загрузки конфига: ${e.message}")
            null
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Ошибка парсинга конфига: ${e.message}")
            null
        }
    }
}

