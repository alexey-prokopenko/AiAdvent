package com.example.aiadvent_1.profile

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_profile")

class UserProfileRepository(private val context: Context) {
    private val gson = Gson()
    
    companion object {
        private val USER_NAME = stringPreferencesKey("user_name")
        private val USER_HABITS = stringPreferencesKey("user_habits")
        private val USER_INTERESTS = stringPreferencesKey("user_interests")
        private val WAKE_UP_TIME = stringPreferencesKey("wake_up_time")
        private val WORK_HOURS = stringPreferencesKey("work_hours")
        private val BEDTIME = stringPreferencesKey("bedtime")
        private val COMMUNICATION_STYLE = stringPreferencesKey("communication_style")
        private val RESPONSE_LENGTH = stringPreferencesKey("response_length")
    }
    
    val userProfileFlow: Flow<UserProfile> = context.dataStore.data.map { preferences ->
        val habitsJson = preferences[USER_HABITS] ?: "[]"
        val interestsJson = preferences[USER_INTERESTS] ?: "[]"
        
        val habits = try {
            gson.fromJson<List<String>>(habitsJson, object : TypeToken<List<String>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
        
        val interests = try {
            gson.fromJson<List<String>>(interestsJson, object : TypeToken<List<String>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
        
        UserProfile(
            name = preferences[USER_NAME] ?: "",
            habits = habits,
            dailyRoutine = DailyRoutine(
                wakeUpTime = preferences[WAKE_UP_TIME] ?: "07:00",
                workHours = preferences[WORK_HOURS] ?: "09:00-18:00",
                bedtime = preferences[BEDTIME] ?: "23:00"
            ),
            interests = interests,
            preferences = com.example.aiadvent_1.profile.Preferences(
                communicationStyle = preferences[COMMUNICATION_STYLE] ?: "дружелюбный",
                responseLength = preferences[RESPONSE_LENGTH] ?: "средний"
            )
        )
    }
    
    suspend fun loadUserProfile(): UserProfile {
        return try {
            userProfileFlow.first()
        } catch (e: Exception) {
            Log.e("UserProfileRepository", "Error loading profile: ${e.message}")
            UserProfile()
        }
    }
    
    suspend fun saveUserProfile(profile: UserProfile) {
        try {
            context.dataStore.edit { preferences ->
                preferences[USER_NAME] = profile.name
                preferences[USER_HABITS] = gson.toJson(profile.habits)
                preferences[USER_INTERESTS] = gson.toJson(profile.interests)
                preferences[WAKE_UP_TIME] = profile.dailyRoutine.wakeUpTime
                preferences[WORK_HOURS] = profile.dailyRoutine.workHours
                preferences[BEDTIME] = profile.dailyRoutine.bedtime
                preferences[COMMUNICATION_STYLE] = profile.preferences.communicationStyle
                preferences[RESPONSE_LENGTH] = profile.preferences.responseLength
            }
            Log.d("UserProfileRepository", "Profile saved successfully")
        } catch (e: Exception) {
            Log.e("UserProfileRepository", "Error saving profile: ${e.message}")
        }
    }
    
    suspend fun clearProfile() {
        try {
            context.dataStore.edit { it.clear() }
            Log.d("UserProfileRepository", "Profile cleared")
        } catch (e: Exception) {
            Log.e("UserProfileRepository", "Error clearing profile: ${e.message}")
        }
    }
}
